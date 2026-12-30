package com.flxrs.dankchat.preferences.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import com.flxrs.dankchat.ui.chat.messages.common.rememberAdaptiveTextColor
import com.flxrs.dankchat.ui.chat.messages.common.rememberNormalizedColor
import com.flxrs.dankchat.ui.chat.messages.common.timestampSpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.flxrs.dankchat.R
import com.flxrs.dankchat.utils.compose.HexColorPicker
import java.util.Locale

internal fun accentHex(argb: Int): String = "#%06X".format(Locale.ROOT, argb and 0xFFFFFF)

@Composable
internal fun CustomAccentButton(customArgb: Int?, preset: Color?, onSelect: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val label = stringResource(R.string.appearance_custom_color)
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        onClick = { open = true },
    ) {
        if (customArgb == null) {
            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(20.dp))
        } else {
            Surface(shape = CircleShape, color = Color(customArgb), border = BorderStroke(1.dp, colors.outline)) {
                Box(Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.size(8.dp))
        Text(label)
    }
    if (open) {
        ColorPickerDialog(label, customArgb ?: (preset ?: colors.primary).toArgb(), { open = false }, onSelect = onSelect)
    }
}

@Composable
internal fun ColorPickerDialog(
    label: String,
    initial: Int,
    onClose: () -> Unit,
    onReset: (() -> Unit)? = null,
    onSelect: (Int) -> Unit,
) {
    var draft by rememberSaveable { mutableIntStateOf(initial) }
    var valid by remember { mutableStateOf(true) }
    AlertDialog(
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        onDismissRequest = { onClose() },
        title = { Text(label) },
        text = {
            HexColorPicker(
                color = draft,
                showAlpha = false,
                onColorChange = { draft = it },
                onValidityChange = { valid = it },
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSelect(draft)
                onClose()
            }) { Text(stringResource(R.string.dialog_ok)) }
        },
        dismissButton = {
            if (onReset != null) {
                TextButton(onClick = { onReset(); onClose() }) { Text(stringResource(R.string.chat_auto_color)) }
            }
            TextButton(onClick = { onClose() }) { Text(stringResource(R.string.dialog_cancel)) }
        },
    )
}

private fun sampleImage(height: TextUnit, resource: Int, width: TextUnit = height) =
    InlineTextContent(Placeholder(width, height, PlaceholderVerticalAlign.TextCenter)) {
        Image(painterResource(resource), contentDescription = null, modifier = Modifier.fillMaxSize())
    }

@Composable
internal fun ChatAppearancePreview(size: Int, separator: Boolean, checkered: Boolean, sizing: ChatSizing, style: ChatStyle) {
    val colors = MaterialTheme.colorScheme
    val canvas = style.background(colors.background)
    val automatic = rememberAdaptiveTextColor(canvas)
    val primary = rememberNormalizedColor(colors.primary.toArgb(), canvas)
    val tertiary = rememberNormalizedColor(colors.tertiary.toArgb(), canvas)
    val dark = canvas.luminance() < 0.5f
    val alternate = if (dark) Color.White else Color.Black
    val badge = with(LocalDensity.current) { sizing.badgeHeight(size.toFloat()).toSp() }
    // A standard square 112px chat emote is displayed at 1.5 times the base height.
    val emote = with(LocalDensity.current) { (sizing.emoteHeight(size.toFloat()) * 1.5f).toSp() }
    val images = remember(badge, emote) {
        mapOf(
            "mod" to sampleImage(badge, R.drawable.preview_twitch_moderator),
            "vip" to sampleImage(badge, R.drawable.preview_twitch_vip),
            "sub" to sampleImage(badge, R.drawable.preview_twitch_subscriber),
            // Twitch normalizes Kappa's 75 × 84 source to the same height as LUL.
            "Kappa" to sampleImage(emote, R.drawable.preview_twitch_kappa, emote * (75f / 84f)),
            "LUL" to sampleImage(emote, R.drawable.preview_twitch_lul),
        )
    }
    val paint = remember(dark, style.boldNames) {
        val stops = if (dark) listOf(Color(0xFFFF98DE), Color(0xFF88DFFF)) else listOf(Color(0xFFAB166A), Color(0xFF2650A3))
        SpanStyle(brush = Brush.horizontalGradient(stops), fontWeight = style.nameWeight)
    }
    val messages = listOf(
        Triple("Lime", "mod", R.string.appearance_preview_hello),
        Triple("Nova", "vip", R.string.appearance_preview_question),
        Triple("Echo", "sub", R.string.appearance_preview_reply),
    )
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.medium,
        color = canvas,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column {
            Text(
                text = stringResource(R.string.appearance_preview),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().background(colors.primaryContainer).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Column(Modifier.padding(vertical = 4.dp)) {
                messages.forEachIndexed { index, (name, role, message) ->
                    if (separator && index > 0) HorizontalDivider(color = automatic.copy(alpha = 0.2f))
                    val background = when {
                        index == 2 -> Modifier.background(
                            primary.copy(alpha = 0.22f),
                            RoundedCornerShape(style.highlightRadiusDp.coerceIn(0, ChatStyle.MAX_RADIUS).dp),
                        )
                        checkered && index == 1 -> Modifier.background(alternate.copy(alpha = 0.12f))
                        else -> Modifier
                    }
                    val body = stringResource(message)
                    val nick = when (index) {
                        1 -> paint
                        else -> SpanStyle(color = if (index == 0) primary else tertiary, fontWeight = style.nameWeight)
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(timestampSpanStyle(size.toFloat(), style.timestamp(automatic))) { append("12:0$index ") }
                            appendInlineContent(role, "[$role]")
                            append(" ")
                            withStyle(nick) { append(name) }
                            append(": ")
                            if (index == 2) {
                                withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Bold)) { append("@Nova ") }
                            }
                            append(body)
                            if (index == 0) {
                                append(" ")
                                appendInlineContent("Kappa", "Kappa")
                                append(" ")
                                appendInlineContent("LUL", "LUL")
                            }
                        },
                        inlineContent = images,
                        style = style.textStyle(size.sp),
                        color = style.message(automatic),
                        modifier = Modifier.fillMaxWidth().then(background)
                            .padding(horizontal = 6.dp, vertical = sizing.verticalPadding),
                    )
                }
            }
        }
    }
}
