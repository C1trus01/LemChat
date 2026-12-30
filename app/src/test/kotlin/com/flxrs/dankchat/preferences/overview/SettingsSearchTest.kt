package com.flxrs.dankchat.preferences.overview

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class SettingsSearchTest {
    @Test
    fun `modifier codes do not match ordinary letters`() {
        val effects = searchKey("Эффекты BTTV w! s! p! ffzJam")
        assertTrue(matchesSetting("W! s! p!", effects))
        assertTrue(matchesSetting("ffzJam s!", effects))
        assertFalse(matchesSetting("s!", searchKey("Settings")))
        assertFalse(matchesSetting("s!", searchKey("Effects p!")))
        assertTrue(matchesSetting("settings!", searchKey("Settings")))
    }

    @Test
    fun `matches words in any order and ignores case and diacritics`() {
        assertTrue(matchesSetting("СЧЕТЧИК всегда", searchKey("Всегда показывать счётчик")))
        assertTrue(matchesSetting("apercu", searchKey("Aperçu du chat")))
        assertTrue(matchesSetting("color 7TV", searchKey("7tv — Color")))
    }

    @Test
    fun `matches localized backup actions and target in either order`() {
        val key = searchKey("Каналы Channels Импортировать Экспортировать Import Export backup")
        assertTrue(matchesSetting("экспорт каналы", key))
        assertTrue(matchesSetting("channels import", key))
        assertFalse(matchesSetting("export settings", key))
    }

    @Test
    fun `matches non Latin scripts and rejects unrelated queries`() {
        assertTrue(matchesSetting("聊天", searchKey("聊天预览")))
        assertTrue(matchesSetting("الدردشة", searchKey("معاينة الدردشة")))
        assertFalse(matchesSetting("7TV color", searchKey("7TV")))
        assertFalse(matchesSetting("... ", searchKey("Any title")))
    }
}
