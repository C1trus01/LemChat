package com.flxrs.dankchat.ui.changelog

import androidx.lifecycle.ViewModel
import com.flxrs.dankchat.preferences.DankChatPreferenceStore
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class ChangelogSheetViewModel(
    dankChatPreferenceStore: DankChatPreferenceStore,
) : ViewModel() {
    init {
        dankChatPreferenceStore.setCurrentInstalledVersionCode()
    }

    val state = DankChatVersion.LATEST_CHANGELOG
}
