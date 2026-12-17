package dev.bunleng.tidyfilecleaner

import androidx.test.platform.app.InstrumentationRegistry
import dev.bunleng.tidyfilecleaner.data.FileItem
import dev.bunleng.tidyfilecleaner.data.FileKind
import dev.bunleng.tidyfilecleaner.data.TrashStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class TrashStoreTest {
    private lateinit var root: File
    private lateinit var store: TrashStore
    private val trashDir get() = File(root, "trash")

    @Before fun setUp() {
        root = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "trash-test-${System.nanoTime()}").also { it.mkdirs() }
        store = TrashStore(trashDir)
    }

    @After fun tearDown() { root.deleteRecursively() }

    private fun make(name: String, text: String = "hello"): File = File(root, "src/$name").apply { parentFile?.mkdirs(); writeText(text) }
    private fun item(f: File, size: Long = f.length()) = FileItem(f.path, f.name, "", size, FileKind.Document)

    @Test fun trashThenRestoreRoundTrip() {
        val f = make("a.txt")
        val out = store.trash(listOf(item(f)))
        assertEquals(setOf(f.path), out.movedPaths)
        assertFalse(f.exists())
        assertEquals(1, store.entries().size)

        store.restore(store.entries().map { it.id }.toSet())
        assertEquals("hello", f.readText())
        assertTrue(store.entries().isEmpty())
    }

    @Test fun restoreNeverOverwritesExistingFile() {
        val f = make("a.txt", "original")
        store.trash(listOf(item(f)))
        f.writeText("new file in same place")
        store.restore(store.entries().map { it.id }.toSet())
        assertEquals("new file in same place", f.readText())
        assertEquals("original", File(f.parentFile, "a (restored).txt").readText())
    }

    @Test fun fileChangedSinceScanIsSkipped() {
        val f = make("a.txt", "hello")
        val out = store.trash(listOf(item(f, size = 999)))
        assertEquals(1, out.failed)
        assertTrue(out.movedPaths.isEmpty())
        assertTrue(f.exists())
        assertTrue(store.entries().isEmpty())
    }

    @Test fun missingFileCountsAsFailed() {
        val f = make("a.txt")
        val it = item(f)
        f.delete()
        assertEquals(1, store.trash(listOf(it)).failed)
    }

    @Test fun corruptIndexIsBackedUpBeforeBeingOverwritten() {
        store.trash(listOf(item(make("a.txt"))))
        File(trashDir, "index.json").writeText("{ not json")
        store.trash(listOf(item(make("b.txt"))))
        assertEquals("{ not json", File(trashDir, "index.json.corrupt").readText())
    }

    @Test fun permanentDeleteRemovesNonEmptyFolders() {
        val dir = File(root, "src/folder").apply { mkdirs() }
        File(dir, "inner.txt").writeText("x")
        store.trash(listOf(FileItem(dir.path, "folder", "", 1, FileKind.Folder)))
        val id = store.entries().single().id
        assertTrue(File(trashDir, id).exists())

        assertEquals(1, store.delete())
        assertFalse(File(trashDir, id).exists())
        assertTrue(store.entries().isEmpty())
    }

    @Test fun purgeExpiredOnlyRemovesOldEntries() {
        val old = make("old.txt"); val fresh = make("fresh.txt")
        val day = 24L * 60 * 60 * 1000
        val now = System.currentTimeMillis()
        store.trash(listOf(item(old)), now = now - 31 * day)
        store.trash(listOf(item(fresh)), now = now)
        assertEquals(1, store.purgeExpired(now))
        assertEquals(listOf("fresh.txt"), store.entries().map { it.name })
    }
}
