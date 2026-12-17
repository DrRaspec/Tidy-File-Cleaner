package dev.bunleng.tidyfilecleaner

import dev.bunleng.tidyfilecleaner.data.CategoryType
import dev.bunleng.tidyfilecleaner.data.FileItem
import dev.bunleng.tidyfilecleaner.data.FileKind
import dev.bunleng.tidyfilecleaner.data.ReviewGroup
import dev.bunleng.tidyfilecleaner.data.ScanResult
import dev.bunleng.tidyfilecleaner.data.formatBytes
import dev.bunleng.tidyfilecleaner.data.isOsRestricted
import dev.bunleng.tidyfilecleaner.data.safeToRemove
import dev.bunleng.tidyfilecleaner.data.kindOf
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelTest {
    private fun file(name: String, size: Long = 1_000_000) = FileItem("/s/$name", name, "", size, FileKind.Document)

    private val dup = ReviewGroup("d", listOf(file("a"), file("b"), file("c")), hasKeeper = true)
    private val junk = ReviewGroup("j", listOf(file("x.tmp", 500_000), file("y.log", 100_000)), hasKeeper = false)
    private val result = ScanResult(
        groups = mapOf(CategoryType.Duplicates to listOf(dup), CategoryType.JunkFiles to listOf(junk)),
        imageBytes = 0, videoBytes = 0, otherBytes = 0,
    )

    @Test fun keeperIsNeverRemovable() {
        assertEquals(listOf("b", "c"), dup.removable.map { it.name })
        assertEquals(2, result.removableCount(CategoryType.Duplicates))
    }

    @Test fun flatGroupsAreAllRemovable() {
        assertEquals(2, result.removableCount(CategoryType.JunkFiles))
        assertEquals(600_000L, result.removableBytes(CategoryType.JunkFiles))
    }

    @Test fun safeBytesAreExtraCopiesPlusJunk() {
        assertEquals(2_000_000L + 600_000L, result.safeBytes)
    }

    @Test fun removingCopiesDropsGroupsThatNoLongerHaveACopy() {
        val after = result.without(setOf("/s/b", "/s/c"))
        assertEquals(0, after.groupsFor(CategoryType.Duplicates).size)
        assertEquals(1, after.groupsFor(CategoryType.JunkFiles).size)
    }

    @Test fun removingOneCopyKeepsTheGroup() {
        val after = result.without(setOf("/s/b"))
        assertEquals(listOf("a", "c"), after.groupsFor(CategoryType.Duplicates).single().files.map { it.name })
    }

    @Test fun removingEveryFlatFileDropsTheGroup() {
        val after = result.without(setOf("/s/x.tmp", "/s/y.log"))
        assertEquals(0, after.groupsFor(CategoryType.JunkFiles).size)
    }

    @Test fun formatsSizes() {
        assertEquals("0 KB", formatBytes(0))
        assertEquals("180 KB", formatBytes(180_000))
        assertEquals("2.4 MB", formatBytes(2_400_000))
        assertEquals("48 MB", formatBytes(48_000_000))
        assertEquals("1.8 GB", formatBytes(1_800_000_000))
    }

    @Test fun detectsKindFromExtension() {
        assertEquals(FileKind.Photo, kindOf("IMG_1.JPG"))
        assertEquals(FileKind.Video, kindOf("clip.mp4"))
        assertEquals(FileKind.Document, kindOf("notes"))
    }

    @Test fun missingKeeperBlocksWholeGroup() {
        val all = dup.files.map { it.path }.toSet()
        val exists = { p: String -> p != "/s/a" }
        assertEquals(emptyList<String>(), safeToRemove(listOf(dup), all, exists).map { it.name })
    }

    @Test fun presentKeeperAllowsOnlySelectedCopies() {
        val out = safeToRemove(listOf(dup), setOf("/s/a", "/s/b"), { true })
        assertEquals(listOf("b"), out.map { it.name })
    }

    @Test fun groupsWithoutKeeperIgnoreExistenceOfFirstFile() {
        val out = safeToRemove(listOf(junk), setOf("/s/x.tmp", "/s/y.log"), { false })
        assertEquals(listOf("x.tmp", "y.log"), out.map { it.name })
    }

    @Test fun otherGroupsStillWorkWhenOneKeeperIsMissing() {
        val dup2 = ReviewGroup("d2", listOf(file("k"), file("m")), hasKeeper = true)
        val out = safeToRemove(listOf(dup, dup2), setOf("/s/b", "/s/m"), { it != "/s/a" })
        assertEquals(listOf("m"), out.map { it.name })
    }

    private val root = "/storage/emulated/0"

    @Test fun androidDataAndObbAreRestrictedFromAndroid11() {
        assertEquals(true, isOsRestricted("$root/Android/data", root, 30))
        assertEquals(true, isOsRestricted("$root/Android/data/com.app/files", root, 34))
        assertEquals(true, isOsRestricted("$root/Android/obb", root, 30))
    }

    @Test fun otherFoldersAreNotRestricted() {
        assertEquals(false, isOsRestricted("$root/Android", root, 34))
        assertEquals(false, isOsRestricted("$root/Android/media", root, 34))
        assertEquals(false, isOsRestricted("$root/Android/database", root, 34))
        assertEquals(false, isOsRestricted("$root/Download", root, 34))
    }

    @Test fun olderAndroidCanStillReadThem() {
        assertEquals(false, isOsRestricted("$root/Android/data", root, 29))
    }
}
