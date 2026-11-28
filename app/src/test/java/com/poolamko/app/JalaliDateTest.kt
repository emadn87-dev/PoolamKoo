package com.poolamko.app

import com.poolamko.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class JalaliDateTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun gregorianToJalali_nowruzAnchors() {
        assertEquals(JalaliDate(1403, 1, 1), JalaliDate.fromLocalDate(LocalDate.of(2024, 3, 20)))
        assertEquals(JalaliDate(1404, 1, 1), JalaliDate.fromLocalDate(LocalDate.of(2025, 3, 21)))
        assertEquals(JalaliDate(1402, 1, 1), JalaliDate.fromLocalDate(LocalDate.of(2023, 3, 21)))
    }

    @Test
    fun gregorianToJalali_knownDates() {
        assertEquals(JalaliDate(1378, 10, 11), JalaliDate.fromLocalDate(LocalDate.of(2000, 1, 1)))
        assertEquals(JalaliDate(1357, 11, 22), JalaliDate.fromLocalDate(LocalDate.of(1979, 2, 11)))
    }

    @Test
    fun roundTrip_jalaliToGregorianAndBack() {
        val dates = listOf(
            JalaliDate(1403, 1, 1), JalaliDate(1403, 6, 31), JalaliDate(1403, 7, 1),
            JalaliDate(1403, 12, 30), JalaliDate(1402, 12, 29), JalaliDate(1404, 5, 15),
        )
        dates.forEach { d ->
            assertEquals(d, JalaliDate.fromLocalDate(d.toLocalDate()))
        }
    }

    @Test
    fun epochRoundTrip() {
        val d = JalaliDate(1403, 8, 23)
        val epoch = d.toEpochStartOfDay(zone)
        assertEquals(d, JalaliDate.fromEpoch(epoch, zone))
    }

    @Test
    fun monthLengths() {
        assertEquals(31, JalaliDate.daysInMonth(1403, 1))
        assertEquals(31, JalaliDate.daysInMonth(1403, 6))
        assertEquals(30, JalaliDate.daysInMonth(1403, 7))
        assertEquals(30, JalaliDate.daysInMonth(1403, 11))
        assertEquals(30, JalaliDate.daysInMonth(1403, 12)) // 1403 leap
        assertEquals(29, JalaliDate.daysInMonth(1402, 12)) // 1402 not leap
    }

    @Test
    fun leapYears() {
        assertTrue(JalaliDate.isLeap(1399))
        assertTrue(JalaliDate.isLeap(1403))
        assertFalse(JalaliDate.isLeap(1402))
        assertFalse(JalaliDate.isLeap(1400))
    }

    @Test
    fun monthKeyRoundTrip() {
        val d = JalaliDate(1403, 8, 23)
        assertEquals(d.monthKey, JalaliDate.fromMonthKey(d.monthKey).monthKey)
        assertEquals(1403, JalaliDate.fromMonthKey(d.monthKey).year)
        assertEquals(8, JalaliDate.fromMonthKey(d.monthKey).month)
    }

    @Test
    fun weekDayIndex_saturdayIsZero() {
        // 2024-03-20 is a Wednesday -> Persian index 4 (چهارشنبه)
        assertEquals(4, JalaliDate.weekDayIndex(LocalDate.of(2024, 3, 20)))
        // 2024-03-23 is a Saturday -> 0
        assertEquals(0, JalaliDate.weekDayIndex(LocalDate.of(2024, 3, 23)))
    }
}