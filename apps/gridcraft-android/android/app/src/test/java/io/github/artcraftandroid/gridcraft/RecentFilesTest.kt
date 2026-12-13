package io.github.artcraftandroid.gridcraft

import io.github.artcraftandroid.gridcraft.engine.RecentFile
import io.github.artcraftandroid.gridcraft.engine.RecentFiles
import io.github.artcraftandroid.gridcraft.engine.WorkbookFiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentFilesTest {
    private val first = RecentFile("content://local/1", "Budget.xlsx", 10L, "Downloads", starred = true)
    private val second = RecentFile("content://local/2", "Budget.xlsx", 20L, "Reports")
    private val recent = listOf(second, first)

    @Test
    fun reopeningMovesToFrontAndPreservesStar() {
        val opened = first.copy(opened = 30L, starred = false, name = "Renamed.xlsx")
        assertEquals(listOf(opened.copy(starred = true), second), RecentFiles.applyTouch(recent, opened))
    }

    @Test
    fun starAndUnstarOnlyAffectMatchingUri() {
        val both = RecentFiles.applyStar(recent, second.uri, true)
        assertEquals(listOf(second.copy(starred = true), first), both)
        assertEquals(recent, RecentFiles.applyStar(both, second.uri, false))
        assertEquals(recent, RecentFiles.applyStar(recent, "missing", true))
    }

    @Test
    fun searchIntersectsFavoritesAndMatchesPlaceOrName() {
        assertEquals(listOf(first), RecentFiles.filtered(recent, true, " BUDGET "))
        assertEquals(listOf(second), RecentFiles.filtered(recent, false, "report"))
        assertTrue(RecentFiles.filtered(recent, true, "report").isEmpty())
        assertEquals(recent, RecentFiles.filtered(recent, false, ""))
    }

    @Test
    fun removingOneWorkbookKeepsOtherFileWithSameName() {
        val left = RecentFiles.applyRemove(recent, first.uri)
        assertEquals(listOf(second), left)
        assertTrue(RecentFiles.filtered(left, true, "").isEmpty())
    }

    @Test
    fun historyIsBoundedAndNewestFirst() {
        val all = (0..RecentFiles.MAX).map { second.copy(uri = "content://local/$it", opened = it.toLong()) }
        val history = all.fold(emptyList<RecentFile>(), RecentFiles::applyTouch)
        assertEquals(all.reversed().take(RecentFiles.MAX), history)
    }

    @Test
    fun onlyWritableXlsxFilesAllowInPlaceSaves() {
        assertTrue(WorkbookFiles.canSaveInPlace("Book.XLSX", true))
        assertFalse(WorkbookFiles.canSaveInPlace("Book.xlsx", false))
        for (ext in listOf("csv", "tsv", "xls", "ods")) {
            assertFalse(WorkbookFiles.canSaveInPlace("Book.$ext", true))
        }
    }
}
