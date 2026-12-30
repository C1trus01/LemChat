package com.flxrs.dankchat.ui.chat.messages.common

import com.flxrs.dankchat.preferences.appearance.LocalChatStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.flxrs.dankchat.ui.theme.LocalAdaptiveColors

/**
 * Selects the appropriate background color based on current theme.
 * Semi-transparent colors (e.g. checkered backgrounds) are composited over the
 * theme background to produce an opaque result suitable for contrast calculations.
 */
@Composable
fun rememberBackgroundColor(
    lightColor: Color,
    darkColor: Color,
): Color {
    val style = LocalChatStyle.current
    val background = style.background(MaterialTheme.colorScheme.background)
    val dark = if (style.backgroundArgb == null) LocalAdaptiveColors.current.isDark else background.luminance() < 0.5f
    val raw = if (dark) darkColor else lightColor
    return remember(raw, background) {
        when {
            raw == Color.Transparent -> Color.Transparent
            raw.alpha < 1f -> raw.compositeOver(background)
            else -> raw
        }
    }
}
