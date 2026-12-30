package com.flxrs.dankchat.preferences.appearance

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlinx.serialization.Serializable

@Serializable
data class ChatStyle(
    val lineSpacingSp: Int = 0,
    val boldNames: Boolean = true,
    val backgroundArgb: Int? = null,
    val messageArgb: Int? = null,
    val timestampArgb: Int? = null,
    val highlightRadiusDp: Int = 6,
) {
    val nameWeight get() = if (boldNames) FontWeight.Bold else FontWeight.Normal

    fun background(default: Color) = backgroundArgb?.let { Color(it).copy(alpha = 1f) } ?: default
    fun message(default: Color) = messageArgb?.let { Color(it).copy(alpha = 1f) } ?: default
    fun timestamp(default: Color) = timestampArgb?.let { Color(it).copy(alpha = 1f) } ?: default

    // Keep platform metrics by default and avoid padding above and below single-line messages.
    fun textStyle(fontSize: TextUnit): TextStyle {
        if (lineSpacingSp <= 0) return TextStyle(fontSize = fontSize)
        return TextStyle(
            fontSize = fontSize,
            lineHeight = (fontSize.value * 1.2f + lineSpacingSp.coerceAtMost(MAX_SPACING)).sp,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
        )
    }

    companion object {
        const val MAX_SPACING = 12
        const val MAX_RADIUS = 20
    }
}

internal val LocalChatStyle = compositionLocalOf { ChatStyle() }
