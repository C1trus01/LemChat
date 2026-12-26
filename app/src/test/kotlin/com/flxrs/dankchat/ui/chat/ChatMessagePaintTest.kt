package com.flxrs.dankchat.ui.chat

import android.app.Application
import com.flxrs.dankchat.data.DisplayName
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.data.chat.ChatItem
import com.flxrs.dankchat.data.repo.UserDisplayRepository
import com.flxrs.dankchat.data.repo.chat.UsersRepository
import com.flxrs.dankchat.data.repo.emote.SevenTVCosmeticsRepository
import com.flxrs.dankchat.data.repo.emote.SevenTVPaint
import com.flxrs.dankchat.data.twitch.message.PrivMessage
import com.flxrs.dankchat.data.twitch.message.UserDisplay
import com.flxrs.dankchat.preferences.chat.ChatSettings
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ChatMessagePaintTest {
    private val paint = SevenTVPaint("paint", SevenTVPaint.Fill.Image("https://example.org/paint"), null)
    private val name = UserName("alice")
    private val id = UserId("42")

    private fun render(customColor: Int?, colorMentions: Boolean = true): ChatMessageUiState.PrivMessageUi {
        val display = UserDisplay(null, customColor)
        val users = mockk<UsersRepository>()
        every { users.findDisplayName(any(), any()) } returns null
        every { users.getCachedUserColor(name) } returns null
        every { users.getCachedUserId(name) } returns id
        val cosmetics = mockk<SevenTVCosmeticsRepository>()
        every { cosmetics.paintFor(id) } returns paint
        every { cosmetics.paintForName(name) } returns paint
        val displays = mockk<UserDisplayRepository>()
        every { displays.findMatchingUserDisplay(name) } returns display
        val message =
            PrivMessage(
                channel = UserName("channel"),
                sourceChannel = null,
                userId = id,
                name = name,
                displayName = DisplayName("Alice"),
                message = "@alice",
                tags = emptyMap(),
                userDisplay = display,
            )
        val settings = ChatSettings(sevenTVPaints = true, colorUsernameMentions = colorMentions)
        return ChatMessageMapper(users, cosmetics, displays).mapToUiState(ChatItem(message), settings, mockk(), false) as ChatMessageUiState.PrivMessageUi
    }

    @Test
    fun customColorOverridesBothPaints() {
        val message = render(0xffabcdef.toInt())
        assertNull(message.namePaint)
        assertNull(message.usernameMentions.single().paint)
        assertEquals(0xffabcdef.toInt(), message.usernameMentions.single().rawColor)
    }

    @Test
    fun mentionPaintRespectsMentionColors() {
        val message = render(null)
        assertEquals(paint, message.namePaint)
        assertEquals(paint, message.usernameMentions.single().paint)
        assertNull(render(null, colorMentions = false).usernameMentions.single().paint)
    }
}
