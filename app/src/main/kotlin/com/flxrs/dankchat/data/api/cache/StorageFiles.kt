package com.flxrs.dankchat.data.api.cache

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import kotlin.time.Duration.Companion.days

internal const val EMOTE_DIRECTORY = "emote_cache"
internal const val UPDATE_DIRECTORY = "updates"
internal const val UPDATE_APK = "update.apk"

internal class StorageFiles(private val directory: File, private val accepts: (String) -> Boolean) {
    private fun files(): List<File> {
        if (!directory.exists()) return emptyList()
        check(!Files.isSymbolicLink(directory.toPath()))
        val entries = directory.listFiles() ?: throw IOException("Cannot list cache directory")
        return entries.filter { accepts(it.name) && Files.isRegularFile(it.toPath(), LinkOption.NOFOLLOW_LINKS) }
    }

    fun size() = files().sumOf { it.length() }

    // Leave recent temporary writes alone. They become eligible if a download or process was interrupted.
    fun clear(olderThan: Long = Long.MAX_VALUE) {
        var failed = false
        for (file in files()) {
            val modified = file.lastModified()
            if (modified >= olderThan) continue
            if (file.name.endsWith(".tmp") && modified > System.currentTimeMillis() - 1.days.inWholeMilliseconds) continue
            if (!file.delete() && file.exists()) failed = true
        }
        if (failed) throw IOException("Could not remove some cache entries")
    }

    companion object {
        fun emotes(filesDir: File) = StorageFiles(File(filesDir, EMOTE_DIRECTORY)) { it.endsWith(".json") || it.endsWith(".tmp") }
        fun updates(cacheDir: File) = StorageFiles(File(cacheDir, UPDATE_DIRECTORY)) { it == UPDATE_APK || it == "$UPDATE_APK.part" }
    }
}
