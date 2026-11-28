package com.poolamko.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.poolamko.app.data.local.entity.BankCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BankCardDao {
    @Query("SELECT * FROM bank_cards ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<BankCardEntity>>

    @Query("SELECT * FROM bank_cards WHERE id = :id")
    suspend fun getById(id: Long): BankCardEntity?

    @Insert
    suspend fun insert(item: BankCardEntity): Long

    @Insert
    suspend fun insertAll(items: List<BankCardEntity>)

    @Update
    suspend fun update(item: BankCardEntity)

    @Delete
    suspend fun delete(item: BankCardEntity)

    @Query("DELETE FROM bank_cards")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM bank_cards")
    suspend fun count(): Int
}
