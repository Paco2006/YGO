package com.duelscan.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ScannedCardDao {
    @Query("SELECT * FROM scanned_cards ORDER BY scannedAt DESC")
    fun observeAll(): Flow<List<ScannedCardEntity>>

    @Query("SELECT * FROM scanned_cards")
    suspend fun getAll(): List<ScannedCardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: ScannedCardEntity): Long

    @Update
    suspend fun update(card: ScannedCardEntity)

    @Delete
    suspend fun delete(card: ScannedCardEntity)

    @Query("DELETE FROM scanned_cards")
    suspend fun deleteAll()
}
