package com.jellycine.app.ui.curfew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.jellycine.app.curfew.AppCurfew
import com.jellycine.app.ui.screens.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import java.time.Duration
import java.time.LocalDateTime

/** How often the clock is re-read, and therefore how soon the lock lifts/re-arms. */
private const val REFRESH_INTERVAL_MS = 1_000L

/**
 * Wraps the whole app content. While [AppCurfew] is active the screen below is
 * replaced by [CurfewScreen], so the app cannot be used at all during the window.
 */
@Composable
fun CurfewGate(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var blocked by remember { mutableStateOf(AppCurfew.blocked.value) }

    // Covers players that are still alive but no longer composed (e.g. audio in a
    // detached navigation entry) whenever the lock engages.
    LaunchedEffect(Unit) {
        AppCurfew.blocked.collect { isBlocked ->
            if (isBlocked) PlayerViewModel.pauseAllForCurfew()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val current = LocalDateTime.now()
            now = current
            blocked = AppCurfew.publish(current.toLocalTime())

            // Sleep until just past the next tick of the wall clock so the device
            // clock stays accurate even after deep sleep or a time change.
            val nextSecond = current.withNano(0).plusSeconds(1)
            val waitMs = Duration.between(current, nextSecond).toMillis().coerceIn(1L, REFRESH_INTERVAL_MS)
            delay(waitMs)
        }
    }

    if (blocked) {
        CurfewScreen(now = now.toLocalTime(), modifier = modifier)
    } else {
        content()
    }
}
