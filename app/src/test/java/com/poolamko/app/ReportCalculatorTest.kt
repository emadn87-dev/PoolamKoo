package com.poolamko.app

import com.poolamko.app.domain.logic.ReportCalculator
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class ReportCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val food = Category(1, "غذا", TransactionType.EXPENSE, "cart", 0xFF0B6E4F, true, false, 0)
    private val transport = Category(2, "حمل", TransactionType.EXPENSE, "car", 0xFF2D7FF9, true, false, 1)
    private val salary = Category(3, "حقوق", TransactionType.INCOME, "wallet", 0xFF0B6E4F, true, false, 0)

    private fun ts(y: Int, m: Int, d: Int) = JalaliDate(y, m, d).toEpochStartOfDay(zone)

    private fun txn(id: Long, type: TransactionType, amount: Long, cat: Category, y: Int, m: Int, d: Int) =
        Transaction(id, type, amount, "t$id", cat.id, ts(y, m, d), null, ts(y, m, d), ts(y, m, d), cat)

    private val txns = listOf(
        txn(1, TransactionType.INCOME, 5000, salary, 1403, 1, 5),
        txn(2, TransactionType.EXPENSE, 1000, food, 1403, 1, 10),
        txn(3, TransactionType.EXPENSE, 500, transport, 1403, 1, 15),
        txn(4, TransactionType.EXPENSE, 2000, food, 1403, 2, 10),
    )

    private val key1 = JalaliDate(1403, 1, 1).monthKey
    private val key2 = JalaliDate(1403, 2, 1).monthKey

    @Test
    fun buckets_incomeExpenseDiversity() {
        val buckets = ReportCalculator.bucketsForMonths(txns, listOf(key1, key2), zone)
        assertEquals(5000L, buckets[0].income)
        assertEquals(1500L, buckets[0].expense)
        assertEquals(3500L, buckets[0].net)
        assertEquals(2, buckets[0].distinctExpenseCategories)
        assertEquals(2000L, buckets[1].expense)
        assertEquals(1, buckets[1].distinctExpenseCategories)
    }

    @Test
    fun report_selectedMonthMetrics() {
        val report = ReportCalculator.report(1000, txns, key2, zone)
        assertEquals(2000L, report.selectedMonthExpense)
        assertEquals(1500L, report.previousMonthExpense)
        assertNotNull(report.expenseDeltaPercent)
        assertEquals(33.33f, report.expenseDeltaPercent!!, 0.1f)
        assertEquals(2000L / 31, report.dailyAverageExpense) // 1403-02 has 31 days, past month
        assertEquals("غذا", report.topCategory?.category?.name)
        assertEquals(1, report.categoryStats.size)
        assertEquals(1.0f, report.categoryStats[0].share, 0.001f)
    }

    @Test
    fun report_balanceTrend() {
        val report = ReportCalculator.report(1000, txns, key2, zone, monthsBack = 2)
        // end of 1403-01: 1000 + 5000 - 1500 = 4500 ; end of 1403-02: 4500 - 2000 = 2500
        assertEquals(4500L, report.balanceTrend[0].balance)
        assertEquals(2500L, report.balanceTrend[1].balance)
    }

    @Test
    fun dashboard_summary() {
        val dash = ReportCalculator.dashboard(1000, txns, key2, zone)
        assertEquals(2500L, dash.balance)
        assertEquals(2000L, dash.monthExpense)
        assertEquals(0L, dash.monthIncome)
        assertEquals(4500L, dash.previousMonthEndBalance)
        assertEquals(-2000L, dash.monthNet)
    }

    @Test
    fun groupHistory_monthAndDay() {
        val months = ReportCalculator.groupHistory(txns, zone)
        assertEquals(2, months.size)
        assertEquals(key2, months[0].monthKey) // most recent first
        assertEquals(key1, months[1].monthKey)
        assertEquals(3, months[1].days.sumOf { it.transactions.size })
        assertTrue(months[0].days[0].transactions.any { it.id == 4L })
    }
}