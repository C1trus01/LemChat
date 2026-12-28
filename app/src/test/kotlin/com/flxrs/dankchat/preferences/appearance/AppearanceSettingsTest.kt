package com.flxrs.dankchat.preferences.appearance

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class AppearanceSettingsTest {
    private val custom = 0xFF0099CC.toInt()

    @Test
    fun `existing settings retain their preset and font size`() {
        val settings = Json.decodeFromString<AppearanceSettings>("""{"accentColor":"Blue","fontSize":18}""")
        assertNull(settings.customAccentArgb)
        assertEquals(AccentColor.Blue, settings.themeSettings.accentColor)
        assertEquals(18, settings.fontSize)
    }

    @Test
    fun `custom accent survives serialization including leading zeroes`() {
        val settings = AppearanceSettings().withAccent(null, custom)
        val restored = Json.decodeFromString<AppearanceSettings>(Json.encodeToString(settings))
        assertEquals(custom, restored.themeSettings.customAccentArgb)
        assertEquals("#0099CC", accentHex(custom))
        assertNull(restored.themeSettings.accentColor)
        assertEquals(PaletteStylePreference.TonalSpot, restored.paletteStyle)
    }

    @Test
    fun `system colors clear custom accent and restore default style`() {
        val settings = AppearanceSettings().withAccent(null, custom).withAccent(null)
        assertNull(settings.themeSettings.customAccentArgb)
        assertNull(settings.themeSettings.accentColor)
        assertEquals(PaletteStylePreference.SystemDefault, settings.paletteStyle)
    }

    @Test
    fun `preset clears custom accent without resetting chosen style`() {
        val settings = AppearanceSettings(paletteStyle = PaletteStylePreference.Vibrant)
            .withAccent(null, custom).withAccent(AccentColor.Citrus)
        assertNull(settings.customAccentArgb)
        assertEquals(AccentColor.Citrus, settings.themeSettings.accentColor)
        assertEquals(PaletteStylePreference.Vibrant, settings.paletteStyle)
    }
}
