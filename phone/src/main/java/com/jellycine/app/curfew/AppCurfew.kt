package com.jellycine.app.curfew

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime

/**
 * Nightly lock window, evaluated against the device's local clock.
 *
 * The app is unusable from [blockStart] (inclusive) until [blockEnd] (exclusive),
 * i.e. every day between 00:00 and 06:30. Change the two timestamps to adjust the
 * window; the rest of the app reads the state from [blocked].
 */
object AppCurfew {
    val blockStart: LocalTime = LocalTime.MIDNIGHT
    val blockEnd: LocalTime = LocalTime.of(6, 30)

    fun isBlocked(at: LocalTime): Boolean =
        if (blockStart <= blockEnd) {
            at >= blockStart && at < blockEnd
        } else {
            // Window crosses midnight (for example 23:00-06:30).
            at >= blockStart || at < blockEnd
        }

    fun isBlockedNow(): Boolean = isBlocked(LocalTime.now())

    private val _blocked = MutableStateFlow(isBlockedNow())

    /** Latest state; players observe it to stop as soon as the window opens. */
    val blocked: StateFlow<Boolean> = _blocked.asStateFlow()

    /** Re-evaluates the window and publishes the state for the given clock time. */
    fun publish(at: LocalTime = LocalTime.now()): Boolean {
        val value = isBlocked(at)
        if (_blocked.value != value) {
            _blocked.value = value
        }
        return value
    }
}
