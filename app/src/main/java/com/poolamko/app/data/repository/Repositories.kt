package com.poolamko.app.data.repository

import com.poolamko.app.data.local.dao.BankCardDao
import com.poolamko.app.data.local.dao.CategoryDao
import com.poolamko.app.data.local.dao.SettingsDao
import com.poolamko.app.data.local.dao.TransactionDao
import com.poolamko.app.data.local.entity.BankCardEntity
import com.poolamko.app.data.local.entity.CategoryEntity
import com.poolamko.app.data.local.entity.TransactionEntity
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransactionRepository(private val dao: TransactionDao) {

    fun observeAll(): Flow<List<Transaction>> =
        dao.observeAllWithCategory().map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: Long): Transaction? = dao.getById(id)?.toDomain()

    suspend fun add(
        type: TransactionType,
        amount: Long,
        title: String,
        categoryId: Long,
        timestamp: Long,
        note: String?,
        cardId: Long? = null,
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insert(
            TransactionEntity(
                type = type, amount = amount, title = title, categoryId = categoryId,
                timestamp = timestamp, note = note, createdAt = now, updatedAt = now,
                cardId = cardId,
            )
        )
    }

    suspend fun update(transaction: Transaction) {
        dao.update(transaction.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun reinsert(transaction: Transaction) = dao.insert(transaction.toEntity())

    suspend fun reassignCategory(fromId: Long, toId: Long) = dao.reassignCategory(fromId, toId)

    suspend fun countByCategory(categoryId: Long): Int = dao.countByCategory(categoryId)

    suspend fun replaceAll(items: List<TransactionEntity>) {
        dao.deleteAll()
        if (items.isNotEmpty()) dao.insertAll(items)
    }
}

class CategoryRepository(private val dao: CategoryDao) {

    fun observeAll(): Flow<List<Category>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: Long): Category? = dao.getById(id)?.toDomain()

    suspend fun getFallback(type: TransactionType): Category? = dao.getFallback(type)?.toDomain()

    suspend fun add(name: String, type: TransactionType, iconKey: String, colorArgb: Long): Long =
        dao.insert(
            CategoryEntity(
                name = name, type = type, iconKey = iconKey, colorArgb = colorArgb,
                isDefault = false, sortOrder = 1000,
            )
        )

    suspend fun update(category: Category) = dao.update(category.toEntity())

    suspend fun delete(category: Category) = dao.delete(category.toEntity())

    suspend fun count(): Int = dao.count()

    suspend fun replaceAll(items: List<CategoryEntity>) {
        dao.deleteAll()
        if (items.isNotEmpty()) dao.insertAll(items)
    }
}

class BankCardRepository(private val dao: BankCardDao) {

    fun observeAll(): Flow<List<BankCard>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: Long): BankCard? = dao.getById(id)?.toDomain()

    suspend fun add(name: String, bankName: String?, colorArgb: Long, initialBalance: Long): Long =
        dao.insert(
            BankCardEntity(
                name = name, bankName = bankName, colorArgb = colorArgb,
                initialBalance = initialBalance, sortOrder = 1000,
            )
        )

    suspend fun update(card: BankCard) = dao.update(card.toEntity())

    suspend fun delete(card: BankCard) = dao.delete(card.toEntity())

    suspend fun count(): Int = dao.count()
}

class SettingsRepository(private val dao: SettingsDao) {

    fun observe(): Flow<AppSettings> =
        dao.observe().map { it?.toDomain() ?: AppSettings() }

    suspend fun get(): AppSettings = dao.get()?.toDomain() ?: AppSettings()

    suspend fun update(settings: AppSettings) = dao.upsert(settings.toEntity())
}