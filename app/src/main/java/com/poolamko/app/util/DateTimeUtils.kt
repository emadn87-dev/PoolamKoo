package com.poolamko.app.util

import java.time.ZoneId

data class EpochRange(val start: Long, val endExclusive: Long) {
    operator fun contains(t: Long): Boolean = t >= start && t < endExclusive
}

object DateTimeUtils {
    fun zone(): ZoneId = ZoneId.systemDefault()

    fun now(): Long = System.currentTimeMillis()

    fun currentMonthKey(): Int = JalaliDate.today(zone()).monthKey

    fun monthRange(monthKey: Int): EpochRange {
        val start = JalaliDate.fromMonthKey(monthKey).toEpochStartOfDay(zone())
        val end = JalaliDate.fromMonthKey(monthKey + 1).toEpochStartOfDay(zone())
        return EpochRange(start, end)
    }

    fun addMonths(monthKey: Int, delta: Int): Int = monthKey + delta

    fun lastNMonthKeys(n: Int, endKey: Int = currentMonthKey()): List<Int> =
        (0 until n).map { endKey - (n - 1 - it) }

    fun monthLabel(monthKey: Int): String = JalaliDate.fromMonthKey(monthKey).formatMonthYear()

    fun startOfDay(epochMillis: Long): Long {
        val z = zone()
        return java.time.Instant.ofEpochMilli(epochMillis).atZone(z).toLocalDate()
            .atStartOfDay(z).toInstant().toEpochMilli()
    }

    fun daysElapsedInMonth(monthKey: Int): Int {
        val today = JalaliDate.today(zone())
        val target = JalaliDate.fromMonthKey(monthKey)
        return when {
            monthKey == today.monthKey -> today.day
            monthKey < today.monthKey -> JalaliDate.daysInMonth(target.year, target.month)
            else -> 0
        }
    }
}