package com.flxrs.dankchat.preferences.chat

import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.ui.platform.LocalResources
import androidx.core.graphics.withSave
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.twitch.emote.EmoteEffect
import com.flxrs.dankchat.preferences.components.PreferenceCategory
import com.flxrs.dankchat.preferences.components.PreferenceItem
import com.flxrs.dankchat.preferences.components.SwitchPreferenceItem
import com.flxrs.dankchat.ui.chat.emote.displayWidth
import com.flxrs.dankchat.ui.chat.emote.drawModifiedEmote
import com.flxrs.dankchat.ui.chat.emote.modifierTime

@Composable
internal fun ModifierPreferences(settings: ModifierSettings, animate: Boolean, onInteraction: (ChatSettingsInteraction) -> Unit) {
    var examples by rememberSaveable { mutableStateOf(false) }
    fun change(update: (ModifierSettings) -> ModifierSettings) = onInteraction(ChatSettingsInteraction.UpdateModifiers(update))
    PreferenceCategory(title = stringResource(R.string.modifiers_title)) {
        SwitchPreferenceItem(stringResource(R.string.modifiers_bttv), settings.bttv, { value -> change { it.copy(bttv = value) } })
        SwitchPreferenceItem(stringResource(R.string.modifiers_ffz), settings.ffz, { value -> change { it.copy(ffz = value) } })
        SwitchPreferenceItem(
            stringResource(R.string.modifiers_animations), settings.animated,
            { value -> change { it.copy(animated = value) } },
            isEnabled = animate,
            summary = if (!animate) stringResource(R.string.modifiers_off) else null,
        )
        SwitchPreferenceItem(stringResource(R.string.modifiers_suggestions), settings.suggestions, { value -> change { it.copy(suggestions = value) } })
        PreferenceItem(stringResource(R.string.modifiers_examples), summary = stringResource(R.string.modifiers_hint)) { examples = true }
    }
    if (examples) {
        AlertDialog(
            onDismissRequest = { examples = false },
            confirmButton = { TextButton(onClick = { examples = false }) { Text(stringResource(android.R.string.ok)) } },
            title = { Text(stringResource(R.string.modifiers_title)) },
            text = { ModifierExamples(animate && settings.animated) },
        )
    }
}

@Composable
private fun ModifierExamples(animate: Boolean) {
    val clock = modifierTime(animate)
    val resources = LocalResources.current
    val kappa = remember(resources) { BitmapFactory.decodeResource(resources, R.drawable.preview_twitch_kappa) }
    val lul = remember(resources) { BitmapFactory.decodeResource(resources, R.drawable.preview_twitch_lul) }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.modifiers_hint)) }
        items(EmoteEffect.entries, key = { it.code }) { effect ->
            val effects = remember(effect) { setOf(effect) }
            // Use a color source for effects that are hard to see on grayscale Kappa.
            val useColor = effect == EmoteEffect.Rainbow || effect == EmoteEffect.Cursed || effect == EmoteEffect.FfzCursed
            val bitmap = if (useColor) lul else kappa
            val name = if (useColor) "LUL" else "Kappa"
            val code = when {
                effect == EmoteEffect.Join -> "Kappa z! Kappa"
                effect.prefix -> "${effect.code} $name"
                else -> "$name ${effect.code}"
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(code, style = MaterialTheme.typography.labelLarge)
                    Text(stringResource(effect.label), style = MaterialTheme.typography.bodySmall)
                }
                Canvas(Modifier.size(88.dp, 32.dp)) {
                    val canvas = drawContext.canvas.nativeCanvas
                    val height = 22.dp.toPx()
                    val sourceWidth = bitmap.width.toFloat()
                    val sourceHeight = bitmap.height.toFloat()
                    val width = effects.displayWidth((height * sourceWidth / sourceHeight).toInt(), height.toInt()).toFloat()
                    val count = if (effect == EmoteEffect.Join) 2 else 1
                    val left = (size.width - count * width) / 2
                    val top = (size.height - height) / 2
                    canvas.withSave {
                        translate(left, top)
                        repeat(count) {
                            drawModifiedEmote(effects, if (effect.animated) clock.value else 0L, width, height, sourceWidth, sourceHeight) {
                                drawBitmap(bitmap, 0f, 0f, paint)
                            }
                            translate(width, 0f)
                        }
                    }
                }
            }
        }
    }
}
