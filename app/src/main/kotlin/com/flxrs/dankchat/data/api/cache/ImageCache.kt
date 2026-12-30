package com.flxrs.dankchat.data.api.cache

import coil3.disk.DiskCache
import coil3.disk.directory as cacheDirectory
import okio.FileSystem
import okio.Path
import java.io.File

internal const val MIB = 1024L * 1024L
internal val cacheLimits = listOf(0, 100, 250, 500, 1024)

internal fun imageLimitBytes(choice: Int, totalSpace: Long): Long =
    if (choice in cacheLimits && choice > 0) choice * MIB
    else (totalSpace / 50).coerceIn(64 * MIB, 250 * MIB)

// Coil fixes maxSize at construction. Only reopen the journal after the final reader/writer has closed.
internal class ImageCache(private val folder: File, initialLimit: Long) : DiskCache {
    private var current: DiskCache = build(initialLimit)
    private var requested = initialLimit
    private var active = 0
    private var closed = false

    private fun build(limit: Long): DiskCache = DiskCache.Builder().cacheDirectory(folder).maxSizeBytes(limit).build()

    override val directory: Path get() = synchronized(this) { current.directory }
    override val fileSystem: FileSystem get() = synchronized(this) { current.fileSystem }
    override val size get() = synchronized(this) { current.size }
    override val maxSize get() = synchronized(this) { current.maxSize }

    @Synchronized
    fun resize(limit: Long) {
        require(limit > 0)
        requested = limit
        applyPending()
    }

    private fun applyPending() {
        if (closed || active != 0 || current.maxSize == requested) return
        current.shutdown()
        current = build(requested)
        // Coil trims on shutdown or after a write. Apply a smaller limit even when the chat is idle.
        if (current.size > requested) {
            current.shutdown()
            current = build(requested)
        }
    }

    @Synchronized
    override fun clear() = current.clear()

    @Synchronized
    override fun remove(key: String) = current.remove(key)

    @Synchronized
    override fun shutdown() {
        closed = true
        current.shutdown()
    }

    @Synchronized
    override fun openSnapshot(key: String) = track(current.openSnapshot(key))

    @Synchronized
    override fun openEditor(key: String) = track(current.openEditor(key))

    private fun track(snapshot: DiskCache.Snapshot?): DiskCache.Snapshot? {
        if (snapshot == null) return null
        active++
        return object : DiskCache.Snapshot by snapshot {
            private var finished = false
            override fun close() = synchronized(this@ImageCache) {
                if (!finished) {
                    finished = true
                    release { snapshot.close() }
                }
            }

            override fun closeAndOpenEditor() = synchronized(this@ImageCache) {
                check(!finished)
                finished = true
                release { track(snapshot.closeAndOpenEditor()) }
            }
        }
    }

    private fun track(editor: DiskCache.Editor?): DiskCache.Editor? {
        if (editor == null) return null
        active++
        return object : DiskCache.Editor by editor {
            private var finished = false
            private fun <T> finish(block: () -> T) = synchronized(this@ImageCache) {
                check(!finished)
                finished = true
                release(block)
            }

            override fun abort() = finish { editor.abort() }
            override fun commit() = finish { editor.commit() }
            override fun commitAndOpenSnapshot() = finish { track(editor.commitAndOpenSnapshot()) }
        }
    }

    private fun <T> release(block: () -> T): T = try {
        block()
    } finally {
        active--
        applyPending()
    }
}
