package com.jellycine.app.ui.screens.dashboard.media

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jellycine.app.R

private val accentBlue = Color(0xFFA5C9FF)

/**
 * Top action row shown while a list is in multi-select mode:
 * exit, "selected N", select all / deselect all and the batch delete action.
 */
@Composable
internal fun LibrarySelectionBar(
    count: Int,
    allSelected: Boolean,
    deleting: Boolean,
    onExit: () -> Unit,
    onToggleAll: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFA5C9FF)
) {
    Row(modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onExit) {
            Icon(Icons.Default.Close, stringResource(R.string.library_selection_exit), tint = Color.White)
        }
        Text(
            text = stringResource(R.string.library_selection_count, count),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onToggleAll) {
            Text(
                stringResource(if (allSelected) R.string.library_select_none else R.string.library_select_all),
                color = accent
            )
        }
        if (deleting) {
            CircularProgressIndicator(Modifier.size(22.dp), color = accent, strokeWidth = 2.dp)
        } else {
            IconButton(onClick = onDelete, enabled = count > 0) {
                Icon(
                    Icons.Default.DeleteOutline,
                    stringResource(R.string.library_delete),
                    tint = if (count > 0) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.35f)
                )
            }
        }
    }
}

/** Irreversible batch deletion confirmation. */
@Composable
internal fun LibraryDeleteDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.library_delete_title)) },
        text = { Text(stringResource(R.string.library_delete_message, count)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.library_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.library_delete_cancel)) }
        }
    )
}

/** Checkbox-style marker drawn over selectable cards/lists. */
@Composable
internal fun SelectionMark(selected: Boolean, selectable: Boolean, modifier: Modifier = Modifier) {
    val tint = when {
        !selectable -> Color.White.copy(alpha = 0.35f)
        selected -> accentBlue
        else -> Color.White.copy(alpha = 0.75f)
    }
    Box(
        modifier.size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = stringResource(if (selected) R.string.library_selected else R.string.library_select),
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Tap and long-press for a list item. Selection mode changes what a tap means but the
 * long press stays available, so a long press never re-triggers the detail/play action.
 */
@OptIn(ExperimentalFoundationApi::class)
internal fun Modifier.libraryItemInteractions(
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
): Modifier = this
    .clip(RoundedCornerShape(10.dp))
    .then(if (selected) Modifier.background(accentBlue.copy(alpha = 0.18f)) else Modifier)
    .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick)

/** Toast message for a finished batch; callers show it once and then consume the outcome. */
internal fun LibraryDeletionSummary.messageRes(): Int = when {
    failed == 0 -> R.string.library_delete_done
    deleted == 0 -> R.string.library_delete_failed
    else -> R.string.library_delete_partial
}

internal fun LibraryDeletionSummary.messageArgs(): Array<Any> = when {
    failed == 0 -> arrayOf(deleted)
    deleted == 0 -> arrayOf(failed)
    else -> arrayOf(deleted, failed)
}
