package com.poolamko.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Jalali (Shamsi) calendar date. Conversion uses the standard arithmetic
 * (Borkowski / jdf) algorithm; internal storage everywhere else is epoch UTC.
 */
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<JalaliDate> {

    val monthKey: Int get() = year * 12 + (month - 1)

    fun toLocalDate(): LocalDate {
        val g = jalaliToGregorian(year, month, day)
        return LocalDate.of(g[0], g[1], g[2])
    }

    fun toEpochStartOfDay(zone: ZoneId): Long =
        toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    /** e.g. 1403/08/23 (Latin digits; apply PersianDigits in UI). */
    fun formatShort(): String =
        "%04d/%02d/%02d".format(year, month, day)

    /** e.g. 23 آبان 1403 */
    fun formatLong(): String = "$day ${MONTH_NAMES[month - 1]} $year"

    fun formatMonthYear(): String = "${MONTH_NAMES[month - 1]} $year"

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    companion object {
        val MONTH_NAMES = listOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
        )
        val WEEKDAY_NAMES = listOf(
            "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه",
        )
        val WEEKDAY_SHORT = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

        fun fromLocalDate(date: LocalDate): JalaliDate {
            val j = gregorianToJalali(date.year, date.monthValue, date.dayOfMonth)
            return JalaliDate(j[0], j[1], j[2])
        }

        fun fromEpoch(millis: Long, zone: ZoneId): JalaliDate =
            fromLocalDate(Instant.ofEpochMilli(millis).atZone(zone).toLocalDate())

        fun today(zone: ZoneId): JalaliDate = fromLocalDate(LocalDate.now(zone))

        fun fromMonthKey(monthKey: Int): JalaliDate =
            JalaliDate(monthKey / 12, monthKey % 12 + 1, 1)

        fun isLeap(year: Int): Boolean {
            val start = JalaliDate(year, 1, 1).toLocalDate().toEpochDay()
            val next = JalaliDate(year + 1, 1, 1).toLocalDate().toEpochDay()
            return next - start == 366L
        }

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeap(year)) 30 else 29
            else -> 30
        }

        /** Persian week index: Saturday = 0 … Friday = 6. */
        fun weekDayIndex(date: LocalDate): Int = (date.dayOfWeek.value + 1) % 7

        private val G_DAYS_IN_MONTH = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

        fun gregorianToJalali(gy: Int, gm: Int, gd: Int): IntArray {
            val gy2 = if (gm > 2) gy + 1 else gy
            var days = 355666L + (365L * gy) + ((gy2 + 3L) / 4) - ((gy2 + 99L) / 100) +
                ((gy2 + 399L) / 400) + gd + G_DAYS_IN_MONTH[gm - 1]
            var jy = -1595 + 33 * (days / 12053).toInt()
            days %= 12053
            jy += 4 * (days / 1461).toInt()
            days %= 1461
            if (days > 365) {
                jy += ((days - 1) / 365).toInt()
                days = (days - 1) % 365
            }
            val jm: Int
            val jd: Int
            if (days < 186) {
                jm = 1 + (days / 31).toInt()
                jd = 1 + (days % 31).toInt()
            } else {
                jm = 7 + ((days - 186) / 30).toInt()
                jd = 1 + ((days - 186) % 30).toInt()
            }
            return intArrayOf(jy, jm, jd)
        }

        fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): IntArray {
            val jy2 = jy + 1595
            var days = -355668L + (365L * jy2) + ((jy2 / 33L) * 8) + (((jy2 % 33) + 3L) / 4) +
                jd + (if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186)
            var gy = 400 * (days / 146097).toInt()
            days %= 146097
            if (days > 36524) {
                days -= 1
                gy += 100 * (days / 36524).toInt()
                days %= 36524
                if (days >= 365) days += 1
            }
            gy += 4 * (days / 1461).toInt()
            days %= 1461
            if (days > 365) {
                gy += ((days - 1) / 365).toInt()
                days = (days - 1) % 365
            }
            var gd = (days + 1).toInt()
            val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
            val monthLen = intArrayOf(0, 31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
            var gm = 0
            while (gm < 13 && gd > monthLen[gm]) {
                gd -= monthLen[gm]
                gm++
            }
            return intArrayOf(gy, gm, gd)
        }
    }
}