package com.flxrs.dankchat.preferences.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
        var draft by rememberSaveable { mutableIntStateOf(customArgb ?: (preset ?: colors.primary).toArgb()) }
        var valid by remember { mutableStateOf(true) }
        AlertDialog(
            modifier = Modifier.imePadding(),
            properties = DialogProperties(decorFitsSystemWindows = false),
            onDismissRequest = { open = false },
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
                    open = false
                }) { Text(stringResource(R.string.dialog_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
}

@Composable
internal fun ChatAppearancePreview(size: Int, separator: Boolean, checkered: Boolean) {
    val colors = MaterialTheme.colorScheme
    val alternate = if (colors.surface.luminance() < 0.5f) Color.White else Color.Black
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column {
            Text(
                text = stringResource(R.string.appearance_preview),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth().background(colors.primaryContainer).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            val messages = listOf(
                Triple("Lime", colors.tertiary, R.string.appearance_preview_hello),
                Triple("Nova", colors.primary, R.string.appearance_preview_question),
                Triple("Lime", colors.tertiary, R.string.appearance_preview_reply),
            )
            messages.forEachIndexed { index, (name, color, message) ->
                if (separator && index > 0) HorizontalDivider()
                val background = if (checkered && index == 1) alternate.copy(alpha = 0.12f) else Color.Transparent
                val body = stringResource(message)
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold)) { append(name) }
                        append(": ")
                        append(body)
                    },
                    fontSize = size.sp,
                    lineHeight = (size * 1.3f).sp,
                    modifier = Modifier.fillMaxWidth().background(background).padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
    }
}
