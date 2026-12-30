package com.flxrs.dankchat.preferences.storage

import android.app.Application
import android.content.SharedPreferences
import com.flxrs.dankchat.data.repo.update.AppUpdate
import com.flxrs.dankchat.data.repo.update.AppUpdateRepository
import com.flxrs.dankchat.data.repo.update.AppUpdateState
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class StorageRepositoryTest {
    @TempDir lateinit var root: File

    @Test
    fun automaticCleanupRespectsSwitchAndActiveUpdates() = runTest {
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val app = mockk<Application>()
        every { app.cacheDir } returns root.resolve("cache")
        every { app.filesDir } returns root.resolve("files")
        every { app.getSharedPreferences(any(), any()) } returns prefs
        val dispatchers = mockk<DispatchersProvider>()
        every { dispatchers.io } returns Dispatchers.Unconfined
        val updates = AppUpdateRepository(app, mockk(), mockk(), dispatchers)
        val storage = StorageRepository(app, updates, dispatchers)
        val apk = app.cacheDir.resolve("updates/update.apk")
        val data = app.filesDir.resolve("emote_cache/global.json")
        for (file in listOf(apk, data)) {
            file.parentFile.mkdirs()
            file.writeText("cache")
            file.setLastModified(System.currentTimeMillis() - 31.days.inWholeMilliseconds)
        }
        every { prefs.getBoolean("cleanOldFiles", true) } returns false
        storage.autoClean()
        assertTrue(apk.exists() && data.exists())

        val field = AppUpdateRepository::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val state = field.get(updates) as MutableStateFlow<AppUpdateState>
        val update = AppUpdate("1.2.0", null, "", 128L)
        state.value = AppUpdateState.Downloading(update, null)
        every { prefs.getBoolean("cleanOldFiles", true) } returns true
        storage.autoClean()
        assertTrue(apk.exists())
        assertFalse(data.exists())
        state.value = AppUpdateState.ReadyToInstall(update)
        assertFalse(storage.clear(Category.Updates))
        assertTrue(apk.exists())
        state.value = AppUpdateState.Idle
        assertTrue(storage.clear(Category.Updates))
        assertFalse(apk.exists())
    }
}
