package com.poolamko.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.poolamko.app.data.local.dao.BankCardDao
import com.poolamko.app.data.local.dao.CategoryDao
import com.poolamko.app.data.local.dao.SettingsDao
import com.poolamko.app.data.local.dao.TransactionDao
import com.poolamko.app.data.local.entity.BankCardEntity
import com.poolamko.app.data.local.entity.CategoryEntity
import com.poolamko.app.data.local.entity.SettingsEntity
import com.poolamko.app.data.local.entity.TransactionEntity

@Database(
    entities = [TransactionEntity::class, CategoryEntity::class, BankCardEntity::class, SettingsEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PoolamDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun bankCardDao(): BankCardDao
    abstract fun settingsDao(): SettingsDao
}