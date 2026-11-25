package com.jellycine.app.ui.screens.dashboard.media

import com.jellycine.data.model.BaseItemDto
import com.jellycine.data.model.BulkDeletionResult
import com.jellycine.data.model.isDeletableMedia

/**
 * Long-press multi-selection shared by the library browser and view-all lists.
 *
 * Only items the server reports as deletable can ever be selected, so a selection
 * can never contain a folder, series or collection item.
 */
data class LibrarySelection(
    val active: Boolean = false,
    val ids: Set<String> = emptySet()
) {
    val count: Int get() = ids.size
    val isEmpty: Boolean get() = ids.isEmpty()

    /** Long-press entry: implicitly selects the pressed item when it is deletable. */
    fun enter(item: BaseItemDto): LibrarySelection {
        if (active) return toggle(item)
        val id = item.selectionId() ?: return this
        return copy(active = true, ids = setOf(id))
    }

    fun toggle(item: BaseItemDto): LibrarySelection {
        if (!active) return this
        val id = item.selectionId() ?: return this
        return copy(ids = if (id in ids) ids - id else ids + id)
    }

    fun selectAll(items: List<BaseItemDto>): LibrarySelection {
        if (!active) return this
        return copy(ids = items.mapNotNullTo(LinkedHashSet()) { it.selectionId() })
    }

    fun clearItems(): LibrarySelection = if (active) copy(ids = emptySet()) else this

    fun exit(): LibrarySelection = LibrarySelection()
}

/** Null for anything the user may not delete, so it can never enter a selection. */
internal fun BaseItemDto.selectionId(): String? =
    id?.takeIf { it.isNotBlank() && isDeletableMedia() }

internal fun selectableItems(items: List<BaseItemDto>): List<BaseItemDto> = items.filter { it.selectionId() != null }

/** User-facing counts for one finished batch deletion. */
data class LibraryDeletionSummary(val deleted: Int, val failed: Int) {
    val requested: Int get() = deleted + failed
    val completelyFailed: Boolean get() = deleted == 0
    val partialFailure: Boolean get() = deleted > 0 && failed > 0
}

internal fun summarizeDeletion(result: BulkDeletionResult) =
    LibraryDeletionSummary(deleted = result.successCount, failed = result.failureCount)
