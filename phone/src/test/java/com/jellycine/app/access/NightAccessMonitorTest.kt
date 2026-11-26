package com.jellycine.app.access

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Looper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class NightAccessMonitorTest {
    private lateinit var context: Context
    private lateinit var monitor: NightAccessMonitor
    private lateinit var currentTime: ZonedDateTime
    private val restrictions = mutableListOf<Boolean>()

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        currentTime = ZonedDateTime.parse("2026-11-18T23:59:59+08:00[Asia/Shanghai]")
        monitor = NightAccessMonitor(context, now = { currentTime }) { restrictions += it }
    }

    @After
    fun tearDown() {
        monitor.stop()
    }

    @Test
    fun checksImmediatelyAndRestrictsAtMidnightWithoutReopening() {
        monitor.start()
        assertEquals(listOf(false), restrictions)

        currentTime = currentTime.plusSeconds(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

        assertEquals(listOf(false, true), restrictions)
    }

    @Test
    fun opensAtSevenWhileTheRestrictionScreenIsVisible() {
        currentTime = currentTime.withHour(6).withMinute(59).withSecond(59)
        monitor.start()
        assertEquals(listOf(true), restrictions)

        currentTime = currentTime.plusSeconds(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

        assertEquals(listOf(true, false), restrictions)
    }

    @Test
    fun rechecksOnReturnFromBackgroundAndCancelsChecksWhileStopped() {
        monitor.start()
        monitor.stop()
        monitor.stop()
        restrictions.clear()
        currentTime = currentTime.plusMinutes(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(1))
        assertEquals(emptyList<Boolean>(), restrictions)

        monitor.start()
        assertEquals(listOf(true), restrictions)
    }

    @Test
    fun clockChangeImmediatelyRechecksAndReschedulesOpening() {
        monitor.start()
        restrictions.clear()
        currentTime = currentTime.withHour(6).withMinute(59).withSecond(59)
        sendTimeChange(Intent.ACTION_TIME_CHANGED)
        assertEquals(listOf(true), restrictions)

        currentTime = currentTime.plusSeconds(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals(listOf(true, false), restrictions)
    }

    @Test
    fun timeZoneChangeUsesTheNewLocalTimeAndReplacesThePreviousTimer() {
        currentTime = currentTime.withHour(7).withMinute(30).withSecond(0)
        monitor.start()
        restrictions.clear()
        currentTime = currentTime.withZoneSameInstant(ZoneId.of("Europe/Berlin"))
        sendTimeChange(Intent.ACTION_TIMEZONE_CHANGED)
        assertEquals(listOf(true), restrictions)

        currentTime = currentTime.plusMinutes(30)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(30))
        assertEquals(listOf(true), restrictions)
    }

    @Test
    fun repeatedStartsDoNotRegisterDuplicateTimersOrReceivers() {
        monitor.start()
        monitor.start()
        restrictions.clear()
        currentTime = currentTime.plusSeconds(1)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals(listOf(true), restrictions)
    }

    @Test
    fun stoppedMonitorDoesNotReactToTimeChangeBroadcasts() {
        monitor.start()
        monitor.stop()
        restrictions.clear()
        currentTime = currentTime.plusMinutes(1)
        sendTimeChange(Intent.ACTION_DATE_CHANGED)
        assertEquals(emptyList<Boolean>(), restrictions)
    }

    @Test
    fun explicitResumeCheckRefreshesTheTimeEvenWhenAlreadyStarted() {
        monitor.start()
        restrictions.clear()
        currentTime = currentTime.plusMinutes(1)
        monitor.refresh()
        assertEquals(listOf(true), restrictions)
    }

    private fun sendTimeChange(action: String) {
        context.sendBroadcast(Intent(action))
        shadowOf(Looper.getMainLooper()).idle()
    }
}
