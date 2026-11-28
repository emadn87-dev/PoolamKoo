package com.poolamko.app

import com.poolamko.app.domain.logic.BalanceCalculator
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.util.EpochRange
import org.junit.Assert.assertEquals
import org.junit.Test

class BalanceCalculatorTest {

    private fun cat(id: Long) = Category(id, "cat$id", TransactionType.EXPENSE, "more", 0xFF000000, true, false, 0)

    private fun txn(id: Long, type: TransactionType, amount: Long, ts: Long) = Transaction(
        id = id, type = type, amount = amount, title = "t$id", categoryId = 1,
        timestamp = ts, note = null, createdAt = ts, updatedAt = ts, category = cat(1),
    )

    @Test
    fun currentBalance_formula() {
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10),
            txn(2, TransactionType.EXPENSE, 200, 20),
            txn(3, TransactionType.INCOME, 100, 30),
        )
        assertEquals(1400L, BalanceCalculator.currentBalance(1000, txns))
    }

    @Test
    fun currentBalance_empty() {
        assertEquals(1000L, BalanceCalculator.currentBalance(1000, emptyList()))
    }

    @Test
    fun runningBalances_ascending() {
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10),
            txn(2, TransactionType.EXPENSE, 200, 20),
        )
        assertEquals(listOf(1500L, 1300L), BalanceCalculator.runningBalances(1000, txns))
    }

    @Test
    fun balanceBefore() {
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10),
            txn(2, TransactionType.EXPENSE, 200, 20),
        )
        assertEquals(1500L, BalanceCalculator.balanceBefore(1000, txns, 20))
        assertEquals(1300L, BalanceCalculator.balanceBefore(1000, txns, 21))
    }

    @Test
    fun monthNet() {
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10),
            txn(2, TransactionType.EXPENSE, 200, 15),
            txn(3, TransactionType.EXPENSE, 999, 100), // outside range
        )
        assertEquals(300L, BalanceCalculator.monthNet(txns, EpochRange(0, 50)))
    }
}