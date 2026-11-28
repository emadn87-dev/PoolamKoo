package com.poolamko.app.domain.logic

import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.Transaction

/** Per-card balance: card's own initial balance + its income − its expense.
 *  Unassigned transactions only count toward the global balance, never a card's. */
object CardCalculator {

    fun cardBalance(card: BankCard, transactions: List<Transaction>): Long =
        BalanceCalculator.currentBalance(
            card.initialBalance,
            transactions.filter { it.cardId == card.id },
        )

    fun cardBalances(cards: List<BankCard>, transactions: List<Transaction>): Map<Long, Long> =
        cards.associate { it.id to cardBalance(it, transactions) }
}
