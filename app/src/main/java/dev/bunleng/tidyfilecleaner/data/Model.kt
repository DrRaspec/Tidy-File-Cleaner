package dev.bunleng.tidyfilecleaner.data

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import dev.bunleng.tidyfilecleaner.R
import java.util.Locale

enum class Screen { Access, Scanning, Home, Review, Done, Trash, Files, Settings }

enum class FileKind { Photo, Document, Video, Folder }

enum class Accent { Yellow, Blue, Coral, Lilac, Mint, Orange }

/** [path] is the unique id of a file. */
data class FileItem(
    val path: String,
    val name: String,
    val detail: String,
    val sizeBytes: Long,
    val kind: FileKind,
)

/**
 * A set of files shown together. With [hasKeeper] the first file is kept and only the rest can be
 * removed (duplicates, similar photos). Otherwise every file can be removed (large files, junk...).
 */
data class ReviewGroup(val id: String, val files: List<FileItem>, val hasKeeper: Boolean) {
    val removable: List<FileItem> get() = if (hasKeeper) files.drop(1) else files
}

/**
 * The selected files that are safe to remove. A group with a keeper is skipped when its kept file
 * is gone (deleted outside the app since the scan), because removing the rest would delete every copy.
 */
fun safeToRemove(groups: List<ReviewGroup>, selected: Set<String>, exists: (String) -> Boolean): List<FileItem> =
    groups.filter { !it.hasKeeper || exists(it.files.first().path) }
        .flatMap { it.removable }
        .filter { it.path in selected }

enum class CategoryType(
    @StringRes val titleRes: Int,
    val accent: Accent,
    val grouped: Boolean,
    @PluralsRes val unitRes: Int,
) {
    Duplicates(R.string.cat_duplicates, Accent.Yellow, true, R.plurals.unit_files),
    SimilarPhotos(R.string.cat_similar_photos, Accent.Blue, true, R.plurals.unit_photos),
    LargeFiles(R.string.cat_large_files, Accent.Coral, false, R.plurals.unit_files),
    Screenshots(R.string.cat_screenshots, Accent.Lilac, false, R.plurals.unit_files),
    OldDownloads(R.string.cat_old_downloads, Accent.Mint, false, R.plurals.unit_files),
    JunkFiles(R.string.cat_junk_files, Accent.Orange, false, R.plurals.unit_files),
    Installers(R.string.cat_installers, Accent.Blue, false, R.plurals.unit_files),
    EmptyFolders(R.string.cat_empty_folders, Accent.Lilac, false, R.plurals.unit_items),
}

data class ScanResult(
    val groups: Map<CategoryType, List<ReviewGroup>>,
    val imageBytes: Long,
    val videoBytes: Long,
    val otherBytes: Long,
) {
    fun groupsFor(type: CategoryType): List<ReviewGroup> = groups[type].orEmpty()
    fun removableCount(type: CategoryType): Int = groupsFor(type).sumOf { it.removable.size }
    fun removableBytes(type: CategoryType): Long = groupsFor(type).sumOf { g -> g.removable.sumOf { it.sizeBytes } }

    /** Bytes that are safe to remove without looking: extra exact copies and junk. */
    val safeBytes: Long get() = removableBytes(CategoryType.Duplicates) + removableBytes(CategoryType.JunkFiles)

    fun without(paths: Set<String>): ScanResult = copy(
        groups = groups.mapValues { (_, list) ->
            list.mapNotNull { g ->
                val left = g.files.filter { it.path !in paths }
                val keep = if (g.hasKeeper) left.size >= 2 else left.isNotEmpty()
                if (keep) g.copy(files = left) else null
            }
        },
    )
}

enum class ScanStage(@StringRes val labelRes: Int) {
    Starting(R.string.stage_starting),
    Finding(R.string.stage_finding),
    Comparing(R.string.stage_comparing),
    Photos(R.string.stage_photos),
    Done(R.string.stage_done),
}

data class ScanProgress(
    val fraction: Float = 0f,
    val stage: ScanStage = ScanStage.Starting,
    val done: Set<CategoryType> = emptySet(),
    val counts: Map<CategoryType, Int> = emptyMap(),
)

data class StorageInfo(val totalBytes: Long, val usedBytes: Long)

fun formatBytes(bytes: Long): String {
    val locale = Locale.getDefault()
    return when {
        bytes <= 0 -> "0 KB"
        bytes >= 1_000_000_000 -> String.format(locale, "%.1f GB", bytes / 1e9)
        bytes >= 10_000_000 -> String.format(locale, "%d MB", bytes / 1_000_000)
        bytes >= 1_000_000 -> String.format(locale, "%.1f MB", bytes / 1e6)
        else -> String.format(locale, "%d KB", (bytes / 1_000).coerceAtLeast(1))
    }
}

data class AppSettings(
    val largeFileMb: Int = 100,
    val oldDownloadDays: Int = 90,
    val scanOnLaunch: Boolean = true,
    /** How many of the newest photos are compared for "similar photos". */
    val similarPhotoLimit: Int = 1500,
)

enum class BrowserSort(@StringRes val labelRes: Int) {
    Name(R.string.sort_name),
    Size(R.string.sort_size),
    Newest(R.string.sort_newest),
}

data class BrowserEntry(
    val path: String,
    val name: String,
    val isDir: Boolean,
    val sizeBytes: Long,
    val modified: Long,
    val kind: FileKind,
    val itemCount: Int,
)

data class BrowserState(
    val path: String = "",
    val entries: List<BrowserEntry> = emptyList(),
    val selected: Set<String> = emptySet(),
    val sort: BrowserSort = BrowserSort.Name,
    val loading: Boolean = false,
    val denied: Boolean = false,
    /** The OS blocks apps from this folder, so an empty list would be misleading. */
    val restricted: Boolean = false,
)

/** Android 11+ hides /Android/data and /Android/obb from every app, even with All files access. */
fun isOsRestricted(path: String, root: String, sdk: Int): Boolean {
    if (sdk < 30 || !path.startsWith(root)) return false
    val rel = path.removePrefix(root).trim('/')
    return listOf("Android/data", "Android/obb").any { rel == it || rel.startsWith("$it/") }
}
