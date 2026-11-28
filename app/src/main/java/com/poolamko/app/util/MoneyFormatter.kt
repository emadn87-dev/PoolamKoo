package com.poolamko.app.util

import com.poolamko.app.domain.model.TransactionType

class MoneyFormatter(
    val unit: String,
    val persianDigits: Boolean,
) {
    fun format(amount: Long): String {
        val grouped = group(amount.toString())
        val num = if (persianDigits) PersianDigits.toPersian(grouped).replace(',', '٬') else grouped
        return "$num $unit"
    }

    fun formatNumber(amount: Long): String {
        val grouped = group(amount.toString())
        return if (persianDigits) PersianDigits.toPersian(grouped).replace(',', '٬') else grouped
    }

    fun formatSigned(amount: Long, type: TransactionType): String {
        val sign = if (type == TransactionType.INCOME) "+" else "−"
        return "$sign ${format(amount)}"
    }

    fun parse(input: String): Long? = PersianDigits.parseAmount(input)

    fun formatCompact(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val div: Float
        val suffix: String
        when {
            abs >= 1_000_000_000 -> { div = 1_000_000_000f; suffix = " میلیارد" }
            abs >= 1_000_000 -> { div = 1_000_000f; suffix = " م" }
            abs >= 1_000 -> { div = 1_000f; suffix = " هزار" }
            else -> { div = 1f; suffix = "" }
        }
        val text = if (div == 1f) {
            amount.toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", amount / div).trimEnd('0').trimEnd('.')
        }
        val num = if (persianDigits) PersianDigits.toPersian(text) else text
        return num + suffix
    }

    private fun group(digits: String): String {
        val negative = digits.startsWith("-")
        val raw = if (negative) digits.substring(1) else digits
        val sb = StringBuilder()
        val n = raw.length
        for (i in 0 until n) {
            if (i > 0 && (n - i) % 3 == 0) sb.append(',')
            sb.append(raw[i])
        }
        return if (negative) "-$sb" else sb.toString()
    }
}