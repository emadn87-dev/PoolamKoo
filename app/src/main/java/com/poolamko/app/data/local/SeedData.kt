package com.poolamko.app.data.local

import com.poolamko.app.data.local.entity.CategoryEntity
import com.poolamko.app.data.local.entity.SettingsEntity
import com.poolamko.app.domain.model.TransactionType

object SeedData {
    fun categories(): List<CategoryEntity> = listOf(
        // ---- Expense defaults (from spec) ----
        CategoryEntity(name = "سوپرمارکت و مواد غذایی", type = TransactionType.EXPENSE, iconKey = "cart", colorArgb = 0xFF0B6E4F, isDefault = true, sortOrder = 0),
        CategoryEntity(name = "رستوران و کافه", type = TransactionType.EXPENSE, iconKey = "restaurant", colorArgb = 0xFFE76F51, isDefault = true, sortOrder = 1),
        CategoryEntity(name = "تفریح و سرگرمی", type = TransactionType.EXPENSE, iconKey = "movie", colorArgb = 0xFF7B5EA7, isDefault = true, sortOrder = 2),
        CategoryEntity(name = "پوشاک", type = TransactionType.EXPENSE, iconKey = "shirt", colorArgb = 0xFFEF476F, isDefault = true, sortOrder = 3),
        CategoryEntity(name = "حمل‌ونقل", type = TransactionType.EXPENSE, iconKey = "car", colorArgb = 0xFF2D7FF9, isDefault = true, sortOrder = 4),
        CategoryEntity(name = "خرید شخصی", type = TransactionType.EXPENSE, iconKey = "bag", colorArgb = 0xFF118AB2, isDefault = true, sortOrder = 5),
        CategoryEntity(name = "قبض و خدمات", type = TransactionType.EXPENSE, iconKey = "receipt", colorArgb = 0xFFE09F1F, isDefault = true, sortOrder = 6),
        CategoryEntity(name = "سلامت و درمان", type = TransactionType.EXPENSE, iconKey = "health", colorArgb = 0xFF06A77D, isDefault = true, sortOrder = 7),
        CategoryEntity(name = "آموزش", type = TransactionType.EXPENSE, iconKey = "school", colorArgb = 0xFF3A86FF, isDefault = true, sortOrder = 8),
        CategoryEntity(name = "سفر", type = TransactionType.EXPENSE, iconKey = "flight", colorArgb = 0xFF9B5DE5, isDefault = true, sortOrder = 9),
        CategoryEntity(name = "سایر", type = TransactionType.EXPENSE, iconKey = "more", colorArgb = 0xFFEF8354, isDefault = true, isFallback = true, sortOrder = 10),
        // ---- Income defaults ----
        CategoryEntity(name = "حقوق", type = TransactionType.INCOME, iconKey = "wallet", colorArgb = 0xFF0B6E4F, isDefault = true, sortOrder = 0),
        CategoryEntity(name = "پاداش", type = TransactionType.INCOME, iconKey = "gift", colorArgb = 0xFFE09F1F, isDefault = true, sortOrder = 1),
        CategoryEntity(name = "درآمد متفرقه", type = TransactionType.INCOME, iconKey = "coins", colorArgb = 0xFF118AB2, isDefault = true, sortOrder = 2),
        CategoryEntity(name = "سایر درآمد", type = TransactionType.INCOME, iconKey = "more", colorArgb = 0xFF2D7FF9, isDefault = true, isFallback = true, sortOrder = 3),
    )

    fun settings(): SettingsEntity = SettingsEntity()
}