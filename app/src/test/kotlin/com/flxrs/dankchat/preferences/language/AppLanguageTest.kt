package com.flxrs.dankchat.preferences.language

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

internal class AppLanguageTest {
    @Test
    fun `picker offers only Russian and English in addition to the system option`() {
        assertEquals(listOf("ru", "en"), AppLanguage.AVAILABLE)
        assertEquals(listOf("Русский", "English"), AppLanguage.AVAILABLE.map(AppLanguage::displayName))
    }

    @Test
    fun `regional preferences use the corresponding supported language`() {
        assertEquals("ru", AppLanguage.matchAvailable("ru-RU"))
        assertEquals("ru", AppLanguage.matchAvailable("ru-KZ,en"))
        assertEquals("en", AppLanguage.matchAvailable("en-GB"))
    }

    @Test
    fun `removed languages fall back to the system option`() {
        listOf("", "ar", "uk-UA", "de-DE", "zh-Hant-TW", "fr,en").forEach {
            assertEquals(AppLanguage.SYSTEM, AppLanguage.matchAvailable(it))
        }
    }
}
