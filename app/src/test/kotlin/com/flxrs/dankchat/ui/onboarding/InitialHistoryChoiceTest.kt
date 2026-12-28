package com.flxrs.dankchat.ui.onboarding

import com.flxrs.dankchat.preferences.chat.ChatSettings
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class InitialHistoryChoiceTest {
    @Test
    fun `declining history also disables loading after reconnect`() {
        val settings = ChatSettings(showTimestamps = false)
        val result = settings.withInitialHistoryChoice(false)
        assertEquals(settings.copy(loadMessageHistory = false, loadMessageHistoryOnReconnect = false), result)
    }

    @Test
    fun `changing the onboarding choice updates both history options`() {
        val settings = ChatSettings(loadMessageHistory = false, loadMessageHistoryOnReconnect = false)
        assertEquals(settings.copy(loadMessageHistory = true, loadMessageHistoryOnReconnect = true), settings.withInitialHistoryChoice(true))
    }
}
