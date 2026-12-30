package com.flxrs.dankchat.preferences.appearance

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ChatStyleTest {
    @Test
    fun oldSettingsUseAutomaticColorsAndPlatformLineHeight() {
        val settings = Json.decodeFromString<AppearanceSettings>("""{"fontSize":18,"lineSeparator":true}""")
        val style = settings.chatStyle
        assertEquals(TextStyle(fontSize = 18.sp), style.textStyle(18.sp))
        assertEquals(FontWeight.Bold, style.nameWeight)
        assertEquals(Color.Black, style.background(Color.Black))
        assertEquals(Color.White, style.message(Color.White))
        assertEquals(Color.Gray, style.timestamp(Color.Gray))
    }

    @Test
    fun changingOneColorDoesNotOverrideOtherChoicesAfterReload() {
        val style = ChatStyle(6, false, Color.Blue.toArgb(), Color.White.toArgb(), Color.Red.toArgb())
        val settings = AppearanceSettings(chatStyle = style)
        val restored = Json.decodeFromString<AppearanceSettings>(Json.encodeToString(settings))
        assertEquals(settings, restored)
        val reset = restored.chatStyle.copy(messageArgb = null)
        assertEquals(Color.Blue, reset.background(Color.Black))
        assertEquals(Color.Gray, reset.message(Color.Gray))
        assertEquals(Color.Red, reset.timestamp(Color.Black))
        assertEquals(FontWeight.Normal, reset.nameWeight)
        assertEquals(30.sp, reset.textStyle(20.sp).lineHeight)
    }

    @Test
    fun importedSpacingStaysWithinBounds() {
        assertEquals(TextStyle(fontSize = 20.sp), ChatStyle(-1).textStyle(20.sp))
        assertEquals((24 + ChatStyle.MAX_SPACING).sp, ChatStyle(500).textStyle(20.sp).lineHeight)
    }
}
