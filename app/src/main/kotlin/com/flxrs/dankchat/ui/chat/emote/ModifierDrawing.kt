package com.flxrs.dankchat.ui.chat.emote

import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameMillis
import com.flxrs.dankchat.data.twitch.emote.EmoteEffect
import com.flxrs.dankchat.data.twitch.emote.EmoteEffect.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val still = mutableLongStateOf(0L)

// Only visible rows with moving effects subscribe. Stagger work as messages enter the viewport.
@Composable
internal fun modifierTime(enabled: Boolean): State<Long> {
    if (!enabled) return still
    return produceState(0L) {
        while (true) {
            value = withFrameMillis { it }
            delay(32)
        }
    }
}

internal fun Set<EmoteEffect>.displayWidth(width: Int, height: Int): Int = when {
    Left in this || Right in this -> height
    Wide in this || FfzWide in this -> height * 4
    else -> width
}

// Filter the composited emote (including any 7TV overlays), never mutate a shared Drawable.
private fun tint(matrix: ColorMatrix) = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply { colorFilter = ColorMatrixColorFilter(matrix) }

private val cursed by lazy {
    tint(ColorMatrix().apply {
        setSaturation(0f)
        postConcat(ColorMatrix().apply {
            setScale(1.75f, 1.75f, 1.75f, 1f)
            array[4] = -191f
            array[9] = -191f
            array[14] = -191f
        })
    })
}
private val hyper by lazy { tint(ColorMatrix().apply { setScale(1.8f, .22f, .12f, 1f) }) }

// Quantize a hue rotation to avoid creating native filters on every frame.
private fun hues(party: Boolean) = Array(60) { index ->
    val angle = index * PI / 30
    val c = cos(angle).toFloat()
    val s = sin(angle).toFloat()
    val hue = ColorMatrix(floatArrayOf(
        .213f+.787f*c-.213f*s, .715f-.715f*c-.715f*s, .072f-.072f*c+.928f*s, 0f, 0f,
        .213f-.213f*c+.143f*s, .715f+.285f*c+.140f*s, .072f-.072f*c-.283f*s, 0f, 0f,
        .213f-.213f*c-.787f*s, .715f-.715f*c+.715f*s, .072f+.928f*c+.072f*s, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
    if (party) {
        hue.preConcat(ColorMatrix(floatArrayOf(
            .6965f, .3845f, .0945f, 0f, 0f,
            .1745f, .843f, .084f, 0f, 0f,
            .136f, .267f, .5655f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )))
        hue.postConcat(ColorMatrix().apply { setSaturation(2.5f) })
    }
    tint(hue)
}
private val partyColors by lazy { hues(true) }
private val rainbowColors by lazy { hues(false) }
private val shakeX = intArrayOf(-2, 1, -1, 2, 0, -2, 2, -1, 1, 0)
private val shakeY = intArrayOf(1, -2, 2, -1, 1, 0, -2, 1, -1, 2)

private fun Long.phase(period: Int) = (this % period).toFloat() / period
private fun Float.wave() = sin(this * 2 * PI).toFloat()

/** Draw into an emote-sized viewport. The source callback uses its own local pixel coordinates. */
internal inline fun Canvas.drawModifiedEmote(
    effects: Set<EmoteEffect>,
    time: Long,
    width: Float,
    height: Float,
    sourceWidth: Float,
    sourceHeight: Float,
    directTint: Boolean = false,
    drawSource: (Paint?) -> Unit,
) {
    val checkpoint = save()
    try {
        val tint = effects.tintAt(time)
        val direct = if (directTint) tint else null
        val slide = applyEffects(effects, time, width, height, sourceWidth, sourceHeight, if (directTint) null else tint)
        drawSource(direct)
        if (slide) {
            translate(sourceWidth, 0f)
            drawSource(direct)
        }
    } finally {
        restoreToCount(checkpoint)
    }
}

internal fun Set<EmoteEffect>.tintAt(time: Long): Paint? = when {
    time != 0L && Party in this -> partyColors[(time.phase(1500) * 60).toInt()]
    time != 0L && Rainbow in this -> rainbowColors[(time.phase(2000) * 60).toInt()]
    Hyper in this -> hyper
    Cursed in this || FfzCursed in this -> cursed
    else -> null
}

internal fun Canvas.applyEffects(
    effects: Set<EmoteEffect>,
    time: Long,
    width: Float,
    height: Float,
    sourceWidth: Float,
    sourceHeight: Float,
    color: Paint?,
): Boolean {
    val running = time != 0L
    clipRect(0f, 0f, width, height)
    if (color != null) saveLayer(0f, 0f, width, height, color)
    translate(width / 2, height / 2)
    // BTTV transforms compete for the same CSS property. FFZ mirrors compose independently.
    val turned = Left in effects || Right in effects
    when {
        turned -> rotate(if (Right in effects) 90f else -90f)
        Flip in effects -> scale(1f, -1f)
        Mirror in effects -> scale(-1f, 1f)
    }
    if (FfzMirror in effects && (turned || Flip in effects || Mirror !in effects)) scale(-1f, 1f)
    if (FfzFlip in effects && (turned || Flip !in effects)) scale(1f, -1f)
    if (running) {
        if (Shake in effects || Hyper in effects) {
            val step = ((time / (if (Hyper in effects) 32 else 50)) % 10).toInt()
            scale(.88f, .88f)
            translate(shakeX[step] * height / 28, shakeY[step] * height / 28)
        }
        if (Spin in effects && Slide !in effects) rotate(time.phase(1500) * 360f)
        if (Jam in effects) {
            val t = time.phase(600)
            translate(t.wave() * width * .09f, (t - .25f).wave() * height * .11f)
            rotate(-3f - t.wave() * 6f)
            scale(.82f, .82f)
        }
        if (Bounce in effects) {
            val t = time.phase(500)
            val squash = abs(t.wave())
            translate(0f, height * .35f * squash)
            scale((.8f + .2f * squash) * (if (t in .25f.. .75f) -1 else 1), 1f - .7f * squash)
        }
        if (Leave in effects || Arrive in effects) {
            val both = Leave in effects && Arrive in effects
            val t = time.phase(if (both) 6000 else 3000)
            val leave = Leave in effects && (!both || t >= .5f)
            val local = if (both) (t * 2) % 1f else t
            val size = (((if (leave) 1f - local else local) - .2f) / .4f).coerceIn(0f, 1f)
            translate(-width * .65f * (1f - size), 0f)
            scale(if (leave && size < 1f) -size else size, size)
            if (size < 1f) rotate((local * 10).wave() * 4f)
        }
    }
    val fit = if (turned) min(height / sourceWidth, width / sourceHeight) else min(width / sourceWidth, height / sourceHeight)
    val wide = !turned && (Wide in effects || FfzWide in effects)
    scale(if (wide) width / sourceWidth else fit, if (wide) height / sourceHeight else fit)
    translate(-sourceWidth / 2, -sourceHeight / 2)
    val slide = running && Slide in effects
    if (slide) {
        clipRect(0f, 0f, sourceWidth, sourceHeight)
        val period = (500f * width / height).toInt().coerceAtLeast(1)
        translate(-time.phase(period) * sourceWidth, 0f)
    }
    return slide
}
