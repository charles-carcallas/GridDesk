package io.github.artcraftandroid.gridcraft

import io.github.artcraftandroid.gridcraft.engine.FolderEntry
import io.github.artcraftandroid.gridcraft.engine.PinnedFolder
import io.github.artcraftandroid.gridcraft.engine.PinnedFolders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedFoldersTest {
    @Test
    fun pinDeduplicatesAndMovesFolderToFront() {
        val initial = listOf(
            PinnedFolder("content://tree/a", "School", "This device", 10L),
            PinnedFolder("content://tree/b", "Reports", "This device", 20L),
        )
        val updated = PinnedFolders.applyPin(initial, PinnedFolder("content://tree/b", "Reports", "This device", 30L))
        assertEquals(2, updated.size)
        assertEquals("content://tree/b", updated[0].treeUri)
        assertEquals(30L, updated[0].added)
    }

    @Test
    fun unpinRemovesOnlyMatchingFolder() {
        val initial = listOf(
            PinnedFolder("content://tree/a", "School", "This device", 10L),
            PinnedFolder("content://tree/b", "Reports", "This device", 20L),
        )
        val updated = PinnedFolders.applyUnpin(initial, "content://tree/a")
        assertEquals(listOf("content://tree/b"), updated.map { it.treeUri })
    }

    @Test
    fun onlySpreadsheetFilesAreListed() {
        for (ext in listOf("xlsx", "XLS", "ods", "CsV", "tsv")) {
            assertTrue(PinnedFolders.isSupportedDocument("Book.$ext", null))
        }
        for (name in listOf("", ".hidden.xlsx", "~$" + "Book.xlsx", "readme.txt", "book.xlsm", "book.xlsx.bak")) {
            assertFalse(PinnedFolders.isSupportedDocument(name, "application/vnd.ms-excel"))
        }
    }

    @Test
    fun providerMayOmitTheExtension() {
        assertTrue(PinnedFolders.isSupportedDocument("Sales", "text/csv"))
        assertTrue(PinnedFolders.isSupportedDocument("Data", "text/tab-separated-values"))
        assertFalse(PinnedFolders.isSupportedDocument("Image", "image/png"))
        assertFalse(PinnedFolders.isSupportedDocument("Unknown", null))
    }

    @Test
    fun pinLimitEvictsOldestAndKeepsDistinctTreesWithSameName() {
        val folders = (1..13).map { PinnedFolder("tree/$it", "Reports", "Local", it.toLong()) }
        val pinned = folders.fold(emptyList<PinnedFolder>()) { list, folder -> PinnedFolders.applyPin(list, folder) }
        assertEquals(folders.reversed().take(12), pinned)
    }

    @Test
    fun sortEntriesPlacesSubfoldersAlphaFirstThenNewestDocs() {
        val entries = listOf(
            FolderEntry("1", "u1", "OldReport.xlsx", false, 100L, 1024L),
            FolderEntry("2", "u2", "Zebra", true, 50L, 0L),
            FolderEntry("3", "u3", "NewBudget.ods", false, 500L, 2048L),
            FolderEntry("4", "u4", "Assignments", true, 10L, 0L),
        )
        val sorted = PinnedFolders.sortEntries(entries)
        assertEquals(listOf("Assignments", "Zebra", "NewBudget.ods", "OldReport.xlsx"), sorted.map { it.name })
    }
}
