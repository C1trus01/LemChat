package com.flxrs.dankchat.data.twitch.emote

import androidx.annotation.StringRes
import com.flxrs.dankchat.R

enum class EmoteEffect(val code: String, @param:StringRes val label: Int, val animated: Boolean = false) {
    Shake("s!", R.string.effect_shake, true),
    Party("p!", R.string.effect_party, true),
    Wide("w!", R.string.effect_wide),
    Mirror("h!", R.string.effect_mirror),
    Flip("v!", R.string.effect_flip),
    Left("l!", R.string.effect_left),
    Right("r!", R.string.effect_right),
    Cursed("c!", R.string.effect_cursed),
    Join("z!", R.string.effect_join),
    FfzWide("ffzW", R.string.effect_wide),
    FfzMirror("ffzX", R.string.effect_mirror),
    FfzFlip("ffzY", R.string.effect_flip),
    FfzCursed("ffzCursed", R.string.effect_cursed),
    Rainbow("ffzRainbow", R.string.effect_rainbow, true),
    Hyper("ffzHyper", R.string.effect_hyper, true),
    Bounce("ffzBounce", R.string.effect_bounce, true),
    Jam("ffzJam", R.string.effect_jam, true),
    Slide("ffzSlide", R.string.effect_slide, true),
    Spin("ffzSpin", R.string.effect_spin, true),
    Leave("ffzLeave", R.string.effect_leave, true),
    Arrive("ffzArrive", R.string.effect_arrive, true),
    ;

    val prefix = code.endsWith('!')

    companion object {
        val byCode = entries.associateBy { it.code }
    }
}
