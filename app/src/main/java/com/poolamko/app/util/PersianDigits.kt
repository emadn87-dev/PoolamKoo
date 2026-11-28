package com.poolamko.app.util

object PersianDigits {
    private const val FA_ZERO = 0x06F0
    private const val AR_ZERO = 0x0660

    private fun faDigit(d: Int): Char = (FA_ZERO + d).toChar()

    fun toPersian(input: String): String =
        input.map { if (it in '0'..'9') faDigit(it - '0') else it }.joinToString("")

    fun toLatin(input: String): String = input.map { c ->
        when (c.code) {
            in FA_ZERO..FA_ZERO + 9 -> ('0'.code + (c.code - FA_ZERO)).toChar()
            in AR_ZERO..AR_ZERO + 9 -> ('0'.code + (c.code - AR_ZERO)).toChar()
            else -> c
        }
    }.joinToString("")

    /** Extract a non-negative whole number from free-form user input. */
    fun parseAmount(input: String): Long? {
        val digits = toLatin(input).filter { it in '0'..'9' }
        if (digits.isEmpty()) return null
        return digits.toLongOrNull()
    }
}