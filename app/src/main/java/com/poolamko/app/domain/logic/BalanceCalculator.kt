package com.poolamko.app.domain.logic

import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.util.EpochRange

object BalanceCalculator {

    fun currentBalance(initialBalance: Long, transactions: List<Transaction>): Long =
        initialBalance + transactions.sumOf {
            if (it.type == TransactionType.INCOME) it.amount else -it.amount
        }

    fun sumByType(transactions: List<Transaction>, type: TransactionType): Long =
        transactions.filter { it.type == type }.sumOf { it.amount }

    fun sumInRange(transactions: List<Transaction>, type: TransactionType, range: EpochRange): Long =
        transactions.filter { it.type == type && it.timestamp in range }.sumOf { it.amount }

    fun monthNet(transactions: List<Transaction>, range: EpochRange): Long =
        sumInRange(transactions, TransactionType.INCOME, range) -
            sumInRange(transactions, TransactionType.EXPENSE, range)

    /** Balance considering only transactions strictly before [endExclusive]. */
    fun balanceBefore(initialBalance: Long, transactions: List<Transaction>, endExclusive: Long): Long =
        currentBalance(initialBalance, transactions.filter { it.timestamp < endExclusive })

    /** Running balance after each transaction, given an ascending-sorted list. */
    fun runningBalances(initialBalance: Long, ascending: List<Transaction>): List<Long> {
        var balance = initialBalance
        return ascending.map {
            balance += if (it.type == TransactionType.INCOME) it.amount else -it.amount
            balance
        }
    }
}