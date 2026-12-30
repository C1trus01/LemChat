package com.flxrs.dankchat.preferences.chat

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MediaSettingsTest {
    @Test
    fun legacyMasterSwitchIsRespectedUntilASettingChanges() {
        val old = Json.decodeFromString<ChatSettings>("""{"animateGifs":false}""")
        assertEquals(AnimationOptions(false, false, false, false), old.playback)
        val edited = old.copy(animationOptions = old.playback.copy(gifs = true), paintShadows = false)
        val restored = Json.decodeFromString<ChatSettings>(Json.encodeToString(edited))
        assertTrue(restored.playback.gifs)
        assertFalse(restored.playback.emotes || restored.playback.badges || restored.playback.paints)
        assertFalse(restored.paintShadows)
    }

    @Test
    fun allSixOrdersAreDistinctCompleteAndSerializable() {
        assertEquals(6, EmotePriority.entries.map { it.providers }.distinct().size)
        assertEquals("FFZ → BTTV → 7TV", ChatSettings().emotePriority.label)
        for (order in EmotePriority.entries) {
            assertEquals(VisibleThirdPartyEmotes.entries.toSet(), order.providers.toSet())
            val stored = Json.encodeToString(ChatSettings(emotePriority = order))
            assertEquals(order, Json.decodeFromString<ChatSettings>(stored).emotePriority)
        }
    }
}
