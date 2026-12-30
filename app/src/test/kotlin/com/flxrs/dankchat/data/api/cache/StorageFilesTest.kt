package com.flxrs.dankchat.data.api.cache

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class StorageFilesTest {
    @TempDir lateinit var root: File
    private val files get() = root.resolve("files")
    private val cache get() = root.resolve("cache")

    private fun entry(path: String, ageDays: Int = 0) = root.resolve(path).apply {
        parentFile.mkdirs()
        writeText("data")
        setLastModified(System.currentTimeMillis() - ageDays.days.inWholeMilliseconds)
    }

    @Test
    fun selectiveAndFullCleanupOnlyRemoveKnownEntries() {
        val protected = listOf(
            "files/datastore/auth.json", "files/datastore/channels.json", "files/datastore/appearance.json",
            "files/datastore/commands.json", "files/datastore/highlights.json", "shared_prefs/account.xml",
            "databases/chat.db", "cache/unrelated.json", "cache/updates/other.apk",
            "cache/updates/other/update.apk", "files/emote_cache/subfolder/channel.json", "files/emote_cache/other.txt",
        ).map { entry(it) }
        val metadata = entry("files/emote_cache/twitch.json")
        val apk = entry("cache/updates/update.apk")
        val part = entry("cache/updates/update.apk.part")
        val emotes = StorageFiles.emotes(files)
        val updates = StorageFiles.updates(cache)
        assertEquals(4L, emotes.size())
        assertEquals(8L, updates.size())
        emotes.clear()
        assertFalse(metadata.exists())
        assertTrue(apk.exists() && part.exists())
        updates.clear()
        assertEquals(0L, updates.size() + emotes.size())
        assertTrue(protected.all { it.readText() == "data" })
    }

    @Test
    fun expiredFilesOnlyAndNoRecentWrites() {
        val old = entry("cache/updates/update.apk.part", 31)
        val fresh = entry("cache/updates/update.apk", 29)
        val interrupted = entry("files/emote_cache/global.tmp", 33)
        val pending = entry("files/emote_cache/channel.tmp")
        val cutoff = System.currentTimeMillis() - 30.days.inWholeMilliseconds
        StorageFiles.updates(cache).clear(cutoff)
        val emotes = StorageFiles.emotes(files)
        emotes.clear(cutoff)
        assertFalse(old.exists() || interrupted.exists())
        assertTrue(fresh.exists())
        emotes.clear()
        assertTrue(pending.exists())
    }

    @Test
    fun autoIsBoundedAndManualLimitIsIndependentOfDeviceSize() {
        assertEquals(64 * MIB, imageLimitBytes(0, 0))
        assertEquals(200 * MIB, imageLimitBytes(0, 10000 * MIB))
        assertEquals(250 * MIB, imageLimitBytes(-5, Long.MAX_VALUE))
        for (limit in listOf(100, 250, 500, 1024)) assertEquals(limit * MIB, imageLimitBytes(limit, 0))
    }

    @Test
    fun resizingWaitsForOutstandingReadersAndEditors() {
        val images = ImageCache(cache, 100 * MIB)
        try {
            val writer = checkNotNull(images.openEditor("emote"))
            writer.data.toFile().writeText("data")
            images.resize(250 * MIB)
            val snapshot = checkNotNull(writer.commitAndOpenSnapshot())
            assertEquals(100 * MIB, images.maxSize)
            assertEquals("data", snapshot.data.toFile().readText())
            val nextWriter = checkNotNull(snapshot.closeAndOpenEditor())
            images.resize(500 * MIB)
            nextWriter.abort()
            assertEquals(500 * MIB, images.maxSize)
            assertEquals(4L, images.size)
            images.clear()
            assertEquals(0L, images.size)
        } finally {
            images.shutdown()
        }
    }

    @Test
    fun smallerLimitTrimsExistingEntriesWithoutAnotherWrite() {
        val images = ImageCache(cache, MIB)
        try {
            val writer = checkNotNull(images.openEditor("badge"))
            writer.data.toFile().writeBytes(ByteArray(1024))
            writer.commit()
            images.resize(512)
            assertTrue(images.size <= 512L)
        } finally {
            images.shutdown()
        }
    }
}
