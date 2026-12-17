package dev.bunleng.tidyfilecleaner.data

import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Environment
import android.os.SystemClock
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

private const val MIN_DUPLICATE_BYTES = 1024L
private const val MIN_SIMILAR_BYTES = 20L * 1024
private const val SIMILAR_DISTANCE = 5

internal val imageExt = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp")
internal val videoExt = setOf("mp4", "mkv", "mov", "3gp", "webm", "avi", "m4v")
private val installerExt = setOf("apk", "xapk", "apks", "apkm")
private val junkExt = setOf("tmp", "temp", "log", "bak", "old", "crdownload", "part", "cache")

private class Found(val file: File, val size: Long, val modified: Long)

/**
 * Walks shared storage once, then hashes same-size files (exact duplicates) and compares tiny image
 * fingerprints (similar photos). Runs on a background dispatcher and stops promptly when cancelled.
 */
class Scanner(
    private val root: File,
    private val skip: List<File>,
    private val largeBytes: Long,
    private val oldDownloadMs: Long,
    private val similarPhotoLimit: Int,
) {

    suspend fun scan(onProgress: (ScanProgress) -> Unit): ScanResult = withContext(Dispatchers.IO) {
        val usedBytes = Storage.info().usedBytes.coerceAtLeast(1)
        val doneTypes = mutableSetOf<CategoryType>()
        val counts = mutableMapOf<CategoryType, Int>()
        var lastReport = 0L
        val reportLock = Any()
        fun report(fraction: Float, stage: ScanStage, force: Boolean = false) = synchronized(reportLock) {
            val now = SystemClock.elapsedRealtime()
            if (force || now - lastReport > 150) {
                lastReport = now
                onProgress(ScanProgress(fraction.coerceIn(0f, 1f), stage, doneTypes.toSet(), counts.toMap()))
            }
        }

        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).path + "/"
        val oldCutoff = System.currentTimeMillis() - oldDownloadMs
        val bySize = HashMap<Long, MutableList<Found>>()
        val large = mutableListOf<FileItem>()
        val screenshots = mutableListOf<FileItem>()
        val oldDownloads = mutableListOf<FileItem>()
        val junk = mutableListOf<FileItem>()
        val installers = mutableListOf<FileItem>()
        val emptyFolders = mutableListOf<FileItem>()
        val images = mutableListOf<Found>()
        var imageBytes = 0L
        var videoBytes = 0L
        var otherBytes = 0L
        var visited = 0L

        // 1. Walk every folder once.
        root.walkTopDown().onEnter { dir -> dir == root || shouldEnter(dir) }.forEach { f ->
            ensureActive()
            // Empty folders, except the top-level ones (Download, DCIM, ...) that the system expects to exist.
            if (f.isDirectory) {
                if (f.parentFile != root && f != root && f.list()?.isEmpty() == true) {
                    val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(f.lastModified()))
                    emptyFolders += FileItem(f.path, f.name, "${f.parentFile?.name.orEmpty()} · $date", 0L, FileKind.Folder)
                    counts[CategoryType.EmptyFolders] = emptyFolders.size
                }
                return@forEach
            }
            if (!f.isFile) return@forEach
            val size = f.length()
            val modified = f.lastModified()
            val ext = f.extension.lowercase()
            val isImage = ext in imageExt
            visited += size
            when {
                isImage -> imageBytes += size
                ext in videoExt -> videoBytes += size
                else -> otherBytes += size
            }
            val found = Found(f, size, modified)
            val isScreenshot = isImage && f.parentFile?.name?.contains("screenshot", ignoreCase = true) == true
            if (size == 0L || ext in junkExt) junk += item(found)
            if (ext in installerExt) installers += item(found)
            if (size >= largeBytes) large += item(found)
            if (isScreenshot) screenshots += item(found)
            if (f.path.startsWith(downloads) && modified < oldCutoff) oldDownloads += item(found)
            if (isImage && !isScreenshot && size >= MIN_SIMILAR_BYTES) images += found
            if (size >= MIN_DUPLICATE_BYTES) bySize.getOrPut(size) { mutableListOf() }.add(found)
            counts[CategoryType.LargeFiles] = large.size
            counts[CategoryType.Screenshots] = screenshots.size
            counts[CategoryType.OldDownloads] = oldDownloads.size
            counts[CategoryType.JunkFiles] = junk.size
            counts[CategoryType.Installers] = installers.size
            report(WALK_END * (visited.toFloat() / usedBytes).coerceAtMost(0.98f), ScanStage.Finding)
        }
        doneTypes += listOf(CategoryType.LargeFiles, CategoryType.Screenshots, CategoryType.OldDownloads, CategoryType.JunkFiles, CategoryType.Installers, CategoryType.EmptyFolders)
        report(WALK_END, ScanStage.Comparing, force = true)

        // 2. Exact duplicates: same size, then same first 64 KB, then same SHA-256.
        val candidates = bySize.values.filter { it.size >= 2 }
        val candidateBytes = candidates.sumOf { it.first().size * it.size }.coerceAtLeast(1)
        var hashed = 0L
        val duplicateGroups = mutableListOf<ReviewGroup>()
        for (sameSize in candidates) {
            ensureActive()
            val byPartial = sameSize.groupBy { partialKey(it.file) }
            for ((partial, group) in byPartial) {
                if (partial == null || group.size < 2) { hashed += group.sumOf { it.size }; continue }
                val byHash = HashMap<String, MutableList<Found>>()
                for (c in group) {
                    val h = fullHash(c.file) { ensureActive(); report(WALK_END + (HASH_END - WALK_END) * (hashed / candidateBytes.toFloat()).coerceAtMost(1f), ScanStage.Comparing) }
                    hashed += c.size
                    if (h != null) byHash.getOrPut(h) { mutableListOf() }.add(c)
                }
                byHash.forEach { (hash, same) ->
                    if (same.size >= 2) {
                        // Keep the oldest copy (usually the original), tie-break on the shortest path.
                        val ordered = same.sortedWith(compareBy({ it.modified }, { it.file.path.length }))
                        duplicateGroups += ReviewGroup(hash, ordered.map { item(it) }, hasKeeper = true)
                    }
                }
            }
            counts[CategoryType.Duplicates] = duplicateGroups.sumOf { it.files.size - 1 }
            report(WALK_END + (HASH_END - WALK_END) * (hashed / candidateBytes.toFloat()).coerceAtMost(1f), ScanStage.Comparing)
        }
        doneTypes += CategoryType.Duplicates
        report(HASH_END, ScanStage.Photos, force = true)

        // 3. Similar photos: 64-bit difference hash of each picture, grouped by small distance.
        val exactCopies = duplicateGroups.flatMap { g -> g.files.drop(1).map { it.path } }.toSet()
        val photos = images.filter { it.file.path !in exactCopies }.sortedByDescending { it.modified }.take(similarPhotoLimit)
        val hashes = LongArray(photos.size)
        val valid = BooleanArray(photos.size)
        val hashedCount = AtomicInteger()
        coroutineScope {
            // Decoding pictures is the slow part, so spread it over a few workers.
            (0 until PHOTO_WORKERS).map { worker ->
                async {
                    for (i in photos.indices step PHOTO_WORKERS) {
                        val index = i + worker
                        if (index >= photos.size) break
                        ensureActive()
                        dHash(photos[index].file.path)?.let { if (it != 0L) { hashes[index] = it; valid[index] = true } }
                        val n = hashedCount.incrementAndGet()
                        if (n % 8 == 0) report(HASH_END + (1f - HASH_END) * 0.9f * (n / photos.size.coerceAtLeast(1).toFloat()), ScanStage.Photos)
                    }
                }
            }.awaitAll()
        }
        val parent = IntArray(photos.size) { it }
        fun find(x: Int): Int { var r = x; while (parent[r] != r) { parent[r] = parent[parent[r]]; r = parent[r] }; return r }
        for (i in photos.indices) {
            if (!valid[i]) continue
            if (i % 64 == 0) ensureActive()
            for (j in i + 1 until photos.size) {
                if (valid[j] && java.lang.Long.bitCount(hashes[i] xor hashes[j]) <= SIMILAR_DISTANCE) parent[find(j)] = find(i)
            }
        }
        val similarGroups = photos.indices.filter { valid[it] }.groupBy { find(it) }.values
            .filter { it.size >= 2 }
            .mapIndexed { n, idxs ->
                // Keep the biggest file (usually the best quality).
                val ordered = idxs.map { photos[it] }.sortedWith(compareByDescending<Found> { it.size }.thenByDescending { it.modified })
                ReviewGroup("similar-$n", ordered.map { item(it) }, hasKeeper = true)
            }
        counts[CategoryType.SimilarPhotos] = similarGroups.sumOf { it.files.size - 1 }
        doneTypes += CategoryType.SimilarPhotos
        report(1f, ScanStage.Done, force = true)

        fun flat(type: CategoryType, files: List<FileItem>) =
            if (files.isEmpty()) emptyList() else listOf(ReviewGroup(type.name, files.sortedByDescending { it.sizeBytes }, hasKeeper = false))

        ScanResult(
            groups = mapOf(
                CategoryType.Duplicates to duplicateGroups.sortedByDescending { g -> g.removable.sumOf { it.sizeBytes } },
                CategoryType.SimilarPhotos to similarGroups.sortedByDescending { g -> g.removable.sumOf { it.sizeBytes } },
                CategoryType.LargeFiles to flat(CategoryType.LargeFiles, large),
                CategoryType.Screenshots to flat(CategoryType.Screenshots, screenshots),
                CategoryType.OldDownloads to flat(CategoryType.OldDownloads, oldDownloads),
                CategoryType.JunkFiles to flat(CategoryType.JunkFiles, junk),
                CategoryType.Installers to flat(CategoryType.Installers, installers),
                CategoryType.EmptyFolders to flat(CategoryType.EmptyFolders, emptyFolders),
            ),
            imageBytes = imageBytes,
            videoBytes = videoBytes,
            otherBytes = otherBytes,
        )
    }

    private fun shouldEnter(dir: File): Boolean {
        val name = dir.name
        if (name.startsWith(".")) return false
        if (dir.parentFile == root && name == "Android") return false
        if (skip.any { dir == it }) return false
        // Skip symlinks so a folder loop can never trap the walk.
        return dir.canonicalFile == dir.absoluteFile
    }

    private fun item(f: Found): FileItem {
        val ext = f.file.extension.lowercase()
        val kind = when {
            ext in imageExt -> FileKind.Photo
            ext in videoExt -> FileKind.Video
            else -> FileKind.Document
        }
        val folder = f.file.parentFile?.name.orEmpty()
        val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(f.modified))
        return FileItem(f.file.path, f.file.name, "$folder · $date · ${formatBytes(f.size)}", f.size, kind)
    }

    private fun partialKey(file: File): String? = try {
        FileInputStream(file).use { input ->
            val buf = ByteArray(64 * 1024)
            val n = input.read(buf)
            MessageDigest.getInstance("SHA-256").apply { if (n > 0) update(buf, 0, n) }.digest().toHex()
        }
    } catch (e: Exception) { null }

    private fun fullHash(file: File, tick: () -> Unit): String? = try {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(256 * 1024)
            var n: Int
            while (input.read(buf).also { n = it } > 0) {
                digest.update(buf, 0, n)
                tick()
            }
        }
        digest.digest().toHex()
    } catch (e: Exception) { null }

    private fun dHash(path: String): Long? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null else {
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 64 && bounds.outHeight / (sample * 2) >= 64) sample *= 2
            val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            if (bmp == null) null else {
                // Average the picture into a 9x8 grid of brightness values (box filter, no aliasing).
                val w = bmp.width
                val h = bmp.height
                val pixels = IntArray(w * h)
                bmp.getPixels(pixels, 0, w, 0, 0, w, h)
                bmp.recycle()
                val grid = IntArray(9 * 8)
                for (gy in 0 until 8) for (gx in 0 until 9) {
                    val x0 = gx * w / 9
                    val x1 = ((gx + 1) * w / 9).coerceAtLeast(x0 + 1)
                    val y0 = gy * h / 8
                    val y1 = ((gy + 1) * h / 8).coerceAtLeast(y0 + 1)
                    var sum = 0L
                    for (y in y0 until y1) for (x in x0 until x1) sum += luma(pixels[y * w + x])
                    grid[gy * 9 + gx] = (sum / ((x1 - x0) * (y1 - y0))).toInt()
                }
                var hash = 0L
                var bit = 0
                for (y in 0 until 8) for (x in 0 until 8) {
                    if (grid[y * 9 + x] > grid[y * 9 + x + 1]) hash = hash or (1L shl bit)
                    bit++
                }
                hash
            }
        }
    } catch (e: Exception) { null }

    private fun luma(c: Int) = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

    private companion object {
        const val WALK_END = 0.35f
        const val HASH_END = 0.8f
        const val PHOTO_WORKERS = 4
    }
}

/** Photo, video or (anything else) document, from the file extension. */
fun kindOf(name: String): FileKind {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        ext in imageExt -> FileKind.Photo
        ext in videoExt -> FileKind.Video
        else -> FileKind.Document
    }
}
