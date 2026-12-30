package com.flxrs.dankchat.preferences.appearance

import kotlinx.serialization.Serializable

@Serializable
enum class ChatPreset { Default, Compact, Comfortable, Custom }

@Serializable
data class ChatLayout(
    val fontSize: Int = 14,
    val sizing: ChatSizing = ChatSizing(),
    val style: ChatStyle = ChatStyle(),
    val separator: Boolean = false,
    val checkered: Boolean = false,
)

private val defaultLayout = ChatLayout()
private val compactLayout = ChatLayout(fontSize = 13, sizing = ChatSizing(90, 90, 2))
private val comfortableLayout = ChatLayout(fontSize = 16, sizing = ChatSizing(messageGapDp = 10), style = ChatStyle(lineSpacingSp = 2))

private fun AppearanceSettings.layout() = ChatLayout(fontSize, chatSizing, chatStyle, lineSeparator, checkeredMessages)

// Settings saved before presets existed may already contain a personalized layout.
val AppearanceSettings.chatPreset: ChatPreset
    get() = selectedChatPreset ?: if (layout() == defaultLayout) ChatPreset.Default else ChatPreset.Custom

private fun AppearanceSettings.applyLayout(preset: ChatPreset, layout: ChatLayout, saved: ChatLayout?) = copy(
    selectedChatPreset = preset,
    savedCustomLayout = saved,
    fontSize = layout.fontSize,
    chatSizing = layout.sizing,
    chatStyle = layout.style,
    lineSeparator = layout.separator,
    checkeredMessages = layout.checkered,
)

fun AppearanceSettings.selectPreset(preset: ChatPreset): AppearanceSettings {
    if (chatPreset == preset) return this
    val saved = if (chatPreset == ChatPreset.Custom) layout() else savedCustomLayout
    val target = when (preset) {
        ChatPreset.Default -> defaultLayout
        ChatPreset.Compact -> compactLayout
        ChatPreset.Comfortable -> comfortableLayout
        ChatPreset.Custom -> saved ?: layout()
    }
    return applyLayout(preset, target, if (preset == ChatPreset.Custom) null else saved)
}

fun AppearanceSettings.editChat(change: (AppearanceSettings) -> AppearanceSettings): AppearanceSettings {
    val edited = change(this)
    if (edited == this) return this
    return edited.copy(selectedChatPreset = ChatPreset.Custom, savedCustomLayout = null)
}

fun AppearanceSettings.resetChat() = applyLayout(ChatPreset.Default, defaultLayout, null)
