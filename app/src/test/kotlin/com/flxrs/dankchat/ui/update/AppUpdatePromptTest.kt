package com.flxrs.dankchat.ui.update

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.flxrs.dankchat.data.repo.update.AppUpdate
import com.flxrs.dankchat.data.repo.update.AppUpdateState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppUpdatePromptTest {
    @get:Rule
    val compose = createComposeRule()

    private val model = mockk<AppUpdateViewModel>(relaxUnitFun = true)

    private fun show(bytes: Long) {
        val update = AppUpdate("1.1.2", "## Русский\nПравки\n## English\nFixes", "https://example.com/app.apk", bytes)
        every { model.prompt } returns MutableStateFlow(AppUpdateState.Available(update))
        compose.setContent { AppUpdatePrompt(model) }
    }

    @Test
    @Config(qualifiers = "ru")
    fun showsLocalizedSizeBeforeAnyDownloadAndAllowsDismissal() {
        show(25_000_000)
        compose.onNodeWithText("Размер APK · 25", substring = true).assertExists()
        compose.onNodeWithText("Правки").assertExists()
        compose.onNodeWithText("Fixes", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Позже").performClick()
        verify(exactly = 1) { model.dismissPrompt("1.1.2") }
        verify(exactly = 0) { model.advance() }
    }

    @Test
    @Config(qualifiers = "en")
    fun unknownSizeDoesNotShowZeroOrPreventConfirmation() {
        show(0)
        compose.onNodeWithText("APK size", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Fixes").assertExists()
        compose.onNodeWithText("Install").performClick()
        verify(exactly = 1) { model.advance() }
    }
}
