package com.flxrs.dankchat.preferences.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flxrs.dankchat.R
import com.flxrs.dankchat.domain.ChannelDataCoordinator
import com.flxrs.dankchat.preferences.components.PreferenceCategory
import com.flxrs.dankchat.preferences.components.PreferenceItem
import com.flxrs.dankchat.preferences.components.PreferenceListDialog
import com.flxrs.dankchat.preferences.components.SwitchPreferenceItem
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SevenTVScreen(onBattery: () -> Unit, onBack: () -> Unit) {
    val store = koinInject<ChatSettingsDataStore>()
    val coordinator = koinInject<ChannelDataCoordinator>()
    val settings by store.currentSettings.collectAsStateWithLifecycle()
    val loading by coordinator.sevenTVLoading.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val enabled = VisibleThirdPartyEmotes.SevenTV in settings.visibleEmotes
    val live = enabled && settings.sevenTVLiveEmoteUpdates
    val paints = live && settings.sevenTVPaints

    fun update(change: (ChatSettings) -> ChatSettings) {
        scope.launch {
            if (store.update { change(it) }.isFailure) snackbar.showSnackbar(resources.getString(R.string.seven_save_failed))
        }
    }

    fun animation(change: (AnimationOptions) -> AnimationOptions) {
        update { it.copy(animationOptions = change(it.playback)) }
    }

    fun reload() {
        scope.launch {
            val result = try {
                coordinator.reloadSevenTV()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(resources.getString(if (result) R.string.seven_success else R.string.seven_failed))
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.seven_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
            PreferenceCategory(title = stringResource(R.string.seven_animation_group)) {
                SwitchPreferenceItem(
                    title = stringResource(R.string.animate_emotes),
                    isChecked = settings.playback.emotes,
                    onClick = { value -> animation { it.copy(emotes = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.animate_badges),
                    isChecked = settings.playback.badges,
                    onClick = { value -> animation { it.copy(badges = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.animate_twitch_gifs),
                    isChecked = settings.playback.gifs,
                    onClick = { value -> animation { it.copy(gifs = value) } },
                )
                val orders = remember { EmotePriority.entries.toImmutableList() }
                PreferenceListDialog(
                    title = stringResource(R.string.emote_priority),
                    summary = settings.emotePriority.label,
                    values = orders,
                    entries = remember { orders.map { it.label }.toImmutableList() },
                    selected = settings.emotePriority,
                    onChange = { order -> update { it.copy(emotePriority = order) } },
                )
            }
            HorizontalDivider()
            PreferenceCategory(title = stringResource(R.string.preference_7tv_category_title)) {
                if (!enabled) {
                    Text(stringResource(R.string.seven_disabled), Modifier.padding(horizontal = 16.dp))
                }
                PreferenceItem(
                    title = stringResource(R.string.seven_reload),
                    summary = stringResource(if (loading) R.string.seven_loading else R.string.seven_reload_summary),
                    trailingIcon = Icons.Default.Refresh,
                    isEnabled = enabled && !loading,
                    onClick = ::reload,
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.preference_unlisted_emotes_title),
                    summary = stringResource(R.string.seven_unlisted_hint),
                    isEnabled = enabled && !loading,
                    isChecked = settings.allowUnlistedSevenTvEmotes,
                    onClick = { value -> update { it.copy(allowUnlistedSevenTvEmotes = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.preference_7tv_live_updates_title),
                    isEnabled = enabled,
                    isChecked = settings.sevenTVLiveEmoteUpdates,
                    onClick = { value -> update { it.copy(sevenTVLiveEmoteUpdates = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.preference_7tv_personal_emotes_title),
                    summary = stringResource(R.string.preference_7tv_personal_emotes_summary),
                    isEnabled = live,
                    isChecked = settings.sevenTVPersonalEmotes,
                    onClick = { value -> update { it.copy(sevenTVPersonalEmotes = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.preference_7tv_paints_title),
                    summary = stringResource(R.string.preference_7tv_paints_summary),
                    isEnabled = live,
                    isChecked = settings.sevenTVPaints,
                    onClick = { value -> update { it.copy(sevenTVPaints = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.animate_paints),
                    summary = stringResource(R.string.animate_paints_hint),
                    isEnabled = paints,
                    isChecked = settings.playback.paints,
                    onClick = { value -> animation { it.copy(paints = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.paint_shadows),
                    isEnabled = paints,
                    isChecked = settings.paintShadows,
                    onClick = { value -> update { it.copy(paintShadows = value) } },
                )
                SwitchPreferenceItem(
                    title = stringResource(R.string.preference_7tv_send_presence_title),
                    summary = stringResource(R.string.preference_7tv_send_presence_summary),
                    isEnabled = enabled,
                    isChecked = settings.sevenTVSendPresence,
                    onClick = { value -> update { it.copy(sevenTVSendPresence = value) } },
                )
                PreferenceItem(
                    title = stringResource(R.string.preference_battery_pause_7tv_title),
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = onBattery,
                )
            }
        }
    }
}
