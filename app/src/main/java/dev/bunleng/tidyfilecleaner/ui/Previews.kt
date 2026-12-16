package dev.bunleng.tidyfilecleaner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.bunleng.tidyfilecleaner.data.AppSettings
import dev.bunleng.tidyfilecleaner.data.BrowserEntry
import dev.bunleng.tidyfilecleaner.data.BrowserState
import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.FileItem
import dev.bunleng.tidyfilecleaner.data.FileKind
import dev.bunleng.tidyfilecleaner.data.ReviewGroup
import dev.bunleng.tidyfilecleaner.data.ScanProgress
import dev.bunleng.tidyfilecleaner.data.StorageInfo
import dev.bunleng.tidyfilecleaner.data.TrashEntry
import dev.bunleng.tidyfilecleaner.ui.screens.AccessScreen
import dev.bunleng.tidyfilecleaner.ui.screens.CategorySummary
import dev.bunleng.tidyfilecleaner.ui.screens.DoneScreen
import dev.bunleng.tidyfilecleaner.ui.screens.FilesScreen
import dev.bunleng.tidyfilecleaner.ui.screens.HomeScreen
import dev.bunleng.tidyfilecleaner.ui.screens.SettingsScreen
import dev.bunleng.tidyfilecleaner.ui.screens.ReviewScreen
import dev.bunleng.tidyfilecleaner.ui.screens.ScanningScreen
import dev.bunleng.tidyfilecleaner.ui.screens.StorageBreakdown
import dev.bunleng.tidyfilecleaner.ui.screens.TrashScreen
import dev.bunleng.tidyfilecleaner.ui.theme.TidyFileCleanerTheme

// Preview the same screen at the sizes the layouts are designed for.
@Preview(name = "Small 320x568", widthDp = 320, heightDp = 568)
@Preview(name = "Phone 390x844", widthDp = 390, heightDp = 844)
@Preview(name = "Landscape 844x390", widthDp = 844, heightDp = 390)
@Preview(name = "Tablet 768x1024", widthDp = 768, heightDp = 1024)
@Preview(name = "Large font", widthDp = 360, heightDp = 740, fontScale = 1.6f)
annotation class SizePreviews

private val storage = StorageInfo(totalBytes = 128_000_000_000, usedBytes = 96_000_000_000)
private fun file(name: String, kind: FileKind = FileKind.Photo) = FileItem("/sdcard/$name", name, "Folder · Oct 4 · 2.4 MB", 2_400_000, kind)
private val groups = listOf(
    ReviewGroup("a", listOf(file("sunset.jpg"), file("sunset (1).jpg"), file("sunset_copy.jpg")), hasKeeper = true),
    ReviewGroup("b", listOf(file("Trip plan.pdf", FileKind.Document), file("Trip plan (2).pdf", FileKind.Document)), hasKeeper = true),
)

@SizePreviews @Composable private fun AccessPreview() = TidyFileCleanerTheme { AccessScreen({}, {}) }

@SizePreviews @Composable private fun ScanningPreview() = TidyFileCleanerTheme {
    ScanningScreen(ScanProgress(0.45f, dev.bunleng.tidyfilecleaner.data.ScanStage.Comparing, setOf(CategoryType.LargeFiles), mapOf(CategoryType.LargeFiles to 3)), {})
}

@SizePreviews @Composable private fun HomePreview() = TidyFileCleanerTheme {
    HomeScreen(
        categories = CategoryType.entries.map { CategorySummary(it, 12, "1.2 GB") },
        storage = storage,
        breakdown = StorageBreakdown(0.3f, 0.15f, 0.1f, 0.2f),
        freeable = "2.4 GB",
        onOpenCategory = {}, onScan = {}, onOpenTrash = {}, onSelectTab = {},
    )
}

@SizePreviews @Composable private fun ReviewPreview() = TidyFileCleanerTheme {
    ReviewScreen(CategoryType.Duplicates, groups, groups.flatMap { it.removable }.map { it.path }.toSet(), false, {}, {}, {}, {}, {})
}

@SizePreviews @Composable private fun DonePreview() = TidyFileCleanerTheme {
    DoneScreen(53_000_000, storage, 53_000_000, CategorySummary(CategoryType.SimilarPhotos, 86, "3.2 GB"), {}, {}, {})
}

@SizePreviews @Composable private fun TrashPreview() = TidyFileCleanerTheme {
    TrashScreen(
        items = listOf(TrashEntry("1", "sunset (1).jpg", "/sdcard/Download/sunset (1).jpg", 2_400_000, FileKind.Photo, System.currentTimeMillis())),
        now = System.currentTimeMillis(), onBack = {}, onRestore = {}, onRestoreAll = {}, onEmpty = {},
    )
}

@SizePreviews @Composable private fun FilesPreview() = TidyFileCleanerTheme {
    FilesScreen(
        state = BrowserState(
            path = "/sdcard/Download",
            entries = listOf(
                BrowserEntry("/sdcard/Download/Docs", "Docs", true, 0, 0, FileKind.Folder, 4),
                BrowserEntry("/sdcard/Download/report.pdf", "report.pdf", false, 2_000_000, 0, FileKind.Document, 0),
                BrowserEntry("/sdcard/Download/photo.jpg", "photo.jpg", false, 1_500_000, 0, FileKind.Photo, 0),
            ),
        ),
        rootPath = "/sdcard", busy = false,
        onOpenFolder = {}, onUp = {}, onToggle = {}, onSort = {}, onMoveToTrash = {}, onGrantAccess = {}, onSelectTab = {},
    )
}

@SizePreviews @Composable private fun SettingsPreview() = TidyFileCleanerTheme {
    SettingsScreen(AppSettings(), true, 3, 4_300_000, "1.0", {}, {}, {}, {})
}
