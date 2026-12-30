package com.flxrs.dankchat.preferences.chat

import com.flxrs.dankchat.preferences.chat.VisibleThirdPartyEmotes.BTTV
import com.flxrs.dankchat.preferences.chat.VisibleThirdPartyEmotes.FFZ
import com.flxrs.dankchat.preferences.chat.VisibleThirdPartyEmotes.SevenTV
import kotlinx.serialization.Serializable

@Serializable
data class AnimationOptions(
    val emotes: Boolean = true,
    val badges: Boolean = true,
    val gifs: Boolean = true,
    val paints: Boolean = true,
)

@Serializable
enum class EmotePriority(val providers: List<VisibleThirdPartyEmotes>) {
    FfzBttvSeven(listOf(FFZ, BTTV, SevenTV)),
    FfzSevenBttv(listOf(FFZ, SevenTV, BTTV)),
    BttvFfzSeven(listOf(BTTV, FFZ, SevenTV)),
    BttvSevenFfz(listOf(BTTV, SevenTV, FFZ)),
    SevenFfzBttv(listOf(SevenTV, FFZ, BTTV)),
    SevenBttvFfz(listOf(SevenTV, BTTV, FFZ));

    val label get() = providers.joinToString(" → ") { if (it == SevenTV) "7TV" else it.name }
}
