package com.flxrs.dankchat.preferences.appearance

import androidx.compose.ui.unit.dp
import com.flxrs.dankchat.ui.chat.emote.emoteBaseHeight
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ChatSizingTest {
    @Test
    fun oldPreferencesKeepTheOriginalLayout() {
        val settings = Json.decodeFromString<AppearanceSettings>("""{"fontSize":18,"lineSeparator":true}""")
        assertEquals(18, settings.fontSize)
        assertEquals(emoteBaseHeight(18f), settings.chatSizing.emoteHeight(18f))
        assertEquals(emoteBaseHeight(18f), settings.chatSizing.badgeHeight(18f))
        assertEquals(3.dp, settings.chatSizing.verticalPadding)
    }

    @Test
    fun sizeControlsSurviveReloadWithoutChangingTheFontOrColors() {
        val before = AppearanceSettings(fontSize = 17, checkeredMessages = true)
        val changed = before.copy(chatSizing = ChatSizing(150, 75, 12))
        val restored = Json.decodeFromString<AppearanceSettings>(Json.encodeToString(changed))
        assertEquals(changed, restored)
        assertEquals(before.themeSettings, restored.themeSettings)
        assertEquals(17, restored.fontSize)
        assertEquals(emoteBaseHeight(17f) * 1.5f, restored.chatSizing.emoteHeight(17f))
        assertEquals(emoteBaseHeight(17f) * .75f, restored.chatSizing.badgeHeight(17f))
        assertEquals(6.dp, restored.chatSizing.verticalPadding)
    }

    @Test
    fun clampInvalidImportedValuesBeforeLayout() {
        val small = ChatSizing(-1, 0, -3)
        val large = ChatSizing(999, 201, 60)
        assertEquals(0.dp, small.verticalPadding)
        assertEquals(12.dp, large.verticalPadding)
        for (font in listOf(10f, 14f, 40f)) {
            assertEquals(emoteBaseHeight(font) * .5f, small.badgeHeight(font))
            assertEquals(emoteBaseHeight(font) * .5f, small.emoteHeight(font))
            assertEquals(emoteBaseHeight(font) * 2f, large.badgeHeight(font))
            assertEquals(emoteBaseHeight(font) * 2f, large.emoteHeight(font))
        }
    }
}
