package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.GameDao
import com.example.data.local.MatchHistoryEntity
import com.example.data.local.SavedMatchEntity
import com.example.domain.model.GameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "neonpoly_prefs")

class GameRepository(
    private val context: Context,
    private val gameDao: GameDao
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val gameStateAdapter = moshi.adapter(GameState::class.java)

    private val keyAutoFollowCamera = booleanPreferencesKey("auto_follow_camera")
    private val keySoundEnabled = booleanPreferencesKey("sound_enabled")
    private val keyBgmEnabled = booleanPreferencesKey("bgm_enabled")

    val savedMatchSummary: Flow<SavedMatchEntity?> = gameDao.observeSavedMatch()
    val matchHistory: Flow<List<MatchHistoryEntity>> = gameDao.observeHistory()
    val autoFollowCamera: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyAutoFollowCamera] ?: true
    }
    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keySoundEnabled] ?: true
    }
    val bgmEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyBgmEnabled] ?: true
    }

    suspend fun setAutoFollowCamera(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyAutoFollowCamera] = enabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keySoundEnabled] = enabled
        }
    }

    suspend fun setBgmEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyBgmEnabled] = enabled
        }
    }

    suspend fun saveGameState(state: GameState) {
        val json = gameStateAdapter.toJson(state) ?: return
        val leader = state.players
            .filter { !it.isBankrupt }
            .maxByOrNull { state.calculateNetWorth(it) } ?: state.players.first()
        val entity = SavedMatchEntity(
            id = 1,
            matchId = state.matchId,
            modeLabel = state.config.mode.label,
            turnNumber = state.turnNumber,
            leaderName = leader.name,
            leaderNetWorth = state.calculateNetWorth(leader),
            stateJson = json,
            updatedAt = System.currentTimeMillis()
        )
        gameDao.saveMatch(entity)
    }

    suspend fun loadSavedGameState(): GameState? {
        val saved = gameDao.getSavedMatch() ?: return null
        return runCatching { gameStateAdapter.fromJson(saved.stateJson) }.getOrNull()
    }

    suspend fun clearSavedMatch() {
        gameDao.clearSavedMatch()
    }

    suspend fun recordMatchResult(state: GameState) {
        val winner = state.players.find { it.id == state.winnerId }
            ?: state.players.filter { !it.isBankrupt }.maxByOrNull { state.calculateNetWorth(it) }
            ?: state.players.first()

        gameDao.insertHistory(
            MatchHistoryEntity(
                matchId = state.matchId,
                winnerName = winner.name,
                winnerIsBot = winner.isBot,
                modeLabel = state.config.mode.label,
                winnerNetWorth = state.calculateNetWorth(winner),
                totalTurns = state.turnNumber,
                finishedAt = System.currentTimeMillis()
            )
        )
        gameDao.clearSavedMatch()
    }

    suspend fun clearHistory() {
        gameDao.clearHistory()
    }
}
