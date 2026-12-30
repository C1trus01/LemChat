package com.flxrs.dankchat.preferences.storage

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import coil3.imageLoader
import com.flxrs.dankchat.data.api.cache.ImageCache
import com.flxrs.dankchat.data.api.cache.StorageFiles
import com.flxrs.dankchat.data.api.cache.cacheLimits
import com.flxrs.dankchat.data.api.cache.imageLimitBytes
import com.flxrs.dankchat.data.repo.update.AppUpdateRepository
import com.flxrs.dankchat.di.DispatchersProvider
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.days

private const val LIMIT = "imageLimitMiB"
private const val CLEAN = "cleanOldFiles"
private val Context.storagePrefs get() = getSharedPreferences("storage", Context.MODE_PRIVATE)
private val Context.choice get() = storagePrefs.getInt(LIMIT, 0).takeIf { it in cacheLimits } ?: 0
internal fun Context.storageLimitBytes() = imageLimitBytes(choice, cacheDir.totalSpace)

internal enum class Category { Images, Metadata, Updates, All }

internal data class Usage(
    val images: Long,
    val metadata: Long,
    val updates: Long,
    val limit: Int,
    val activeLimit: Long,
    val automaticLimit: Long,
    val autoClean: Boolean,
) {
    val total get() = images + metadata + updates
    fun bytes(category: Category) = when (category) {
        Category.Images -> images
        Category.Metadata -> metadata
        Category.Updates -> updates
        Category.All -> total
    }
}

@Single
class StorageRepository(
    private val app: Application,
    private val updates: AppUpdateRepository,
    private val dispatchers: DispatchersProvider,
) {
    private val mutex = Mutex()
    private val images get() = app.imageLoader.diskCache as ImageCache
    private val metadata get() = StorageFiles.emotes(app.filesDir)
    private val autoEnabled get() = app.storagePrefs.getBoolean(CLEAN, true)

    private suspend fun <T> io(action: () -> T) = withContext(dispatchers.io) { mutex.withLock { action() } }

    internal suspend fun usage() = io {
        Usage(
            images.size, metadata.size(), StorageFiles.updates(app.cacheDir).size(), app.choice,
            images.maxSize, imageLimitBytes(0, app.cacheDir.totalSpace), autoEnabled,
        )
    }

    internal suspend fun setLimit(choice: Int) = io {
        require(choice in cacheLimits)
        images.resize(imageLimitBytes(choice, app.cacheDir.totalSpace))
        app.storagePrefs.edit { putInt(LIMIT, choice) }
    }

    internal suspend fun setAutoClean(enabled: Boolean) = io {
        app.storagePrefs.edit { putBoolean(CLEAN, enabled) }
    }

    internal suspend fun autoClean() = io {
        if (autoEnabled) {
            val cutoff = System.currentTimeMillis() - 30.days.inWholeMilliseconds
            runCatching { clean(Category.All, cutoff) }
                .onFailure { KotlinLogging.logger("Storage").warn(it) { "Cache maintenance failed" } }
        }
    }

    internal suspend fun clear(category: Category) = io { clean(category, Long.MAX_VALUE) }

    // Coil manages its own eviction by recency. Never unlink its files behind its journal.
    private fun clean(category: Category, cutoff: Long): Boolean {
        if (cutoff == Long.MAX_VALUE && (category == Category.Images || category == Category.All)) images.clear()
        if (category == Category.Metadata || category == Category.All) metadata.clear(cutoff)
        return category != Category.All && category != Category.Updates || updates.clearCachedUpdates(cutoff)
    }
}
