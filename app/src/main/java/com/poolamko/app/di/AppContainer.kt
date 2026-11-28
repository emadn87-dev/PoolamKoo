package com.poolamko.app.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.poolamko.app.data.backup.BackupManager
import com.poolamko.app.data.local.MIGRATION_1_2
import com.poolamko.app.data.local.PoolamDatabase
import com.poolamko.app.data.local.SeedData
import com.poolamko.app.data.repository.BankCardRepository
import com.poolamko.app.data.repository.CategoryRepository
import com.poolamko.app.data.repository.SettingsRepository
import com.poolamko.app.data.repository.TransactionRepository
import com.poolamko.app.ui.addedit.AddEditViewModel
import com.poolamko.app.ui.cards.CardsViewModel
import com.poolamko.app.ui.categories.CategoriesViewModel
import com.poolamko.app.ui.dashboard.DashboardViewModel
import com.poolamko.app.ui.history.HistoryViewModel
import com.poolamko.app.ui.reports.ReportsViewModel
import com.poolamko.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.runBlocking

class AppContainer(context: Context) {

    private val db: PoolamDatabase =
        Room.databaseBuilder(context, PoolamDatabase::class.java, "poolamko.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    val transactionRepository = TransactionRepository(db.transactionDao())
    val categoryRepository = CategoryRepository(db.categoryDao())
    val bankCardRepository = BankCardRepository(db.bankCardDao())
    val settingsRepository = SettingsRepository(db.settingsDao())
    val backupManager = BackupManager(context, db)

    init {
        runBlocking { seedIfNecessary() }
    }

    private suspend fun seedIfNecessary() {
        if (db.categoryDao().count() == 0) {
            db.categoryDao().insertAll(SeedData.categories())
        }
        if (db.settingsDao().get() == null) {
            db.settingsDao().upsert(SeedData.settings())
        }
    }

    val viewModelFactory: ViewModelProvider.Factory = viewModelFactory {
        initializer { DashboardViewModel(this@AppContainer) }
        initializer { HistoryViewModel(this@AppContainer) }
        initializer { ReportsViewModel(this@AppContainer) }
        initializer { CategoriesViewModel(this@AppContainer) }
        initializer { CardsViewModel(this@AppContainer) }
        initializer { SettingsViewModel(this@AppContainer) }
        initializer { AddEditViewModel(this@AppContainer, createSavedStateHandle()) }
    }
}