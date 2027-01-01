package com.flxrs.dankchat.data.twitch.message

import android.app.Application
import com.flxrs.dankchat.data.UserId
import com.flxrs.dankchat.data.UserName
import com.flxrs.dankchat.utils.TextResource
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "ru")
class RoomStateDurationTest {
    private fun render(text: TextResource): String {
        require(text is TextResource.Res)
        val args = text.args.map { if (it is TextResource) render(it) else it }
        return RuntimeEnvironment.getApplication().getString(text.id, *args.toTypedArray())
    }

    private fun followers(minutes: Int) = RoomState(
        UserName("channel"), UserId("1"), mapOf(RoomStateTag.FOLLOW to minutes),
    ).toDisplayTextResources().joinToString { render(it) }

    @Test
    fun followerModeUsesOneExactUnit() {
        assertEquals("", followers(-1))
        assertEquals("Только фолловеры", followers(0))
        assertEquals("Только фолловеры (7д)", followers(7 * 1440))
        assertEquals("Только фолловеры (30д)", followers(30 * 1440))
        assertEquals("Только фолловеры (90д)", followers(90 * 1440))
        assertEquals("Только фолловеры (36ч)", followers(36 * 60))
        assertEquals("Только фолловеры (90мин)", followers(90))
    }

    @Test
    fun slowModeKeepsSeconds() {
        assertEquals("120с", render(slowModeDuration(120)))
        assertEquals("65с", render(slowModeDuration(65)))
    }

    @Test
    @Config(qualifiers = "en")
    fun englishUsesTheSameUnits() {
        assertEquals("Follower only (90d)", followers(90 * 1440))
        assertEquals("Follower only (1h)", followers(60))
        assertEquals("Follower only (90m)", followers(90))
        assertEquals("65s", render(slowModeDuration(65)))
    }
}
