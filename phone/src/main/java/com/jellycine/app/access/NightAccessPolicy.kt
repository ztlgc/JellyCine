package com.jellycine.app.access

import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** 每天按手机本地时间执行，00:00（含）至 07:00（不含）暂停使用。 */
internal object NightAccessPolicy {
    private val openingTime = LocalTime.of(7, 0)

    fun isRestricted(now: ZonedDateTime): Boolean = now.toLocalTime().isBefore(openingTime)

    fun millisUntilTransition(now: ZonedDateTime): Long {
        val nextTransition = if (isRestricted(now)) {
            now.toLocalDate().atTime(openingTime).atZone(now.zone)
        } else {
            now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        }
        return Duration.between(now.toInstant(), nextTransition.toInstant())
            .toMillis().coerceAtLeast(1L)
    }
}
