package com.flxrs.dankchat.preferences.storage

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.imageLoader
import com.flxrs.dankchat.data.api.cache.ImageCache
import com.flxrs.dankchat.data.api.cache.MIB
import com.flxrs.dankchat.data.repo.update.AppUpdateRepository
import com.flxrs.dankchat.di.DispatchersProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StorageTestApplication : Application(), SingletonImageLoader.Factory {
    override fun newImageLoader(context: PlatformContext) = ImageLoader.Builder(this)
        .diskCache { ImageCache(cacheDir.resolve("image_cache"), storageLimitBytes()) }.build()
}

@RunWith(RobolectricTestRunner::class)
@Config(application = StorageTestApplication::class)
class StorageIntegrationTest {
    @Test
    fun fullCleanupPreservesPreferencesAndLimitAcrossRepositoryRecreation() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dispatchers = mockk<DispatchersProvider>()
        every { dispatchers.io } returns Dispatchers.Unconfined
        val updater = AppUpdateRepository(app, mockk(), mockk(), dispatchers)
        fun repository() = StorageRepository(app, updater, dispatchers)
        val prefs = app.getSharedPreferences("account", Context.MODE_PRIVATE)
        val fields = listOf("login", "channels", "commands", "highlights", "theme")
        fields.forEach { prefs.edit().putString(it, "preserved").commit() }
        val storage = repository()
        storage.setLimit(500)
        storage.setAutoClean(false)
        val images = checkNotNull(app.imageLoader.diskCache)
        val entry = checkNotNull(images.openEditor("badge"))
        entry.data.toFile().writeText("data")
        entry.commit()
        app.cacheDir.resolve("updates/update.apk").apply { parentFile.mkdirs(); writeText("data") }
        app.filesDir.resolve("emote_cache/global.json").apply { parentFile.mkdirs(); writeText("data") }
        assertEquals(12L, storage.usage().total)
        assertTrue(storage.clear(Category.All))
        val restored = repository()
        val usage = restored.usage()
        assertEquals(0L, usage.total)
        assertEquals(500, usage.limit)
        assertEquals(500 * MIB, app.storageLimitBytes())
        assertEquals(500 * MIB, usage.activeLimit)
        assertFalse(usage.autoClean)
        fields.forEach { assertEquals("preserved", prefs.getString(it, null)) }
        restored.setLimit(0)
        restored.setAutoClean(true)
        assertTrue(restored.usage().autoClean)
        assertEquals(restored.usage().automaticLimit, images.maxSize)
    }
}
