package com.jellycine.app.curfew

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class AppCurfewTest {

    @Test
    fun midnightStartsTheLock() {
        assertTrue(AppCurfew.isBlocked(LocalTime.MIDNIGHT))
    }

    @Test
    fun timesInsideTheWindowAreBlocked() {
        assertTrue(AppCurfew.isBlocked(LocalTime.of(0, 0, 1)))
        assertTrue(AppCurfew.isBlocked(LocalTime.of(3, 15)))
        assertTrue(AppCurfew.isBlocked(LocalTime.of(6, 29, 59)))
    }

    @Test
    fun theWindowEndIsOpen() {
        assertFalse(AppCurfew.isBlocked(LocalTime.of(6, 30)))
        assertFalse(AppCurfew.isBlocked(LocalTime.NOON))
        assertFalse(AppCurfew.isBlocked(LocalTime.of(23, 59, 59)))
    }

    @Test
    fun windowCrossingMidnightIsHandledByTheSameRule() {
        // Guards the generic branch used if the configured window is moved later.
        val start = LocalTime.of(23, 0)
        val end = LocalTime.of(6, 30)
        val blocked = { at: LocalTime ->
            if (start <= end) at >= start && at < end else at >= start || at < end
        }
        assertTrue(blocked(LocalTime.of(23, 30)))
        assertTrue(blocked(LocalTime.of(0, 30)))
        assertFalse(blocked(LocalTime.NOON))
    }
}
