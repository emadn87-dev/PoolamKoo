package com.poolamko.app.domain.model

import com.poolamko.app.util.JalaliDate

data class Category(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorArgb: Long,
    val isDefault: Boolean,
    val isFallback: Boolean,
    val sortOrder: Int,
)

data class BankCard(
    val id: Long,
    val name: String,
    val bankName: String?,
    val colorArgb: Long,
    val initialBalance: Long,
    val sortOrder: Int,
)

data class Transaction(
    val id: Long,
    val type: TransactionType,
    val amount: Long,
    val title: String,
    val categoryId: Long,
    val timestamp: Long,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val category: Category,
    val cardId: Long? = null,
    val card: BankCard? = null,
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencyUnit: String = "تومان",
    val usePersianDigits: Boolean = true,
    val initialBalance: Long = 0L,
)

data class MonthBucket(
    val monthKey: Int,
    val label: String,
    val income: Long,
    val expense: Long,
    val net: Long,
    val expenseCount: Int,
    val distinctExpenseCategories: Int,
)

data class CategoryStat(
    val category: Category,
    val total: Long,
    val count: Int,
    val share: Float,
)

data class BalancePoint(
    val monthKey: Int,
    val label: String,
    val balance: Long,
)

data class CardBalance(
    val card: BankCard,
    val balance: Long,
)

data class DashboardData(
    val balance: Long,
    val monthIncome: Long,
    val monthExpense: Long,
    val monthNet: Long,
    val previousMonthNet: Long,
    val previousMonthEndBalance: Long,
    val recent: List<Transaction>,
    val summaryMonths: List<MonthBucket>,
    val cardBalances: List<CardBalance> = emptyList(),
)

data class ReportData(
    val months: List<MonthBucket>,
    val selectedMonthKey: Int,
    val selectedMonthLabel: String,
    val categoryStats: List<CategoryStat>,
    val topCategory: CategoryStat?,
    val selectedMonthExpense: Long,
    val selectedMonthIncome: Long,
    val previousMonthExpense: Long,
    val expenseDeltaPercent: Float?,
    val dailyAverageExpense: Long,
    val balanceTrend: List<BalancePoint>,
)

data class HistoryDay(
    val date: JalaliDate,
    val transactions: List<Transaction>,
    val income: Long,
    val expense: Long,
)

data class HistoryMonth(
    val monthKey: Int,
    val label: String,
    val days: List<HistoryDay>,
)