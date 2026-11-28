package com.poolamko.app.data.repository

import com.poolamko.app.data.local.entity.BankCardEntity
import com.poolamko.app.data.local.entity.CategoryEntity
import com.poolamko.app.data.local.entity.SettingsEntity
import com.poolamko.app.data.local.entity.TransactionEntity
import com.poolamko.app.data.local.entity.TransactionWithCategory
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.Transaction

fun CategoryEntity.toDomain() = Category(
    id = id, name = name, type = type, iconKey = iconKey, colorArgb = colorArgb,
    isDefault = isDefault, isFallback = isFallback, sortOrder = sortOrder,
)

fun Category.toEntity() = CategoryEntity(
    id = id, name = name, type = type, iconKey = iconKey, colorArgb = colorArgb,
    isDefault = isDefault, isFallback = isFallback, sortOrder = sortOrder,
)

fun BankCardEntity.toDomain() = BankCard(
    id = id, name = name, bankName = bankName, colorArgb = colorArgb,
    initialBalance = initialBalance, sortOrder = sortOrder,
)

fun BankCard.toEntity() = BankCardEntity(
    id = id, name = name, bankName = bankName, colorArgb = colorArgb,
    initialBalance = initialBalance, sortOrder = sortOrder,
)

fun TransactionWithCategory.toDomain() = Transaction(
    id = transaction.id,
    type = transaction.type,
    amount = transaction.amount,
    title = transaction.title,
    categoryId = transaction.categoryId,
    timestamp = transaction.timestamp,
    note = transaction.note,
    createdAt = transaction.createdAt,
    updatedAt = transaction.updatedAt,
    category = category.toDomain(),
    cardId = transaction.cardId,
    card = card?.toDomain(),
)

fun Transaction.toEntity() = TransactionEntity(
    id = id, type = type, amount = amount, title = title, categoryId = categoryId,
    timestamp = timestamp, note = note, createdAt = createdAt, updatedAt = updatedAt,
    cardId = cardId,
)

fun SettingsEntity.toDomain() = AppSettings(
    themeMode = themeMode, currencyUnit = currencyUnit,
    usePersianDigits = usePersianDigits, initialBalance = initialBalance,
)

fun AppSettings.toEntity() = SettingsEntity(
    id = 1, themeMode = themeMode, currencyUnit = currencyUnit,
    usePersianDigits = usePersianDigits, initialBalance = initialBalance,
)