package com.poolamko.app.domain.logic

import com.poolamko.app.domain.model.BalancePoint
import com.poolamko.app.domain.model.CategoryStat
import com.poolamko.app.domain.model.DashboardData
import com.poolamko.app.domain.model.HistoryDay
import com.poolamko.app.domain.model.HistoryMonth
import com.poolamko.app.domain.model.MonthBucket
import com.poolamko.app.domain.model.ReportData
import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.util.EpochRange
import com.poolamko.app.util.JalaliDate
import java.time.ZoneId

object ReportCalculator {

    private fun range(monthKey: Int, zone: ZoneId): EpochRange {
        val start = JalaliDate.fromMonthKey(monthKey).toEpochStartOfDay(zone)
        val end = JalaliDate.fromMonthKey(monthKey + 1).toEpochStartOfDay(zone)
        return EpochRange(start, end)
    }

    fun bucketsForMonths(
        transactions: List<Transaction>,
        monthKeys: List<Int>,
        zone: ZoneId,
    ): List<MonthBucket> = monthKeys.map { key ->
        val r = range(key, zone)
        val inMonth = transactions.filter { it.timestamp in r }
        val income = inMonth.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expenseTx = inMonth.filter { it.type == TransactionType.EXPENSE }
        val expense = expenseTx.sumOf { it.amount }
        MonthBucket(
            monthKey = key,
            label = JalaliDate.fromMonthKey(key).formatMonthYear(),
            income = income,
            expense = expense,
            net = income - expense,
            expenseCount = expenseTx.size,
            distinctExpenseCategories = expenseTx.map { it.categoryId }.distinct().size,
        )
    }

    fun dashboard(
        initialBalance: Long,
        transactions: List<Transaction>,
        currentMonthKey: Int,
        zone: ZoneId,
        recentLimit: Int = 8,
        summaryMonths: Int = 6,
    ): DashboardData {
        val cur = range(currentMonthKey, zone)
        val prev = range(currentMonthKey - 1, zone)
        val balance = BalanceCalculator.currentBalance(initialBalance, transactions)
        val monthIncome = BalanceCalculator.sumInRange(transactions, TransactionType.INCOME, cur)
        val monthExpense = BalanceCalculator.sumInRange(transactions, TransactionType.EXPENSE, cur)
        val prevIncome = BalanceCalculator.sumInRange(transactions, TransactionType.INCOME, prev)
        val prevExpense = BalanceCalculator.sumInRange(transactions, TransactionType.EXPENSE, prev)
        val prevEndBalance = BalanceCalculator.balanceBefore(initialBalance, transactions, cur.start)
        val keys = (0 until summaryMonths).map { currentMonthKey - (summaryMonths - 1) + it }
        val recent = transactions.sortedByDescending { it.timestamp }.take(recentLimit)
        return DashboardData(
            balance = balance,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            monthNet = monthIncome - monthExpense,
            previousMonthNet = prevIncome - prevExpense,
            previousMonthEndBalance = prevEndBalance,
            recent = recent,
            summaryMonths = bucketsForMonths(transactions, keys, zone),
        )
    }

    fun categoryStats(expenseTransactions: List<Transaction>): List<CategoryStat> {
        val total = expenseTransactions.sumOf { it.amount }
        return expenseTransactions.groupBy { it.categoryId }.map { (_, list) ->
            val sum = list.sumOf { it.amount }
            CategoryStat(
                category = list.first().category,
                total = sum,
                count = list.size,
                share = if (total > 0) sum.toFloat() / total else 0f,
            )
        }.sortedByDescending { it.total }
    }

    private fun daysElapsed(monthKey: Int, zone: ZoneId): Int {
        val today = JalaliDate.today(zone)
        val target = JalaliDate.fromMonthKey(monthKey)
        return when {
            monthKey == today.monthKey -> today.day
            monthKey < today.monthKey -> JalaliDate.daysInMonth(target.year, target.month)
            else -> 0
        }
    }

    fun balanceTrend(
        initialBalance: Long,
        transactions: List<Transaction>,
        monthKeys: List<Int>,
        zone: ZoneId,
    ): List<BalancePoint> = monthKeys.map { key ->
        val end = range(key, zone).endExclusive
        BalancePoint(
            monthKey = key,
            label = JalaliDate.fromMonthKey(key).formatMonthYear(),
            balance = BalanceCalculator.balanceBefore(initialBalance, transactions, end),
        )
    }

    fun report(
        initialBalance: Long,
        transactions: List<Transaction>,
        selectedMonthKey: Int,
        zone: ZoneId,
        monthsBack: Int = 6,
    ): ReportData {
        val keys = (0 until monthsBack).map { selectedMonthKey - (monthsBack - 1) + it }
        val buckets = bucketsForMonths(transactions, keys, zone)
        val sel = range(selectedMonthKey, zone)
        val prev = range(selectedMonthKey - 1, zone)
        val selExpenseTx = transactions.filter { it.type == TransactionType.EXPENSE && it.timestamp in sel }
        val selExpense = selExpenseTx.sumOf { it.amount }
        val selIncome = BalanceCalculator.sumInRange(transactions, TransactionType.INCOME, sel)
        val prevExpense = BalanceCalculator.sumInRange(transactions, TransactionType.EXPENSE, prev)
        val stats = categoryStats(selExpenseTx)
        val elapsed = daysElapsed(selectedMonthKey, zone)
        val delta = if (prevExpense > 0) (selExpense - prevExpense).toFloat() / prevExpense * 100f else null
        return ReportData(
            months = buckets,
            selectedMonthKey = selectedMonthKey,
            selectedMonthLabel = JalaliDate.fromMonthKey(selectedMonthKey).formatMonthYear(),
            categoryStats = stats,
            topCategory = stats.maxByOrNull { it.total },
            selectedMonthExpense = selExpense,
            selectedMonthIncome = selIncome,
            previousMonthExpense = prevExpense,
            expenseDeltaPercent = delta,
            dailyAverageExpense = if (elapsed > 0) selExpense / elapsed else 0L,
            balanceTrend = balanceTrend(initialBalance, transactions, keys, zone),
        )
    }

    fun groupHistory(transactions: List<Transaction>, zone: ZoneId): List<HistoryMonth> {
        val sorted = transactions.sortedByDescending { it.timestamp }
        val byMonth = sorted.groupBy { JalaliDate.fromEpoch(it.timestamp, zone).monthKey }
        return byMonth.keys.sortedDescending().map { key ->
            val monthTx = byMonth.getValue(key)
            val byDay = monthTx.groupBy { JalaliDate.fromEpoch(it.timestamp, zone) }
            val days = byDay.keys.sortedDescending().map { date ->
                val dayTx = byDay.getValue(date).sortedByDescending { it.timestamp }
                HistoryDay(
                    date = date,
                    transactions = dayTx,
                    income = dayTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                    expense = dayTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                )
            }
            HistoryMonth(key, JalaliDate.fromMonthKey(key).formatMonthYear(), days)
        }
    }
}