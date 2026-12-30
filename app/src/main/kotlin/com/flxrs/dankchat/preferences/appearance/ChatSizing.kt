package com.flxrs.dankchat.preferences.appearance

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.ui.chat.emote.emoteBaseHeight
import kotlinx.serialization.Serializable

@Serializable
data class ChatSizing(
    val emotePercent: Int = 100,
    val badgePercent: Int = 100,
    val messageGapDp: Int = 6,
) {
    // Also bound values restored from a backup before using them in layout or decoding.
    fun emoteHeight(fontSize: Float) = emoteBaseHeight(fontSize) * (emotePercent.coerceIn(scaleRange) / 100f)
    fun badgeHeight(fontSize: Float) = emoteBaseHeight(fontSize) * (badgePercent.coerceIn(scaleRange) / 100f)
    val verticalPadding get() = (messageGapDp.coerceIn(gapRange) / 2f).dp

    companion object {
        val scaleRange = 50..200
        val gapRange = 0..24
    }
}

internal val LocalChatSizing = compositionLocalOf { ChatSizing() }
