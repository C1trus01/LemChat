package com.flxrs.dankchat.preferences.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration.Companion.seconds

@KoinViewModel
class AppearanceSettingsViewModel(
    private val dataStore: AppearanceSettingsDataStore,
) : ViewModel() {
    val settings =
        dataStore.settings
            .map { AppearanceSettingsUiState(settings = it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5.seconds),
                initialValue = AppearanceSettingsUiState(settings = dataStore.current()),
            )

    init {
        viewModelScope.launch {
            val current = dataStore.current()
            if ((current.accentColor != null || current.customAccentArgb != null) && current.paletteStyle == PaletteStylePreference.SystemDefault) {
                dataStore.update { it.copy(paletteStyle = PaletteStylePreference.TonalSpot) }
            }
        }
    }

    private suspend fun editChat(change: (AppearanceSettings) -> AppearanceSettings) =
        dataStore.update { it.editChat(change) }

    suspend fun onSuspendingInteraction(interaction: AppearanceSettingsInteraction) {
        runCatching {
            when (interaction) {
                is AppearanceSettingsInteraction.Preset -> dataStore.update { it.selectPreset(interaction.preset) }
                AppearanceSettingsInteraction.ResetChat -> dataStore.update { it.resetChat() }
                is AppearanceSettingsInteraction.Style -> editChat { it.copy(chatStyle = interaction.update(it.chatStyle)) }

                is AppearanceSettingsInteraction.Theme -> dataStore.update { it.copy(theme = interaction.theme) }

                is AppearanceSettingsInteraction.TrueDarkTheme -> dataStore.update { it.copy(trueDarkTheme = interaction.trueDarkTheme) }

                is AppearanceSettingsInteraction.FontSize -> editChat { it.copy(fontSize = interaction.fontSize) }

                is AppearanceSettingsInteraction.EmoteSize -> editChat {
                    it.copy(chatSizing = it.chatSizing.copy(emotePercent = interaction.percent))
                }

                is AppearanceSettingsInteraction.BadgeSize -> editChat {
                    it.copy(chatSizing = it.chatSizing.copy(badgePercent = interaction.percent))
                }

                is AppearanceSettingsInteraction.MessageGap -> editChat {
                    it.copy(chatSizing = it.chatSizing.copy(messageGapDp = interaction.dp))
                }

                is AppearanceSettingsInteraction.KeepScreenOn -> dataStore.update { it.copy(keepScreenOn = interaction.value) }

                is AppearanceSettingsInteraction.LineSeparator -> editChat { it.copy(lineSeparator = interaction.value) }

                is AppearanceSettingsInteraction.CheckeredMessages -> editChat { it.copy(checkeredMessages = interaction.value) }

                is AppearanceSettingsInteraction.AutoDisableInput -> dataStore.update { it.copy(autoDisableInput = interaction.value) }

                is AppearanceSettingsInteraction.ShowChangelogs -> dataStore.update { it.copy(showChangelogs = interaction.value) }

                is AppearanceSettingsInteraction.ShowCharacterCounter -> dataStore.update { it.copy(showCharacterCounter = interaction.value) }

                is AppearanceSettingsInteraction.ShowSendWaitTimer -> dataStore.update { it.copy(showSendWaitTimer = interaction.value) }

                is AppearanceSettingsInteraction.ShowClearInputButton -> dataStore.update { it.copy(showClearInputButton = interaction.value) }

                is AppearanceSettingsInteraction.ShowSendButton -> dataStore.update { it.copy(showSendButton = interaction.value) }

                is AppearanceSettingsInteraction.SwipeNavigation -> dataStore.update { it.copy(swipeNavigation = interaction.value) }

                is AppearanceSettingsInteraction.SetAccentColor -> dataStore.update { settings ->
                    settings.withAccent(interaction.color, interaction.customArgb)
                }

                is AppearanceSettingsInteraction.SetPaletteStyle -> dataStore.update { it.copy(paletteStyle = interaction.style) }

                is AppearanceSettingsInteraction.FullscreenButtonOpacity -> dataStore.update { it.copy(fullscreenButtonOpacity = interaction.value) }

                is AppearanceSettingsInteraction.RequireFullscreenExitConfirmation -> dataStore.update { it.copy(requireFullscreenExitConfirmation = interaction.value) }

                is AppearanceSettingsInteraction.CompactChannelInfo -> dataStore.update { it.copy(compactChannelInfo = interaction.value) }

                is AppearanceSettingsInteraction.SetChannelBarLayout -> dataStore.update { it.copy(channelBarLayout = interaction.layout) }
            }
        }
    }

    fun onInteraction(interaction: AppearanceSettingsInteraction) = viewModelScope.launch { onSuspendingInteraction(interaction) }
}
