package dev.bunleng.tidyfilecleaner.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

const val TRASH_DAYS = 30
private const val DAY_MS = 24L * 60 * 60 * 1000

data class TrashEntry(
    val id: String,
    val name: String,
    val originalPath: String,
    val sizeBytes: Long,
    val kind: FileKind,
    val trashedAt: Long,
) {
    fun daysLeft(now: Long): Int = (TRASH_DAYS - (now - trashedAt) / DAY_MS).toInt().coerceIn(0, TRASH_DAYS)
    val folder: String get() = File(originalPath).parentFile?.name.orEmpty()
}

data class TrashOutcome(
    val movedPaths: Set<String>,
    val failed: Int,
    val restoredPaths: List<String> = emptyList(),
    val movedBytes: Long = 0,
)

/**
 * Trash lives in an app-private folder on the same volume, so moving a file is a rename (instant,
 * and no extra space is used). Space is only freed when files are deleted from here.
 * An index file keeps each file's original location so it can be restored.
 */
class TrashStore(private val dir: File) {
    private val index = File(dir, "index.json")

    @Synchronized
    fun entries(): List<TrashEntry> {
        if (!index.exists()) return emptyList()
        return try {
            val arr = JSONArray(index.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                TrashEntry(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    originalPath = o.getString("originalPath"),
                    sizeBytes = o.getLong("size"),
                    kind = FileKind.valueOf(o.getString("kind")),
                    trashedAt = o.getLong("trashedAt"),
                )
            }.filter { File(dir, it.id).exists() }
        } catch (e: Exception) {
            // Unreadable index: keep a copy so a later save can't silently erase what it still describes.
            runCatching { index.copyTo(File(dir, "index.json.corrupt"), overwrite = true) }
            emptyList()
        }
    }

    private fun save(list: List<TrashEntry>) {
        dir.mkdirs()
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("originalPath", it.originalPath)
                .put("size", it.sizeBytes).put("kind", it.kind.name).put("trashedAt", it.trashedAt))
        }
        val tmp = File(dir, "index.json.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(index)) { index.delete(); tmp.renameTo(index) }
    }

    @Synchronized
    fun trash(items: List<FileItem>, now: Long = System.currentTimeMillis()): TrashOutcome {
        dir.mkdirs()
        val current = entries().toMutableList()
        val moved = mutableSetOf<String>()
        var failed = 0
        var bytes = 0L
        for (item in items) {
            val src = File(item.path)
            val id = UUID.randomUUID().toString()
            // Folders move whole, so measure them before they go.
            val size = if (src.isDirectory) sizeOf(src) else item.sizeBytes
            // Changed since the scan (edited, replaced): the user reviewed a different file, so leave it alone.
            if (src.isFile && src.length() != item.sizeBytes) { failed++; continue }
            if ((src.isFile || src.isDirectory) && moveFile(src, File(dir, id))) {
                current += TrashEntry(id, item.name, item.path, size, item.kind, now)
                moved += item.path
                bytes += size
                // Save as we go so a crash can't leave moved files that the index doesn't know about.
                if (moved.size % 25 == 0) save(current)
            } else failed++
        }
        save(current)
        return TrashOutcome(moved, failed, movedBytes = bytes)
    }

    @Synchronized
    fun restore(ids: Set<String>): TrashOutcome {
        val current = entries().toMutableList()
        val restored = mutableListOf<String>()
        var failed = 0
        for (entry in current.filter { it.id in ids }) {
            val target = freeTarget(File(entry.originalPath))
            target.parentFile?.mkdirs()
            if ((File(dir, entry.id).let { it.isFile || it.isDirectory }) && moveFile(File(dir, entry.id), target)) {
                current.remove(entry)
                restored += target.path
            } else failed++
        }
        save(current)
        return TrashOutcome(emptySet(), failed, restored)
    }

    /** Permanently deletes [ids] (or everything when null). Returns how many files were deleted. */
    @Synchronized
    fun delete(ids: Set<String>? = null): Int {
        val current = entries().toMutableList()
        var deleted = 0
        for (entry in current.filter { ids == null || it.id in ids }) {
            val f = File(dir, entry.id)
            if (!f.exists() || f.deleteRecursively()) { current.remove(entry); deleted++ }
        }
        save(current)
        return deleted
    }

    @Synchronized
    fun purgeExpired(now: Long = System.currentTimeMillis()): Int =
        delete(entries().filter { it.daysLeft(now) <= 0 }.map { it.id }.toSet())

    private fun freeTarget(original: File): File {
        if (!original.exists()) return original
        val base = original.nameWithoutExtension
        val ext = original.extension.let { if (it.isEmpty()) "" else ".$it" }
        var n = 1
        while (true) {
            val candidate = File(original.parentFile, "$base (restored${if (n > 1) " $n" else ""})$ext")
            if (!candidate.exists()) return candidate
            n++
        }
    }

    private fun sizeOf(f: File): Long = if (f.isFile) f.length() else f.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** Rename when possible, otherwise copy then delete, and only delete the source after the copy checks out. */
    private fun moveFile(src: File, dst: File): Boolean {
        if (src.renameTo(dst)) return true
        // Copy fallback needs room for a second copy; don't start one that could fill the disk.
        val needed = if (src.isDirectory) sizeOf(src) else src.length()
        val room = (dst.parentFile ?: dst).usableSpace
        if (room < needed + 50L * 1024 * 1024) return false
        return try {
            if (src.isDirectory) {
                src.copyRecursively(dst, overwrite = false)
                if (sizeOf(dst) == sizeOf(src)) { src.deleteRecursively(); true } else { dst.deleteRecursively(); false }
            } else {
                src.copyTo(dst, overwrite = false)
                if (dst.length() == src.length()) src.delete().also { if (!it) dst.delete() } else { dst.delete(); false }
            }
        } catch (e: Exception) {
            dst.deleteRecursively()
            false
        }
    }
}
