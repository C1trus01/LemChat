package com.flxrs.dankchat.preferences.overview

import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.R
import com.flxrs.dankchat.ui.changelog.DankChatVersion
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.delay

private class SearchTarget {
    var title by mutableStateOf<String?>(null)
}

private val LocalTarget = compositionLocalOf<SearchTarget?> { null }

@Composable
internal fun SettingsSearchHost(modifier: Modifier, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTarget provides remember { SearchTarget() }) {
        Box(modifier) { content() }
    }
}

@Composable
internal fun Modifier.searchTarget(title: String): Modifier {
    val target = LocalTarget.current ?: return this
    if (target.title != title) return this
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(title) {
        try {
            delay(300)
            requester.bringIntoView()
            delay(1800)
        } finally {
            if (target.title == title) target.title = null
        }
    }
    return bringIntoViewRequester(requester).background(MaterialTheme.colorScheme.secondaryContainer)
}

@Composable
internal fun SettingsSearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.extraLarge,
        leadingIcon = { Icon(Icons.Default.Search, null) },
        placeholder = { Text(stringResource(R.string.settings_search)) },
        singleLine = true,
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Default.Close, stringResource(R.string.clear))
                }
            }
        },
    )
}

private val accents = Regex("\\p{M}+")
private val bttvCode = Regex("""\b([a-z])!""")
private val separators = Regex("[^\\p{L}\\p{N}]+")

internal fun searchKey(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(accents, "")
        // Keep a modifier such as s! distinct from the single letter s.
        .replace(bttvCode, "bttvmodifier$1 ")
        .replace(separators, " ").trim()

internal fun matchesSetting(query: String, key: String): Boolean {
    val normalized = searchKey(query)
    return normalized.isNotEmpty() && normalized.split(' ').all { it in key }
}

private data class SearchSection(val route: SettingsNavigation, val header: Int, val items: List<Int>)
private data class ResultRow(val section: SearchSection, val label: String, val target: String?, val key: String)

@Composable
internal fun SettingsResults(query: String, onNavigate: (SettingsNavigation) -> Unit, extras: @Composable (Boolean, Boolean) -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val config = LocalConfiguration.current
    val focus = LocalFocusManager.current
    val target = LocalTarget.current
    val english = remember(context, config) {
        context.createConfigurationContext(Configuration(config).apply { setLocale(Locale.ENGLISH) })
    }
    fun key(id: Int) = searchKey(resources.getString(id) + " " + english.getString(id))
    val rows = remember(context, config, resources) {
        val pip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        val searchable = if (DankChatVersion.HAS_CHANGELOG) {
            sections + SearchSection(SettingsNavigation.Changelog, R.string.preference_whats_new_header, emptyList())
        } else sections
        searchable.flatMap { section ->
            (listOf(section.header) + section.items).mapNotNull { id ->
                if (id == R.string.preference_pip_title && !pip) return@mapNotNull null
                val label = resources.getString(id)
                val destination = when (id) {
                    section.header -> null
                    R.string.appearance_preview -> null
                    R.string.appearance_custom_color -> resources.getString(R.string.preference_accent_color_title)
                    else -> label
                }
                val aliases = when (id) {
                    R.string.preference_whats_new_header -> "список изменений changelog updates обновления"
                    R.string.settings, R.string.backup_channels_title ->
                        listOf(R.string.preference_export_header, R.string.backup_import, R.string.backup_export)
                            .joinToString(" ") { key(it) } + " backup"
                    R.string.storage_title, R.string.storage_clear_all -> "кэш кеш очистка cache storage"
                    R.string.appearance_custom_color -> "hex rgb"
                    R.string.appearance_emote_size -> "смайлы смайлики эмоуты emotes"
                    R.string.appearance_badge_size -> "бейджи бейджей значки значков badges"
                    R.string.appearance_message_gap -> "отступы интервал gap padding"
                    R.string.chat_preset -> "default compact comfortable custom стиль стили"
                    R.string.chat_background_color, R.string.chat_message_color, R.string.chat_timestamp_color -> "hex палитра palette"
                    R.string.chat_highlight_radius -> "углы радиус corners radius"
                    R.string.storage_limit -> "кэш 100 250 500 1024 1 гб gb"
                    R.string.storage_auto_cleanup -> "кэш кеш автоочистка cache"
                    R.string.animate_emotes -> "эмоуты анимация смайлы 7tv animation"
                    R.string.animate_badges -> "значки бейджи 7tv animation"
                    R.string.animate_twitch_gifs -> "гиф гифки animation"
                    R.string.modifiers_examples -> key(R.string.modifiers_title) + " bttv ffz betterttv frankerfacez " +
                        com.flxrs.dankchat.data.twitch.emote.EmoteEffect.entries.joinToString(" ") { searchKey(it.code) + " " + key(it.label) }
                    R.string.emote_priority -> "bttv ffz 7tv порядок priority"
                    R.string.animate_paints, R.string.paint_shadows, R.string.preference_7tv_paints_title -> "7tv paints"
                    R.string.preference_tts_title -> "tts"
                    else -> ""
                }
                val display = when (id) {
                    R.string.settings, R.string.backup_channels_title ->
                        resources.getString(R.string.backup_import) + " / " + resources.getString(R.string.backup_export) + " · " + label
                    else -> label
                }
                ResultRow(section, display, destination, key(id) + " " + searchKey(aliases))
            }
        }
    }
    val results = remember(rows, query) { rows.filter { matchesSetting(query, it.key) } }
    val language = matchesSetting(query, key(R.string.preference_language_title))
    val update = matchesSetting(query, key(R.string.app_update_title))
    extras(language, update)
    if (results.isEmpty() && !language && !update) {
        Text(stringResource(R.string.settings_no_matches), modifier = Modifier.padding(16.dp))
    }
    results.forEach { row ->
        ListItem(
            modifier = Modifier.clickable {
                focus.clearFocus()
                target?.title = row.target
                onNavigate(row.section.route)
            },
        ) {
            Column {
                Text(row.label)
                if (row.target != null) {
                    Text(
                        text = stringResource(row.section.header),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val sections = listOf(
    SearchSection(SettingsNavigation.Appearance, R.string.preference_appearance_header, listOf(
        R.string.preference_auto_disable_input_title,
        R.string.preference_show_character_counter_title,
        R.string.preference_show_send_wait_timer_title,
        R.string.preference_show_clear_input_button_title,
        R.string.preference_show_send_button_title,
        R.string.preference_channel_bar_layout_title,
        R.string.preference_swipe_navigation_title,
        R.string.preference_compact_channel_info_title,
        R.string.preference_fullscreen_button_opacity_title,
        R.string.preference_require_fullscreen_exit_confirmation_title,
        R.string.preference_keep_screen_on_title,
        R.string.preference_theme_title,
        R.string.preference_true_dark_theme_title,
        R.string.preference_palette_style_title,
        R.string.preference_accent_color_title,
        R.string.appearance_custom_color,
    )),
    SearchSection(SettingsNavigation.ChatAppearance, R.string.chat_appearance_title, listOf(
        R.string.preference_font_size_title,
        R.string.appearance_emote_size,
        R.string.appearance_badge_size,
        R.string.appearance_message_gap,
        R.string.chat_preset,
        R.string.chat_reset,
        R.string.chat_highlight_radius,
        R.string.chat_line_spacing,
        R.string.chat_bold_names,
        R.string.chat_background_color,
        R.string.chat_message_color,
        R.string.chat_timestamp_color,
        R.string.preference_line_separator_title,
        R.string.preference_checkered_lines_title,
        R.string.appearance_preview,
    )),
    SearchSection(SettingsNavigation.Storage, R.string.storage_title, listOf(
        R.string.storage_images,
        R.string.storage_metadata,
        R.string.storage_updates,
        R.string.storage_clear_all,
        R.string.storage_limit,
        R.string.storage_auto_cleanup,
    )),
    SearchSection(SettingsNavigation.Battery, R.string.preference_battery_header, listOf(
        R.string.preference_battery_part_busy_title,
        R.string.preference_battery_busy_threshold_title,
        R.string.preference_battery_pause_events_title,
        R.string.preference_battery_pause_7tv_title,
        R.string.preference_battery_delay_title,
    )),
    SearchSection(SettingsNavigation.SevenTV, R.string.seven_settings, listOf(
        R.string.emote_priority,
        R.string.animate_emotes,
        R.string.animate_badges,
        R.string.animate_twitch_gifs,
        R.string.preference_unlisted_emotes_title,
        R.string.preference_7tv_live_updates_title,
        R.string.preference_7tv_personal_emotes_title,
        R.string.preference_7tv_paints_title,
        R.string.animate_paints,
        R.string.paint_shadows,
        R.string.preference_7tv_send_presence_title,
        R.string.seven_reload,
        R.string.preference_battery_pause_7tv_title,
    )),
    SearchSection(SettingsNavigation.Chat, R.string.preference_chat_header, listOf(
        R.string.preference_suggestions_title,
        R.string.preference_suggestion_mode_title,
        R.string.commands_title,
        R.string.preference_scrollback_length_title,
        R.string.preference_message_tap_action_title,
        R.string.preference_show_timed_out_messages_title,
        R.string.preference_show_whispers_inline_title,
        R.string.preference_timestamp_title,
        R.string.preference_timestamp_format_title,
        R.string.preference_show_username_title,
        R.string.preference_user_long_click_title,
        R.string.preference_colorize_nicknames_title,
        R.string.preference_bold_username_mentions_title,
        R.string.preference_color_username_mentions_title,
        R.string.custom_user_display_title,
        R.string.preference_show_twitch_gifs_title,
        R.string.modifiers_bttv,
        R.string.modifiers_ffz,
        R.string.modifiers_animations,
        R.string.modifiers_suggestions,
        R.string.modifiers_examples,
        R.string.preference_visible_badges_title,
        R.string.preference_visible_emotes_title,
        R.string.preference_load_message_history_title,
        R.string.preference_load_messages_on_reconnect_title,
        R.string.preference_message_history_dashboard_title,
        R.string.preference_roomstate_title,
        R.string.preference_always_show_pinned_message_title,
        R.string.preference_show_stream_title_in_live_message_title,
    )),
    SearchSection(SettingsNavigation.Developer, R.string.preference_developer_header, listOf(
        R.string.preference_log_viewer_title,
        R.string.preference_debug_mode_title,
        R.string.preference_crash_viewer_title,
        R.string.preference_repeated_sending_title,
        R.string.preference_emote_animation_clock_title,
        R.string.preference_rm_host_title,
        R.string.preference_bypass_command_handling_title,
        R.string.preference_helix_sending_title,
        R.string.preference_eventsub_debug_title,
        R.string.preference_custom_login_title,
        R.string.preference_revoke_token_title,
        R.string.preference_reset_onboarding_title,
        R.string.preference_reset_tour_title,
    )),
    SearchSection(SettingsNavigation.Notifications, R.string.preference_highlights_ignores_header, listOf(
        R.string.preference_notification_title,
        R.string.preference_notification_whisper_title,
        R.string.preference_notification_profile_pictures_title,
        R.string.preference_mention_format_title,
        R.string.highlights,
        R.string.ignores,
    )),
    SearchSection(SettingsNavigation.Streams, R.string.preference_streams_header, listOf(
        R.string.preference_fetch_streams_title,
        R.string.preference_streaminfo_title,
        R.string.preference_streaminfo_category_title,
        R.string.preference_stream_live_messages_title,
        R.string.preference_stream_extensions_title,
        R.string.preference_keep_stream_while_typing_title,
        R.string.preference_pip_title,
    )),
    SearchSection(SettingsNavigation.Tools, R.string.preference_tools_header, listOf(
        R.string.preference_uploader_configure_title,
        R.string.preference_uploader_recent_uploads_title,
        R.string.backup_channels_title,
        R.string.settings,
        R.string.preference_tts_title,
        R.string.preference_tts_queue_title,
        R.string.preference_tts_message_format_title,
        R.string.preference_tts_force_english_title,
        R.string.preference_tts_message_ignore_url_title,
        R.string.preference_tts_message_ignore_emote_title,
        R.string.preference_tts_message_ignore_command_title,
        R.string.preference_tts_ignore_user_name_numbers_title,
        R.string.preference_tts_volume_title,
        R.string.preference_tts_audio_ducking_title,
        R.string.preference_tts_user_ignore_list_title,
    )),
)
