package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM saved_match WHERE id = 1 LIMIT 1")
    fun observeSavedMatch(): Flow<SavedMatchEntity?>

    @Query("SELECT * FROM saved_match WHERE id = 1 LIMIT 1")
    suspend fun getSavedMatch(): SavedMatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMatch(entity: SavedMatchEntity)

    @Query("DELETE FROM saved_match")
    suspend fun clearSavedMatch()

    @Query("SELECT * FROM match_history ORDER BY winnerNetWorth DESC, finishedAt DESC LIMIT 50")
    fun observeHistory(): Flow<List<MatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: MatchHistoryEntity)

    @Query("DELETE FROM match_history")
    suspend fun clearHistory()
}
