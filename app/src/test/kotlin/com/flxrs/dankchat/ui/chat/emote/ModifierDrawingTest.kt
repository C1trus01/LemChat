package com.flxrs.dankchat.ui.chat.emote

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import com.flxrs.dankchat.data.twitch.emote.EmoteEffect
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ModifierDrawingTest {
    @Test
    fun bitmapTintMatchesLayerAndKeepsSourceUntouched() {
        val source = Bitmap.createBitmap(28, 28, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.RED)
        val effects = setOf(EmoteEffect.Wide, EmoteEffect.Shake, EmoteEffect.Party)
        fun draw(direct: Boolean): Bitmap {
            val bitmap = Bitmap.createBitmap(112, 28, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawModifiedEmote(effects, 1200L, 112f, 28f, 28f, 28f, direct) { tint ->
                canvas.drawBitmap(source, 0f, 0f, tint)
            }
            return bitmap
        }
        val filtered = draw(true).getPixel(56, 14)
        assertEquals(draw(false).getPixel(56, 14), filtered)
        assertNotEquals(Color.RED, filtered)
        assertEquals(Color.RED, source.getPixel(14, 14))
    }

    @Test
    fun ffzWideUsesFourToOneRegardlessOfSourceWidth() {
        for (width in listOf(22, 28, 48)) {
            assertEquals(112, setOf(EmoteEffect.FfzWide).displayWidth(width, 28))
        }
        assertTrue(render(EmoteEffect.FfzWide).sameAs(render(EmoteEffect.Wide)))
    }

    @Test
    fun stretchedStacksMirrorAndSlideAsOneImageWithoutBleedingIntoTheNextEmote() {
        for (sourceWidth in listOf(14, 84)) {
            val base = ColorDrawable(Color.RED).apply { setBounds(0, 0, sourceWidth, 28) }
            val overlay = ColorDrawable(Color.BLUE).apply { setBounds(0, 0, sourceWidth / 2, 14) }
            val stack = arrayOf<Drawable>(base, overlay).toLayerDrawable()
            for (wide in listOf(EmoteEffect.Wide, EmoteEffect.FfzWide)) {
                val effects = setOf(wide, EmoteEffect.FfzFlip, EmoteEffect.Slide)
                val width = effects.displayWidth(sourceWidth, 28)
                assertEquals(112, width)
                val bitmap = Bitmap.createBitmap(width + 2, 30, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.translate(1f, 1f)
                // Half a slide wraps the centered overlay to both edges. Flip puts it on top.
                canvas.drawModifiedEmote(effects, 1000L, width.toFloat(), 28f, sourceWidth.toFloat(), 28f) {
                    stack.draw(canvas)
                }
                assertEquals(Color.BLUE, bitmap.getPixel(1, 7))
                assertEquals(Color.BLUE, bitmap.getPixel(width, 7))
                assertEquals(Color.RED, bitmap.getPixel(56, 7))
                assertEquals(Color.RED, bitmap.getPixel(1, 28))
                assertEquals(Color.TRANSPARENT, bitmap.getPixel(0, 7))
                assertEquals(Color.TRANSPARENT, bitmap.getPixel(width + 1, 7))
                assertEquals(Color.TRANSPARENT, bitmap.getPixel(56, 29))
            }
        }
    }

    @Test
    fun conflictingEffectsHaveStableGeometryAndTiming() {
        assertEquals(28, setOf(EmoteEffect.Wide, EmoteEffect.Right).displayWidth(22, 28))
        assertEquals(28, setOf(EmoteEffect.FfzWide, EmoteEffect.Right).displayWidth(22, 28))
        assertEquals(112, setOf(EmoteEffect.Wide, EmoteEffect.FfzWide).displayWidth(22, 28))
        assertTrue(render(EmoteEffect.Left, EmoteEffect.Right).sameAs(render(EmoteEffect.Right)))
        assertTrue(render(EmoteEffect.Mirror, EmoteEffect.Flip).sameAs(render(EmoteEffect.Flip)))
        assertTrue(render(EmoteEffect.Spin, EmoteEffect.Slide).sameAs(render(EmoteEffect.Slide)))
        val arrival = render(EmoteEffect.Arrive, EmoteEffect.Leave, time = 600L)
        val departure = render(EmoteEffect.Arrive, EmoteEffect.Leave, time = 3600L)
        assertTrue(!arrival.sameAs(departure))
        assertTrue(arrival.sameAs(render(EmoteEffect.Arrive, EmoteEffect.Leave, time = 6600L)))
    }

    private fun render(vararg effects: EmoteEffect, time: Long = 1200L): Bitmap {
        val bitmap = Bitmap.createBitmap(140, 50, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val count = canvas.saveCount
        val paint = Paint().apply { color = Color.RED }
        val width = effects.toSet().displayWidth(28, 28)
        canvas.drawModifiedEmote(effects.toSet(), time, width.toFloat(), 28f, 28f, 28f) {
            canvas.drawRect(0f, 0f, 14f, 14f, paint)
        }
        assertEquals(count, canvas.saveCount)
        canvas.drawRect(130f, 40f, 140f, 50f, paint)
        assertEquals(Color.RED, bitmap.getPixel(135, 45))
        return bitmap
    }

    @Test
    fun staticTransformsMoveOnlyTheCorrectPixels() {
        assertEquals(Color.RED, render(EmoteEffect.Mirror).getPixel(21, 7))
        assertEquals(Color.RED, render(EmoteEffect.Flip).getPixel(7, 21))
        assertEquals(Color.RED, render(EmoteEffect.Right).getPixel(21, 7))
        assertEquals(Color.RED, render(EmoteEffect.Left).getPixel(7, 21))
        assertEquals(Color.RED, render(EmoteEffect.Wide).getPixel(48, 7))
        val gray = render(EmoteEffect.Cursed).getPixel(7, 7)
        assertEquals(Color.red(gray), Color.green(gray))
        assertEquals(255, Color.alpha(gray))
    }

    @Test
    fun animatedEffectsChangeFramesAndRespectPause() {
        for (effect in EmoteEffect.entries.filter { it.animated }) {
            val first = render(effect, time = 37L)
            assertTrue(listOf(230L, 750L, 1600L, 2400L).any { !first.sameAs(render(effect, time = it)) }, effect.code)
            if (effect != EmoteEffect.Hyper) assertTrue(render(effect, time = 0L).sameAs(render()), effect.code)
        }
        val combo = render(EmoteEffect.Wide, EmoteEffect.Shake, EmoteEffect.Party)
        assertNotEquals(Color.TRANSPARENT, combo.getPixel(35, 7))
        assertNotEquals(Color.RED, combo.getPixel(35, 7))
    }
}
