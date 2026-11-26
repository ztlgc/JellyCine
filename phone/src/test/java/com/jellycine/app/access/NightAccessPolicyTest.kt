package com.jellycine.app.access

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

class NightAccessPolicyTest {
    private val shanghai = ZoneId.of("Asia/Shanghai")

    private fun localTime(time: String): ZonedDateTime =
        ZonedDateTime.parse("2026-11-18T${time}+08:00[Asia/Shanghai]")

    @Test
    fun restrictsFromMidnightInclusiveUntilSevenExclusive() {
        assertTrue(NightAccessPolicy.isRestricted(localTime("00:00:00")))
        assertTrue(NightAccessPolicy.isRestricted(localTime("06:59:59.999999999")))
        assertFalse(NightAccessPolicy.isRestricted(localTime("07:00:00")))
        assertFalse(NightAccessPolicy.isRestricted(localTime("12:00:00")))
        assertFalse(NightAccessPolicy.isRestricted(localTime("23:59:59.999999999")))
    }

    @Test
    fun schedulesOpeningAtSevenAndRestrictionAtNextMidnight() {
        assertEquals(Duration.ofHours(7).toMillis(), NightAccessPolicy.millisUntilTransition(localTime("00:00:00")))
        assertEquals(1_000L, NightAccessPolicy.millisUntilTransition(localTime("06:59:59")))
        assertEquals(Duration.ofHours(17).toMillis(), NightAccessPolicy.millisUntilTransition(localTime("07:00:00")))
        assertEquals(1_000L, NightAccessPolicy.millisUntilTransition(localTime("23:59:59")))
        assertEquals(1L, NightAccessPolicy.millisUntilTransition(localTime("23:59:59.999999999")))
    }

    @Test
    fun followsTheLocalTimeZoneForTheSameInstant() {
        val morning = localTime("07:30:00")
        assertFalse(NightAccessPolicy.isRestricted(morning))
        assertTrue(NightAccessPolicy.isRestricted(morning.withZoneSameInstant(ZoneId.of("Europe/Berlin"))))
    }

    @Test
    fun schedulesAcrossMonthAndYearBoundaries() {
        listOf(
            ZonedDateTime.of(2026, 11, 30, 23, 59, 59, 0, shanghai),
            ZonedDateTime.of(2026, 12, 31, 23, 59, 59, 0, shanghai)
        ).forEach { now ->
            assertEquals(1_000L, NightAccessPolicy.millisUntilTransition(now))
            assertTrue(NightAccessPolicy.isRestricted(now.plusSeconds(1)))
        }
    }

    @Test
    fun openingStaysAtLocalSevenAcrossDaylightSavingChanges() {
        val newYork = ZoneId.of("America/New_York")
        val springMidnight = ZonedDateTime.of(2026, 3, 8, 0, 0, 0, 0, newYork)
        val autumnMidnight = ZonedDateTime.of(2026, 11, 1, 0, 0, 0, 0, newYork)

        assertEquals(Duration.ofHours(6).toMillis(), NightAccessPolicy.millisUntilTransition(springMidnight))
        assertEquals(Duration.ofHours(8).toMillis(), NightAccessPolicy.millisUntilTransition(autumnMidnight))
        assertFalse(NightAccessPolicy.isRestricted(springMidnight.plusHours(6)))
        assertFalse(NightAccessPolicy.isRestricted(autumnMidnight.plusHours(8)))
    }

    @Test
    fun midnightClockGapStillSchedulesTheStartOfTheRestrictedPeriod() {
        val now = ZonedDateTime.of(2018, 11, 3, 23, 59, 59, 0, ZoneId.of("America/Sao_Paulo"))
        assertEquals(1_000L, NightAccessPolicy.millisUntilTransition(now))
        assertTrue(NightAccessPolicy.isRestricted(now.plusSeconds(1)))
    }
}
