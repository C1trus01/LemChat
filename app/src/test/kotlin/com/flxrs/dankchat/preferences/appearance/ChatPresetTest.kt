package com.flxrs.dankchat.preferences.appearance

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatPresetTest {
    private fun reload(value: AppearanceSettings) =
        Json.decodeFromString<AppearanceSettings>(Json.encodeToString(value))

    @Test
    fun oldPreferencesRetainTheirLayoutAcrossPresetChangesAndRestarts() {
        val old = Json.decodeFromString<AppearanceSettings>(
            """{"fontSize":18,"lineSeparator":true,"chatSizing":{"badgePercent":135},"chatStyle":{"boldNames":false}}"""
        )
        assertEquals(ChatPreset.Custom, old.chatPreset)
        val compact = reload(old.selectPreset(ChatPreset.Compact))
        val comfortable = reload(compact.selectPreset(ChatPreset.Comfortable))
        val restored = reload(comfortable.selectPreset(ChatPreset.Default)).selectPreset(ChatPreset.Custom)
        assertEquals(old.copy(selectedChatPreset = ChatPreset.Custom), restored)
    }

    @Test
    fun presetsChangeDensityInBothDirections() {
        val defaults = AppearanceSettings()
        assertEquals(ChatPreset.Default, defaults.chatPreset)
        val compact = defaults.selectPreset(ChatPreset.Compact)
        val comfortable = compact.selectPreset(ChatPreset.Comfortable)
        assertTrue(compact.fontSize < defaults.fontSize)
        assertTrue(compact.chatSizing.messageGapDp < defaults.chatSizing.messageGapDp)
        assertTrue(comfortable.fontSize > defaults.fontSize)
        assertTrue(comfortable.chatSizing.messageGapDp > defaults.chatSizing.messageGapDp)
        assertEquals(6, defaults.chatStyle.highlightRadiusDp)
    }

    @Test
    fun manualEditSwitchesToCustomAndReplacesEarlierSavedLayout() {
        val compact = AppearanceSettings(fontSize = 30).selectPreset(ChatPreset.Compact)
        assertEquals(ChatPreset.Compact, compact.editChat { it.copy(fontSize = it.fontSize) }.chatPreset)
        val edited = compact.editChat {
            it.copy(chatStyle = it.chatStyle.copy(highlightRadiusDp = 0, messageArgb = -65536))
        }
        assertEquals(ChatPreset.Custom, edited.chatPreset)
        assertNull(edited.savedCustomLayout)
        val restored = reload(edited.selectPreset(ChatPreset.Default)).selectPreset(ChatPreset.Custom)
        assertEquals(edited, restored)
    }

    @Test
    fun resetClearsCustomEvenWhenDefaultIsSelectedAndPreservesUnrelatedSettings() {
        val unrelated = AppearanceSettings(keepScreenOn = false, trueDarkTheme = true, showInput = false)
        val personal = unrelated.copy(fontSize = 21, checkeredMessages = true, chatStyle = ChatStyle(highlightRadiusDp = 20))
        val reset = reload(personal.selectPreset(ChatPreset.Default).resetChat())
        assertEquals(unrelated.copy(selectedChatPreset = ChatPreset.Default), reset)
        assertEquals(unrelated.copy(selectedChatPreset = ChatPreset.Custom), reset.selectPreset(ChatPreset.Custom))
    }
}
