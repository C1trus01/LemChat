package com.flxrs.dankchat.ui.chat

import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmote
import com.flxrs.dankchat.ui.chat.emote.cacheKey
import com.flxrs.dankchat.data.twitch.emote.ChatMessageEmoteType
import com.flxrs.dankchat.data.twitch.emote.EmoteEffect
import com.flxrs.dankchat.preferences.chat.ChatSettings
import com.flxrs.dankchat.preferences.chat.ModifierSettings
import com.flxrs.dankchat.ui.chat.emote.displayWidth
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.json.Json
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmoteModifiersTest {
    @Test
    fun requestedBttvChainsKeepTheBaseEmote() {
        for (prefix in listOf("s! p! ", "w! s! p! ")) {
            val text = prefix + "FeelsGoodMan"
            val base = EmoteUi("FeelsGoodMan", persistentListOf("url"), prefix.length..text.length, true, false, 1, persistentListOf())
            val result = listOf(base).withModifiers(text, ModifierSettings(), true).single()
            val expected = mutableSetOf(EmoteEffect.Shake, EmoteEffect.Party)
            if (prefix.startsWith("w!")) expected.add(EmoteEffect.Wide)
            assertEquals(expected, result.effects.toSet())
            assertEquals(0..text.length, result.position)
            assertEquals(base.urls, result.urls)
            assertTrue(result.animateEffects)
        }
    }

    private fun parse(text: String, options: ModifierSettings = ModifierSettings(), animate: Boolean = true) =
        Regex("Kappa").findAll(text).map {
            EmoteUi("Kappa", persistentListOf("url"), it.range.first..it.range.last + 1, true, true, 1, persistentListOf())
        }.toList().withModifiers(text, options, animate)

    @Test
    fun allCodesHaveOneDirectionAndKeepOriginalImage() {
        assertEquals(9, EmoteEffect.entries.count { it.prefix })
        assertEquals(12, EmoteEffect.entries.count { !it.prefix })
        for (effect in EmoteEffect.entries) {
            val text = if (effect.prefix) "${effect.code} Kappa" else "Kappa ${effect.code}"
            val emote = parse(text).single()
            assertEquals(setOf(effect), emote.effects.toSet())
            assertEquals(0..text.length, emote.position)
            assertEquals(effect.animated, emote.animateEffects)
            assertEquals("Kappa", emote.code)
            assertTrue(emote.isAnimated)
            val reverse = text.split(' ').reversed().joinToString(" ")
            assertTrue(parse(reverse).single().effects.isEmpty())
        }
    }

    @Test
    fun combinedEffectsPreserveOffsetsAndLeaveNextEmoteAlone() {
        val text = "🍋 привет w! s! p! Kappa ffzSpin ffzX Kappa https://example.org"
        val (first, second) = parse(text)
        assertEquals("w! s! p! Kappa ffzSpin ffzX", text.substring(first.position.first, first.position.last))
        assertEquals(5, first.effects.size)
        assertEquals(112, first.effects.displayWidth(20, 28))
        assertEquals(20, second.effects.displayWidth(20, 28))
        assertEquals(text.lastIndexOf("Kappa"), second.position.first)
        assertTrue(second.effects.isEmpty())
    }

    @Test
    fun standaloneAndPartialWordsAreNeverSwallowed() {
        for (text in listOf("yes! Kappa", "s! hello Kappa", "Kappa ffzSpinach", "S! Kappa", "Kappa ffzW!", "s!\nKappa")) {
            val emote = parse(text).single()
            assertTrue(emote.effects.isEmpty(), text)
            assertEquals(text.indexOf("Kappa"), emote.position.first)
        }
        assertTrue(parse("s! ffzSpin").isEmpty())
    }

    @Test
    fun joinOnlyRemovesGapBetweenAdjacentEmotes() {
        assertTrue(parse("Kappa z! Kappa").first().joinNext)
        assertFalse(parse("Kappa hello z! Kappa").first().joinNext)
        assertFalse(parse("Kappa  z! Kappa").first().joinNext)
    }

    @Test
    fun switchesWorkIndependently() {
        val text = "s! Kappa ffzSpin"
        assertEquals(3..text.length, parse(text, ModifierSettings(bttv = false)).single().position)
        assertEquals(0..8, parse(text, ModifierSettings(ffz = false)).single().position)
        assertEquals(3..8, parse(text, ModifierSettings(bttv = false, ffz = false)).single().position)
        assertFalse(parse(text, ModifierSettings(animated = false)).single().animateEffects)
        assertFalse(parse(text, animate = false).single().animateEffects)
    }

    @Test
    fun allProvidersKeepTheirImageLayersAndTapTargets() {
        val types = listOf(
            ChatMessageEmoteType.TwitchEmote,
            ChatMessageEmoteType.GlobalBTTVEmote,
            ChatMessageEmoteType.GlobalFFZEmote(null),
            ChatMessageEmoteType.GlobalSevenTVEmote(null, null),
        )
        for (type in types) {
            val base = ChatMessageEmote(6..11, "base", "123", "Kappa", 1, type, type == ChatMessageEmoteType.TwitchEmote)
            val overlay = base.copy(url = "overlay", id = "456", isOverlayEmote = true)
            val image = EmoteUi(
                base.code, persistentListOf(base.url, overlay.url), base.position, true, base.isTwitch,
                1, persistentListOf(base, overlay),
            )
            val result = listOf(image).withModifiers("s! p! Kappa ffzW", ModifierSettings(), true).single()
            assertEquals(image.emotes, result.emotes)
            assertEquals(image.urls, result.urls)
            assertEquals(image.cacheKey(28), result.cacheKey(28))
            assertTrue(result.animateEffects)
            assertEquals(3, result.effects.size)
        }
    }

    @Test
    fun modifierIconsStayClickableUnlessConsumedByARealEmote() {
        fun icon(code: String, start: Int): EmoteUi {
            val type = if (code.endsWith('!')) ChatMessageEmoteType.GlobalBTTVEmote else ChatMessageEmoteType.GlobalFFZEmote(null)
            val source = ChatMessageEmote(start..start + code.length, "url", code, code, 1, type)
            return EmoteUi(code, persistentListOf("url"), source.position, false, false, 1, persistentListOf(source))
        }
        val text = "ffzJam s! w! Kappa ffzSpin s!"
        val icons = listOf(icon("ffzJam", 0), icon("s!", 7), icon("w!", 10), icon("ffzSpin", 19), icon("s!", 27))
        val base = parse(text, ModifierSettings(bttv = false, ffz = false)).single()
        val all = (icons + base).sortedBy { it.position.first }
        val rendered = all.withModifiers(text, ModifierSettings(), true)
        assertEquals(listOf("ffzJam", "Kappa", "s!"), rendered.map { it.code })
        assertEquals(7..26, rendered[1].position)
        assertEquals(3, rendered[1].effects.size)
        assertEquals(icons.last(), rendered.last())
        assertEquals(all, all.withModifiers(text, ModifierSettings(false, false), true).toList())
        assertEquals(icons, icons.withModifiers(text, ModifierSettings(), true).toList())
    }

    @Test
    fun consumedFfzIconsPassSevenTvLayersToTheBaseInMessageOrder() {
        // After adjustOverlayEmotes, each zero-width layer shares its preceding token's range.
        val text = "s! Kappa ffzW ffzX Kappa"
        val (base, next) = parse(text, ModifierSettings(false, false))
        fun stack(code: String, start: Int, type: ChatMessageEmoteType, overlay: String): EmoteUi {
            val source = ChatMessageEmote(start..start + code.length, code, code, code, 1, type)
            val layer = ChatMessageEmote(source.position, overlay, overlay, overlay, 1,
                ChatMessageEmoteType.GlobalSevenTVEmote(null, null), isOverlayEmote = true)
            return EmoteUi(code, persistentListOf(code, overlay), source.position, true, false, 1, persistentListOf(source, layer))
        }
        val image = stack("Kappa", base.position.first, ChatMessageEmoteType.TwitchEmote, "hat")
        val wide = stack("ffzW", 9, ChatMessageEmoteType.GlobalFFZEmote(null), "glasses")
        val mirror = stack("ffzX", 14, ChatMessageEmoteType.GlobalFFZEmote(null), "sparkles")
        val input = listOf(image, wide, mirror, next)
        val result = input.withModifiers(text, ModifierSettings(), true)
        val combined = result.first()
        assertEquals(listOf("Kappa", "hat", "glasses", "sparkles"), combined.urls)
        assertEquals(combined.urls, combined.emotes.map { it.code })
        assertEquals(setOf(EmoteEffect.Shake, EmoteEffect.FfzWide, EmoteEffect.FfzMirror), combined.effects)
        assertEquals(0..18, combined.position)
        assertEquals(next, result[1])
        assertEquals(input.drop(1), input.withModifiers(text, ModifierSettings(ffz = false), true).drop(1))
    }

    @Test
    fun oldSettingsCanBeReadAndNewSettingsRoundTrip() {
        val old = Json.decodeFromString<ChatSettings>("""{"animateGifs":false}""")
        assertFalse(old.animateGifs)
        assertEquals(ModifierSettings(), old.modifiers)
        val changed = old.copy(modifiers = ModifierSettings(false, true, false, false))
        assertEquals(changed, Json.decodeFromString<ChatSettings>(Json.encodeToString(changed)))
    }
}
