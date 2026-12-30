package com.flxrs.dankchat.preferences.appearance

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flxrs.dankchat.R
import com.flxrs.dankchat.preferences.components.PreferenceItem
import com.flxrs.dankchat.preferences.components.PreferenceListDialog
import kotlinx.collections.immutable.toImmutableList
import com.flxrs.dankchat.preferences.components.SliderPreferenceItem
import com.flxrs.dankchat.preferences.components.SwitchPreferenceItem
import com.flxrs.dankchat.ui.chat.messages.common.rememberAdaptiveTextColor
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatAppearanceScreen(onBack: () -> Unit) {
    val vm = koinViewModel<AppearanceSettingsViewModel>()
    val settings = vm.settings.collectAsStateWithLifecycle().value.settings
    val style = settings.chatStyle
    val sizing = settings.chatSizing
    val fontSize = settings.fontSize
    val onInteraction: (AppearanceSettingsInteraction) -> Unit = { vm.onInteraction(it) }
    fun update(transform: (ChatStyle) -> ChatStyle) = onInteraction(AppearanceSettingsInteraction.Style(transform))

    val context = LocalContext.current
    var value by remember(fontSize) { mutableFloatStateOf(fontSize.toFloat()) }
    val summary = remember(value) { getFontSizeSummary(value.roundToInt(), context) }
    var emotes by remember(sizing.emotePercent) { mutableFloatStateOf(sizing.emotePercent.coerceIn(ChatSizing.scaleRange).toFloat()) }
    var badges by remember(sizing.badgePercent) { mutableFloatStateOf(sizing.badgePercent.coerceIn(ChatSizing.scaleRange).toFloat()) }
    var gap by remember(sizing.messageGapDp) { mutableFloatStateOf(sizing.messageGapDp.coerceIn(ChatSizing.gapRange).toFloat()) }
    val scale = ChatSizing.scaleRange
    var spacing by remember(style.lineSpacingSp) { mutableFloatStateOf(style.lineSpacingSp.toFloat()) }
    var radius by remember(style.highlightRadiusDp) { mutableFloatStateOf(style.highlightRadiusDp.coerceIn(0, ChatStyle.MAX_RADIUS).toFloat()) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.chat_reset)) },
            text = { Text(stringResource(R.string.chat_reset_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onInteraction(AppearanceSettingsInteraction.ResetChat)
                }) { Text(stringResource(R.string.chat_reset_action)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.chat_appearance_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            },
        )
    }) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val limit = maxHeight * 0.46f
            Column {
                Box(Modifier.fillMaxWidth().heightIn(max = limit).verticalScroll(rememberScrollState())) {
                    ChatAppearancePreview(
                        value.roundToInt(), settings.lineSeparator, settings.checkeredMessages,
                        ChatSizing(emotes.roundToInt(), badges.roundToInt(), gap.roundToInt()),
                        style.copy(lineSpacingSp = spacing.roundToInt(), highlightRadiusDp = radius.roundToInt()),
                    )
                }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    val presets = remember { ChatPreset.entries.toImmutableList() }
                    val labels = listOf(
                        stringResource(R.string.chat_default),
                        stringResource(R.string.chat_compact),
                        stringResource(R.string.chat_comfortable),
                        stringResource(R.string.chat_custom),
                    ).toImmutableList()
                    PreferenceListDialog(
                        title = stringResource(R.string.chat_preset),
                        summary = labels[presets.indexOf(settings.chatPreset)],
                        values = presets,
                        entries = labels,
                        selected = settings.chatPreset,
                        onChange = { onInteraction(AppearanceSettingsInteraction.Preset(it)) },
                    )
                    SliderPreferenceItem(
                        title = stringResource(R.string.preference_font_size_title),
                        value = value,
                        range = 10f..40f,
                        onDrag = { value = it },
                        onDragFinish = { onInteraction(AppearanceSettingsInteraction.FontSize(value.roundToInt())) },
                        summary = summary,
                    )

                    SliderPreferenceItem(
                        title = stringResource(R.string.appearance_emote_size),
                        value = emotes,
                        range = scale.first.toFloat()..scale.last.toFloat(),
                        steps = (scale.last - scale.first) / 5 - 1,
                        valueSuffix = "%",
                        onDrag = { emotes = it },
                        onDragFinish = { onInteraction(AppearanceSettingsInteraction.EmoteSize(emotes.roundToInt())) },
                    )
                    SliderPreferenceItem(
                        title = stringResource(R.string.appearance_badge_size),
                        value = badges,
                        range = scale.first.toFloat()..scale.last.toFloat(),
                        steps = (scale.last - scale.first) / 5 - 1,
                        valueSuffix = "%",
                        onDrag = { badges = it },
                        onDragFinish = { onInteraction(AppearanceSettingsInteraction.BadgeSize(badges.roundToInt())) },
                    )
                    SliderPreferenceItem(
                        title = stringResource(R.string.appearance_message_gap),
                        value = gap,
                        range = ChatSizing.gapRange.first.toFloat()..ChatSizing.gapRange.last.toFloat(),
                        valueSuffix = " dp",
                        onDrag = { gap = it },
                        onDragFinish = { onInteraction(AppearanceSettingsInteraction.MessageGap(gap.roundToInt())) },
                    )
                    SliderPreferenceItem(
                        title = stringResource(R.string.chat_line_spacing),
                        value = spacing,
                        range = 0f..ChatStyle.MAX_SPACING.toFloat(),
                        valueSuffix = " sp",
                        onDrag = { spacing = it },
                        onDragFinish = { update { it.copy(lineSpacingSp = spacing.roundToInt()) } },
                    )
                    SliderPreferenceItem(
                        title = stringResource(R.string.chat_highlight_radius),
                        value = radius,
                        range = 0f..ChatStyle.MAX_RADIUS.toFloat(),
                        valueSuffix = " dp",
                        onDrag = { radius = it },
                        onDragFinish = { update { it.copy(highlightRadiusDp = radius.roundToInt()) } },
                    )
                    SwitchPreferenceItem(
                        title = stringResource(R.string.chat_bold_names),
                        isChecked = style.boldNames,
                        onClick = { bold -> update { it.copy(boldNames = bold) } },
                    )
                    HorizontalDivider()
                    val background = MaterialTheme.colorScheme.background
                    val automatic = rememberAdaptiveTextColor(style.background(background))
                    ChatColor(stringResource(R.string.chat_background_color), style.backgroundArgb, background) { color ->
                        update { it.copy(backgroundArgb = color) }
                    }
                    ChatColor(stringResource(R.string.chat_message_color), style.messageArgb, automatic) { color ->
                        update { it.copy(messageArgb = color) }
                    }
                    ChatColor(stringResource(R.string.chat_timestamp_color), style.timestampArgb, automatic) { color ->
                        update { it.copy(timestampArgb = color) }
                    }
                    HorizontalDivider()
                    SwitchPreferenceItem(
                        title = stringResource(R.string.preference_line_separator_title),
                        isChecked = settings.lineSeparator,
                        onClick = { onInteraction(AppearanceSettingsInteraction.LineSeparator(it)) },
                    )
                    SwitchPreferenceItem(
                        title = stringResource(R.string.preference_checkered_lines_title),
                        summary = stringResource(R.string.preference_checkered_lines_summary),
                        isChecked = settings.checkeredMessages,
                        onClick = { onInteraction(AppearanceSettingsInteraction.CheckeredMessages(it)) },
                    )
                    HorizontalDivider()
                    PreferenceItem(
                        title = stringResource(R.string.chat_reset),
                        onClick = { confirmReset = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatColor(title: String, argb: Int?, automatic: Color, onSelect: (Int?) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    PreferenceItem(
        title = title,
        summary = argb?.let(::accentHex) ?: stringResource(R.string.chat_auto_color),
        onClick = { open = true },
    )
    if (open) {
        ColorPickerDialog(title, argb ?: automatic.toArgb(), onClose = { open = false },
            onReset = { onSelect(null) }, onSelect = onSelect)
    }
}
