package com.example

import com.example.data.notifications.BriefingNotificationScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class BriefingNotificationSchedulerTest {

    @Test
    fun parseHourMinute_validAndInvalid() {
        assertEquals(7 to 0, BriefingNotificationScheduler.parseHourMinute("07:00"))
        assertEquals(9 to 5, BriefingNotificationScheduler.parseHourMinute("9:05"))
        assertEquals(23 to 59, BriefingNotificationScheduler.parseHourMinute("23:59"))
        assertNull(BriefingNotificationScheduler.parseHourMinute("24:00"))
        assertNull(BriefingNotificationScheduler.parseHourMinute("12:60"))
        assertNull(BriefingNotificationScheduler.parseHourMinute("invalid"))
        assertNull(BriefingNotificationScheduler.parseHourMinute(""))
    }

    @Test
    fun normalizeTimes_deduplicatesSortsAndFallsBack() {
        val result = BriefingNotificationScheduler.normalizeTimes(
            listOf("23:00", "7:00", "07:00", "bad", "15:30")
        )
        assertEquals(listOf("07:00", "15:30", "23:00"), result)

        val fallback = BriefingNotificationScheduler.normalizeTimes(listOf("invalid"))
        assertEquals(BriefingNotificationScheduler.DEFAULT_CHECK_TIMES, fallback)
    }

    @Test
    fun computeNextTriggerMs_futureTodayAndRolloverTomorrow() {
        val tz = TimeZone.getTimeZone("Africa/Casablanca")
        val base = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 30, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val laterToday = BriefingNotificationScheduler.computeNextTriggerMs("12:00", base)
        assertTrue(laterToday > base + 1_000L)
        val calToday = Calendar.getInstance(tz).apply { timeInMillis = laterToday }
        assertEquals(30, calToday.get(Calendar.DAY_OF_MONTH))
        assertEquals(12, calToday.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, calToday.get(Calendar.MINUTE))

        val tomorrow = BriefingNotificationScheduler.computeNextTriggerMs("07:00", base)
        assertTrue(tomorrow > base + 1_000L)
        val calTomorrow = Calendar.getInstance(tz).apply { timeInMillis = tomorrow }
        assertEquals(31, calTomorrow.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, calTomorrow.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, calTomorrow.get(Calendar.MINUTE))

        val exactMinuteRollsOver = BriefingNotificationScheduler.computeNextTriggerMs("10:00", base)
        val calExact = Calendar.getInstance(tz).apply { timeInMillis = exactMinuteRollsOver }
        assertEquals(31, calExact.get(Calendar.DAY_OF_MONTH))
    }
}
