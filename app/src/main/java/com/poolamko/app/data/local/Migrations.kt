package com.poolamko.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// v1→v2: bank_cards table + nullable transactions.cardId (FK ON DELETE SET NULL).
// SQLite cannot ALTER TABLE to add a FK constraint, so transactions is
// recreated and copied (per docs/ARCHITECTURE.md migration procedure).
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS bank_cards (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "name TEXT NOT NULL, " +
                "bankName TEXT, " +
                "colorArgb INTEGER NOT NULL, " +
                "initialBalance INTEGER NOT NULL, " +
                "sortOrder INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS transactions_new (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "type TEXT NOT NULL, " +
                "amount INTEGER NOT NULL, " +
                "title TEXT NOT NULL, " +
                "categoryId INTEGER NOT NULL, " +
                "timestamp INTEGER NOT NULL, " +
                "note TEXT, " +
                "createdAt INTEGER NOT NULL, " +
                "updatedAt INTEGER NOT NULL, " +
                "cardId INTEGER, " +
                "FOREIGN KEY(categoryId) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT, " +
                "FOREIGN KEY(cardId) REFERENCES bank_cards(id) ON UPDATE NO ACTION ON DELETE SET NULL)",
        )
        db.execSQL(
            "INSERT INTO transactions_new " +
                "(id, type, amount, title, categoryId, timestamp, note, createdAt, updatedAt, cardId) " +
                "SELECT id, type, amount, title, categoryId, timestamp, note, createdAt, updatedAt, NULL " +
                "FROM transactions",
        )
        db.execSQL("DROP TABLE transactions")
        db.execSQL("ALTER TABLE transactions_new RENAME TO transactions")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_categoryId ON transactions(categoryId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_timestamp ON transactions(timestamp)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_cardId ON transactions(cardId)")
    }
}
