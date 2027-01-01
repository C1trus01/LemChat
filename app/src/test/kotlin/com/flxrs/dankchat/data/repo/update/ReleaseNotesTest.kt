package com.flxrs.dankchat.data.repo.update

import android.app.Application
import android.content.res.Configuration
import com.flxrs.dankchat.BuildConfig
import com.flxrs.dankchat.R
import com.flxrs.dankchat.data.api.github.GitHubApiClient
import com.flxrs.dankchat.data.api.github.dto.GitHubAssetDto
import com.flxrs.dankchat.data.api.github.dto.GitHubReleaseDto
import com.flxrs.dankchat.di.DispatchersProvider
import com.flxrs.dankchat.ui.changelog.DankChatVersion
import com.flxrs.dankchat.ui.update.AppUpdateViewModel
import com.flxrs.dankchat.ui.update.apkSizeLabel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "ru")
class ReleaseNotesTest {
    @Test
    fun laterThenSettingsReopensThePromptWithoutDownloading() {
        val api = mockk<GitHubApiClient>()
        val http = mockk<OkHttpClient>()
        val dispatchers = mockk<DispatchersProvider>()
        every { dispatchers.io } returns Dispatchers.Unconfined
        val release = GitHubReleaseDto("v9.0.0", "Changes", listOf(GitHubAssetDto("LemChat.apk", "https://example.com/app.apk", 42)))
        coEvery { api.getLatestRelease(any()) } returns Result.success(release)
        val repository = AppUpdateRepository(RuntimeEnvironment.getApplication(), api, http, dispatchers)
        val model = AppUpdateViewModel(repository)
        model.onSettingsClick()
        val available = model.state.value as AppUpdateState.Available
        model.dismissPrompt(available.update.version)
        repository.check(isManual = false)
        assertEquals(available.update.version, repository.dismissedVersion.value)
        model.onSettingsClick()
        assertNull(repository.dismissedVersion.value)
        assertEquals(available, model.state.value)
        verify(exactly = 0) { http.newCall(any()) }
    }

    @Test
    fun installedNotesMatchVersionAndFollowSystemOrAppLanguage() {
        val app = RuntimeEnvironment.getApplication()
        val installed = assertNotNull(DankChatVersion.LATEST_CHANGELOG)
        assertEquals(BuildConfig.VERSION_NAME, installed.version.formattedString())
        val body = app.resources.openRawResource(installed.notes).bufferedReader().use { it.readText() }
        val release = GitHubReleaseDto("v9.0.0", body, listOf(GitHubAssetDto("LemChat.apk", "https://example.com/app.apk", 25000000)))
        val update = assertNotNull(release.toAppUpdate(BuildConfig.VERSION_NAME))
        for (locale in listOf(null, Locale.ENGLISH, Locale.forLanguageTag("ru"), Locale.FRENCH)) {
            val context = if (locale == null) app else app.createConfigurationContext(
                Configuration(app.resources.configuration).apply { setLocale(locale) },
            )
            val russian = locale == null || locale.language == "ru"
            val lang = context.getString(R.string.app_update_notes_language)
            assertEquals(if (russian) "ru" else "en", lang)
            val notes = assertNotNull(releaseNotes(update.notes, lang))
            assertTrue(notes.startsWith("• "))
            assertEquals(russian, notes.contains("сообщений"))
            assertEquals(!russian, notes.contains("messages"))
            assertFalse(notes.contains("##"))
            val size = assertNotNull(apkSizeLabel(context, update.apkSize))
            assertTrue(size.contains("25"), size)
            assertTrue(size.contains(if (russian) "Размер APK" else "APK size"), size)
        }
        assertNull(apkSizeLabel(app, 0))
        assertNull(apkSizeLabel(app, -1))
    }

    @Test
    fun handlesOlderNotesAndMissingTranslations() {
        assertNull(releaseNotes("  ", "ru"))
        assertNull(releaseNotes(null, "en"))
        assertEquals("Changes\n• Fix", releaseNotes("## Changes\r\n- Fix", "ru"))
        assertEquals("Fix", releaseNotes("# LemChat\r\n## RU\r\n\r\n## EN\r\nFix", "ru"))
        assertEquals("Правки", releaseNotes("## Русский\nПравки", "en"))
        assertEquals("Fix", releaseNotes("## English\nFix\n## Русский\nПравки", "en"))
    }
}
