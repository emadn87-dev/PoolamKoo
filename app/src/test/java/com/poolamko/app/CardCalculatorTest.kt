package com.poolamko.app

import com.poolamko.app.domain.logic.CardCalculator
import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class CardCalculatorTest {

    private fun cat(id: Long) = Category(id, "cat$id", TransactionType.EXPENSE, "more", 0xFF000000, true, false, 0)

    private fun card(id: Long, initial: Long = 0L) = BankCard(
        id = id, name = "card$id", bankName = null, colorArgb = 0xFF000000,
        initialBalance = initial, sortOrder = 0,
    )

    private fun txn(id: Long, type: TransactionType, amount: Long, ts: Long, cardId: Long?) = Transaction(
        id = id, type = type, amount = amount, title = "t$id", categoryId = 1,
        timestamp = ts, note = null, createdAt = ts, updatedAt = ts, category = cat(1), cardId = cardId,
    )

    @Test
    fun cardBalance_initialPlusIncomeMinusExpense() {
        val c = card(1, initial = 1000)
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10, 1),
            txn(2, TransactionType.EXPENSE, 200, 20, 1),
        )
        assertEquals(1300L, CardCalculator.cardBalance(c, txns))
    }

    @Test
    fun cardBalance_ignoresOtherCardsAndUnassigned() {
        val c = card(1, initial = 500)
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10, 1),
            txn(2, TransactionType.EXPENSE, 200, 20, 2), // other card
            txn(3, TransactionType.EXPENSE, 300, 30, null), // unassigned
            txn(4, TransactionType.INCOME, 999, 40, null),
        )
        assertEquals(1000L, CardCalculator.cardBalance(c, txns))
    }

    @Test
    fun cardBalance_emptyIsInitial() {
        assertEquals(700L, CardCalculator.cardBalance(card(1, initial = 700), emptyList()))
    }

    @Test
    fun cardBalance_canGoNegative() {
        val c = card(1, initial = 100)
        val txns = listOf(txn(1, TransactionType.EXPENSE, 300, 10, 1))
        assertEquals(-200L, CardCalculator.cardBalance(c, txns))
    }

    @Test
    fun cardBalances_multipleCards() {
        val cards = listOf(card(1, initial = 100), card(2, initial = 0))
        val txns = listOf(
            txn(1, TransactionType.INCOME, 500, 10, 1),
            txn(2, TransactionType.EXPENSE, 200, 20, 2),
            txn(3, TransactionType.EXPENSE, 100, 30, null),
        )
        val result = CardCalculator.cardBalances(cards, txns)
        assertEquals(600L, result[1])
        assertEquals(-200L, result[2])
    }
}
