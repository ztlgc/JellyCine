package com.jellycine.app.ui.screens.dashboard.media

import com.jellycine.data.model.BaseItemDto
import com.jellycine.data.model.BulkDeletionResult
import com.jellycine.shared.playback.UserDataRefreshSignals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LibrarySelectionTest {
    @get:Rule val temporary = TemporaryFolder()

    private fun video(id: String, canDelete: Boolean? = true) =
        BaseItemDto(id = id, name = id, type = "Video", canDelete = canDelete)

    @Test fun longPressEntersSelectionAndSelectsOnlyThePressedItem() {
        val selection = LibrarySelection().enter(video("a"))
        assertTrue(selection.active)
        assertEquals(setOf("a"), selection.ids)
        assertEquals(1, selection.count)
    }

    @Test fun longPressOnAnUndeletableItemDoesNotEnterSelection() {
        val folder = BaseItemDto(id = "folder", type = "Folder", isFolder = true)
        val series = BaseItemDto(id = "series", type = "Series", canDelete = true)
        val forbidden = BaseItemDto(id = "no", type = "Video", canDelete = false)
        val audio = BaseItemDto(id = "audio", type = "Audio", canDelete = true)
        val movie = BaseItemDto(id = "movie", type = "Movie", canDelete = true)

        assertFalse(LibrarySelection().enter(folder).active)
        assertFalse(LibrarySelection().enter(series).active)
        assertFalse(LibrarySelection().enter(forbidden).active)
        assertFalse(LibrarySelection().enter(audio).active)
        // Movies share the detail page's rule: only standalone "Video" files are deletable.
        assertFalse(LibrarySelection().enter(movie).active)
        assertTrue(LibrarySelection().enter(video("v")).active)
    }

    @Test fun tapsToggleItemsOnlyWhileSelectionIsActive() {
        val idle = LibrarySelection()
        assertEquals(idle, idle.toggle(video("a")))

        val active = idle.enter(video("a"))
        val toggledOff = active.toggle(video("a"))
        assertTrue(toggledOff.active)
        assertTrue(toggledOff.ids.isEmpty())

        val toggledOn = toggledOff.toggle(video("b"))
        assertEquals(setOf("b"), toggledOn.ids)
    }

    @Test fun selectAllSkipsItemsThatCannotBeDeleted() {
        val items = listOf(
            video("a"), video("b"),
            BaseItemDto(id = "folder", type = "Folder", isFolder = true),
            BaseItemDto(id = "locked", type = "Video", canDelete = false),
            BaseItemDto(id = null, type = "Video", canDelete = true)
        )
        val selection = LibrarySelection(active = true).selectAll(items)
        assertEquals(setOf("a", "b"), selection.ids)
        assertEquals(2, selectableItems(items).size)
    }

    @Test fun clearAndExitKeepTheTwoStepBehaviourDistinct() {
        val selection = LibrarySelection(active = true, ids = setOf("a", "b"))
        val cleared = selection.clearItems()
        assertTrue(cleared.active)
        assertTrue(cleared.ids.isEmpty())

        val exited = cleared.exit()
        assertFalse(exited.active)
        assertTrue(exited.ids.isEmpty())
    }

    @Test fun deletingItemsNoLongerInTheListIsImpossibleBecauseSelectionOnlyHoldsDeletableIds() {
        // The screen passes display rows filtered by selection ids; ids of removed rows simply stop matching.
        val selection = LibrarySelection(active = true, ids = setOf("gone", "kept"))
        val remaining = listOf(video("kept"))
        assertEquals(listOf("kept"), remaining.filter { it.id in selection.ids }.map { it.id })
    }

    @Test fun summaryReportsDeletionsAndPartialFailures() {
        val allDeleted = summarizeDeletion(BulkDeletionResult(listOf("a", "b"), listOf("a", "b"), emptyList()))
        assertEquals(2, allDeleted.deleted)
        assertEquals(0, allDeleted.failed)
        assertFalse(allDeleted.partialFailure)
        assertFalse(allDeleted.completelyFailed)

        val partial = summarizeDeletion(BulkDeletionResult(listOf("a", "b", "c"), listOf("a"), listOf("b", "c")))
        assertEquals(1, partial.deleted)
        assertEquals(2, partial.failed)
        assertEquals(3, partial.requested)
        assertTrue(partial.partialFailure)

        val failed = summarizeDeletion(BulkDeletionResult(listOf("a"), emptyList(), listOf("a")))
        assertTrue(failed.completelyFailed)
        assertFalse(failed.partialFailure)
    }

    @Test fun selectionIdRequiresANonBlankId() {
        assertNull(BaseItemDto(id = "  ", type = "Video").selectionId())
        assertNull(BaseItemDto(id = "", type = "Video").selectionId())
        assertEquals("ok", video("ok").selectionId())
    }

    @Test fun bulkDeletionRemovesEveryDeletedIdFromTheCachedCatalogs() = runBlocking {
        val directory = temporary.newFolder()
        val cache = LibraryCatalogCache(directory)
        val a = libraryCatalogKey("batch-a", "url", "user", "library")
        val a2 = libraryCatalogKey("batch-a", "url", "user", "second-library")
        val b = libraryCatalogKey("batch-b", "url", "user", "library")
        cache.save(a, listOf(video("gone1"), video("gone2"), video("kept")))
        cache.save(a2, listOf(video("gone1"), video("kept")))
        cache.save(b, listOf(video("gone1")))

        cache.removeItems("batch-a", listOf("gone1", "gone2"))

        assertEquals(listOf("kept"), cache.peek(a)?.map { it.id })
        assertEquals(listOf("kept"), cache.peek(a2)?.map { it.id })
        assertEquals(listOf("gone1"), cache.peek(b)?.map { it.id })
        // The removal must be persisted, not just applied in memory.
        assertEquals(listOf("kept"), LibraryCatalogCache(directory).load(a)?.map { it.id })
        assertEquals(listOf("kept"), LibraryCatalogCache(directory).load(a2)?.map { it.id })
        assertEquals(listOf("gone1"), LibraryCatalogCache(directory).load(b)?.map { it.id })
    }

    @Test fun deletingOneBatchCannotResurrectItemsFromAnOlderInFlightRefresh() = runBlocking {
        val directory = temporary.newFolder()
        val key = libraryCatalogKey("batch-race", "url", "user", "library")
        val cache = LibraryCatalogCache(directory)
        cache.save(key, listOf(video("gone"), video("kept")))
        // A stale full scan that started before the deletion may still stream its pages back.
        UserDataRefreshSignals.notifyItemDeleted("batch-race", "gone")
        cache.save(key, listOf(video("gone"), video("kept")))
        assertEquals(listOf("kept"), cache.peek(key)?.map { it.id })
    }
}
