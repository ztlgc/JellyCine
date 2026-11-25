package com.jellycine.data.model

/**
 * Whether the current user may delete this item.
 *
 * This is the single rule shared by the detail page's delete button and library
 * bulk deletion: only standalone video files the server reports as deletable.
 * Folders, series, seasons and collections are containers, so deleting them
 * would silently remove everything below them; they never become selectable.
 */
fun BaseItemDto.isDeletableMedia(): Boolean =
    !id.isNullOrBlank() &&
        isFolder != true &&
        canDelete != false &&
        type.equals("Video", ignoreCase = true)

/** Per-item result of a library batch deletion; failures stay visible instead of aborting the batch. */
data class BulkDeletionResult(
    val requestedIds: List<String>,
    val deletedIds: List<String>,
    val failedIds: List<String>
) {
    val successCount: Int get() = deletedIds.size
    val failureCount: Int get() = failedIds.size
}
