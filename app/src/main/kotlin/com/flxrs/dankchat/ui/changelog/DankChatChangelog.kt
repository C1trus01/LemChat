package com.flxrs.dankchat.ui.changelog

import androidx.annotation.RawRes
import com.flxrs.dankchat.R

enum class DankChatChangelog(
    val version: DankChatVersion,
    @param:RawRes val notes: Int,
) {
    LemChat111(DankChatVersion(1, 1, 1), R.raw.release_1_1_1),
}
