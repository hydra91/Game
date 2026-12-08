package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_match")
data class SavedMatchEntity(
    @PrimaryKey val id: Int = 1,
    val matchId: String,
    val modeLabel: String,
    val turnNumber: Int,
    val leaderName: String,
    val leaderNetWorth: Double,
    val stateJson: String,
    val updatedAt: Long
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: String,
    val winnerName: String,
    val winnerIsBot: Boolean,
    val modeLabel: String,
    val winnerNetWorth: Double,
    val totalTurns: Int,
    val finishedAt: Long
)
