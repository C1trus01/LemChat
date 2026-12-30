package com.flxrs.dankchat.ui.chat.suggestion

import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.repo.emote.Emotes
import com.flxrs.dankchat.data.repo.emote.RecentEmotes
import com.flxrs.dankchat.data.twitch.emote.EmoteType
import com.flxrs.dankchat.data.twitch.emote.GenericEmote
import com.flxrs.dankchat.preferences.chat.ModifierSettings
import com.flxrs.dankchat.preferences.chat.SuggestionType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ModifierSuggestionsTest {
    @Test
    fun modifiersRespectProviderAndInputSettings() = runTest {
        val channel = UserName("example")
        val icon = GenericEmote("s!", "img", "thumb", "icon", 1, EmoteType.GlobalBTTVEmote)
        val provider = SuggestionProvider(
            emoteRepository = mockk { every { getEmotes(channel) } returns flowOf(Emotes(bttvGlobalEmotes = listOf(icon))) },
            usersRepository = mockk(),
            commandRepository = mockk { every { getCustomCommandTriggers() } returns flowOf(emptyList()) },
            emoteUsageRepository = mockk { every { recentEmotes } returns MutableStateFlow(RecentEmotes.EMPTY) },
            emojiRepository = mockk(),
        )
        suspend fun results(word: String, options: ModifierSettings = ModifierSettings(), prefixOnly: Boolean = false) =
            provider.getSuggestions(word, word.length, channel, listOf(SuggestionType.Emotes), prefixOnly, options)
                .first().map { it.toString() }

        assertEquals(listOf("s!"), results("s!"))
        val shown = provider.getSuggestions("s!", 2, channel, listOf(SuggestionType.Emotes)).first().single()
        assertEquals(Suggestion.EmoteSuggestion(icon), shown)
        assertEquals(listOf("ffzSpin"), results("Kappa ffzsp"))
        assertTrue(results("s!", ModifierSettings(bttv = false)).isEmpty())
        assertTrue(results("ffz", ModifierSettings(ffz = false)).isEmpty())
        assertTrue(results("s!", ModifierSettings(suggestions = false)).isEmpty())
        assertTrue(results("ffz", prefixOnly = true).isEmpty())
    }
}
