package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM qr_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: HistoryEntity)

    @Query("DELETE FROM qr_history WHERE id NOT IN (SELECT id FROM qr_history ORDER BY timestamp DESC LIMIT 10)")
    suspend fun pruneOldHistory()

    @Query("DELETE FROM qr_history")
    suspend fun clearHistory()

    @Transaction
    suspend fun insertAndPrune(item: HistoryEntity) {
        insertHistory(item)
        pruneOldHistory()
    }
}
