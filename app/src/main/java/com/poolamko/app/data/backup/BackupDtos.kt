package com.poolamko.app.data.backup

import com.poolamko.app.data.local.entity.BankCardEntity
import com.poolamko.app.data.local.entity.CategoryEntity
import com.poolamko.app.data.local.entity.SettingsEntity
import com.poolamko.app.data.local.entity.TransactionEntity
import com.poolamko.app.domain.model.ThemeMode
import com.poolamko.app.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
data class BackupDto(
    val schemaVersion: Int = 2,
    val appName: String = "پولم‌کو؟!",
    val exportedAt: Long = 0,
    val settings: SettingsDto = SettingsDto(),
    val cards: List<BankCardDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val transactions: List<TransactionDto> = emptyList(),
)

@Serializable
data class SettingsDto(
    val themeMode: String = ThemeMode.SYSTEM.name,
    val currencyUnit: String = "تومان",
    val usePersianDigits: Boolean = true,
    val initialBalance: Long = 0,
)

@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorArgb: Long,
    val isDefault: Boolean = false,
    val isFallback: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class BankCardDto(
    val id: Long,
    val name: String,
    val bankName: String? = null,
    val colorArgb: Long,
    val initialBalance: Long = 0,
    val sortOrder: Int = 1000,
)

@Serializable
data class TransactionDto(
    val id: Long,
    val type: String,
    val amount: Long,
    val title: String,
    val categoryId: Long,
    val timestamp: Long,
    val note: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val cardId: Long? = null,
)

fun BankCardEntity.toDto() = BankCardDto(id, name, bankName, colorArgb, initialBalance, sortOrder)
fun BankCardDto.toEntity() = BankCardEntity(id, name, bankName, colorArgb, initialBalance, sortOrder)

fun CategoryEntity.toDto() = CategoryDto(id, name, type.name, iconKey, colorArgb, isDefault, isFallback, sortOrder)
fun CategoryDto.toEntity() = CategoryEntity(id, name, TransactionType.valueOf(type), iconKey, colorArgb, isDefault, isFallback, sortOrder)

fun TransactionEntity.toDto() = TransactionDto(id, type.name, amount, title, categoryId, timestamp, note, createdAt, updatedAt, cardId)
fun TransactionDto.toEntity() = TransactionEntity(id, TransactionType.valueOf(type), amount, title, categoryId, timestamp, note, createdAt, updatedAt, cardId)

fun SettingsEntity.toDto() = SettingsDto(themeMode.name, currencyUnit, usePersianDigits, initialBalance)
fun SettingsDto.toEntity() = SettingsEntity(1, ThemeMode.valueOf(themeMode), currencyUnit, usePersianDigits, initialBalance)