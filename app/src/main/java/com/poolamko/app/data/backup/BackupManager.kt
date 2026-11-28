package com.poolamko.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.poolamko.app.data.local.PoolamDatabase
import com.poolamko.app.util.DateTimeUtils
import com.poolamko.app.util.JalaliDate
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

class BackupManager(
    private val context: Context,
    private val db: PoolamDatabase,
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun buildBackup(): BackupDto {
        val settings = db.settingsDao().get() ?: com.poolamko.app.data.local.SeedData.settings()
        val cards = db.bankCardDao().observeAll().first()
        val categories = db.categoryDao().observeAll().first()
        val transactions = db.transactionDao().observeAllWithCategory().first().map { it.transaction }
        return BackupDto(
            exportedAt = System.currentTimeMillis(),
            settings = settings.toDto(),
            cards = cards.map { it.toDto() },
            categories = categories.map { it.toDto() },
            transactions = transactions.map { it.toDto() },
        )
    }

    fun suggestedJsonName(): String =
        "poolamko-backup-${JalaliDate.today(DateTimeUtils.zone()).formatShort().replace('/', '-')}.json"

    fun suggestedCsvName(): String =
        "poolamko-transactions-${JalaliDate.today(DateTimeUtils.zone()).formatShort().replace('/', '-')}.csv"

    suspend fun exportJson(uri: Uri): Result<Unit> = runCatching {
        val backup = buildBackup()
        val text = json.encodeToString(BackupDto.serializer(), backup)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("مسیر خروجی قابل نوشتن نیست")
    }

    suspend fun exportCsv(uri: Uri): Result<Unit> = runCatching {
        val rows = db.transactionDao().observeAllWithCategory().first()
        val zone = DateTimeUtils.zone()
        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM for Excel Persian compatibility
        sb.append("id,type,amount,title,category,card,jalaliDate,timestamp,note\n")
        rows.forEach { row ->
            val t = row.transaction
            val date = JalaliDate.fromEpoch(t.timestamp, zone).formatShort()
            sb.append(t.id).append(',')
                .append(t.type.name).append(',')
                .append(t.amount).append(',')
                .append(csv(t.title)).append(',')
                .append(csv(row.category.name)).append(',')
                .append(csv(row.card?.name ?: "")).append(',')
                .append(date).append(',')
                .append(t.timestamp).append(',')
                .append(csv(t.note ?: "")).append('\n')
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        } ?: error("مسیر خروجی قابل نوشتن نیست")
    }

    suspend fun restore(uri: Uri): Result<Int> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use {
            it.readBytes().decodeToString()
        } ?: error("فایل پشتیبان قابل خواندن نیست")
        val dto = json.decodeFromString(BackupDto.serializer(), text)
        // v1 = backups from before bank cards existed (cards list empty, cardIds null)
        require(dto.schemaVersion in 1..2) { "نسخه‌ی فایل پشتیبان پشتیبانی نمی‌شود" }
        val cards = dto.cards.map { it.toEntity() }
        val categories = dto.categories.map { it.toEntity() }
        val transactions = dto.transactions.map { it.toEntity() }
        val categoryIds = categories.map { it.id }.toSet()
        require(transactions.all { it.categoryId in categoryIds }) {
            "فایل پشتیبان معتبر نیست: تراکنش با دسته‌بندی ناشناخته"
        }
        val cardIds = cards.map { it.id }.toSet()
        require(transactions.all { it.cardId == null || it.cardId in cardIds }) {
            "فایل پشتیبان معتبر نیست: تراکنش با کارت ناشناخته"
        }
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.categoryDao().deleteAll()
            db.bankCardDao().deleteAll()
            if (cards.isNotEmpty()) db.bankCardDao().insertAll(cards)
            db.categoryDao().insertAll(categories)
            if (transactions.isNotEmpty()) db.transactionDao().insertAll(transactions)
            db.settingsDao().upsert(dto.settings.toEntity())
        }
        transactions.size
    }

    private fun csv(value: String): String {
        val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuote) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }
}