package com.poolamko.app

import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.util.MoneyFormatter
import com.poolamko.app.util.PersianDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyFormatterTest {

    private val faSep = 0x066C.toChar()

    @Test
    fun format_persianDigitsWithSeparator() {
        val f = MoneyFormatter("تومان", true)
        val expected = PersianDigits.toPersian("1,234,567").replace(',', faSep) + " تومان"
        assertEquals(expected, f.format(1234567))
    }

    @Test
    fun format_latinDigits() {
        val f = MoneyFormatter("تومان", false)
        assertEquals("1,000 تومان", f.format(1000))
        assertEquals("0 تومان", f.format(0))
    }

    @Test
    fun formatSigned() {
        val f = MoneyFormatter("تومان", false)
        assertTrue(f.formatSigned(500, TransactionType.INCOME).startsWith("+"))
        assertTrue(f.formatSigned(500, TransactionType.EXPENSE).startsWith("−"))
    }

    @Test
    fun parse_persianAndSeparators() {
        val f = MoneyFormatter("تومان", true)
        assertEquals(12345L, f.parse(PersianDigits.toPersian("12345")))
        assertEquals(1234L, f.parse("1,234 تومان"))
        assertEquals(1234L, f.parse(PersianDigits.toPersian("1,234")))
        assertNull(f.parse(""))
        assertNull(f.parse("abc"))
    }

    @Test
    fun formatCompact() {
        val f = MoneyFormatter("تومان", false)
        assertEquals("500", f.formatCompact(500))
        assertTrue(f.formatCompact(1_500_000).contains("م"))
        assertTrue(f.formatCompact(2_000_000_000).contains("میلیارد"))
    }

    @Test
    fun persianDigitsRoundTrip() {
        val latin = "1234567890"
        val persian = PersianDigits.toPersian(latin)
        assertTrue(persian.all { it.code in 0x06F0..0x06F9 })
        assertEquals(latin, PersianDigits.toLatin(persian))
    }

    @Test
    fun arabicIndicToLatin() {
        val arabic = (0..9).map { (0x0660 + it).toChar() }.joinToString("")
        assertEquals("0123456789", PersianDigits.toLatin(arabic))
    }
}