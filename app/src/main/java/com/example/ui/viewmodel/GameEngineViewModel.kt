package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CyberBgmPlayer
import com.example.audio.CyberSoundEngine
import com.example.data.local.AppDatabase
import com.example.data.local.MatchHistoryEntity
import com.example.data.local.SavedMatchEntity
import com.example.data.repository.GameRepository
import com.example.domain.BoardCatalog
import com.example.domain.BotAiPlanner
import com.example.domain.RealTimeEconomyEngine
import com.example.domain.model.DistrictId
import com.example.domain.model.GameConfig
import com.example.domain.model.GameMode
import com.example.domain.model.GameState
import com.example.domain.model.PlayerState
import com.example.domain.model.TileKind
import com.example.domain.model.TileState
import com.example.domain.model.TurnPhase
import com.example.domain.round2
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

data class Camera3DState(
    val yawDeg: Float = 38f,
    val pitchDeg: Float = 44f,
    val zoom: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val isTopView: Boolean = false
)

data class DiceAnimState(
    val isRolling: Boolean = false,
    val spinProgress: Float = 0f
)

data class TokenHopState(
    val playerId: Int? = null,
    val fromTileIndex: Int = 0,
    val toTileIndex: Int = 0,
    val hopFraction: Float = 0f
)

data class BoardBurstFx(
    val id: Long,
    val tileIndex: Int,
    val colorHex: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

class GameEngineViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(
        context = application,
        gameDao = AppDatabase.getInstance(application).gameDao()
    )

    private val soundEngine = CyberSoundEngine()
    private val bgmPlayer = CyberBgmPlayer()

    @Volatile
    private var appInForeground: Boolean = true

    val savedMatchSummary: StateFlow<SavedMatchEntity?> = repository.savedMatchSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val matchHistory: StateFlow<List<MatchHistoryEntity>> = repository.matchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val autoFollowCamera: StateFlow<Boolean> = repository.autoFollowCamera
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val soundEnabled: StateFlow<Boolean> = repository.soundEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val bgmEnabled: StateFlow<Boolean> = repository.bgmEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    init {
        viewModelScope.launch {
            repository.soundEnabled.collect { enabled ->
                soundEngine.isEnabled = enabled
            }
        }
        viewModelScope.launch {
            repository.bgmEnabled.collect { enabled ->
                bgmPlayer.updateState(bgmEnabled = enabled, isForeground = appInForeground)
            }
        }
    }

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    private val _cameraState = MutableStateFlow(Camera3DState())
    val cameraState: StateFlow<Camera3DState> = _cameraState.asStateFlow()

    private val _selectedTileIndex = MutableStateFlow<Int?>(null)
    val selectedTileIndex: StateFlow<Int?> = _selectedTileIndex.asStateFlow()

    private val _diceAnim = MutableStateFlow(DiceAnimState())
    val diceAnim: StateFlow<DiceAnimState> = _diceAnim.asStateFlow()

    private val _tokenHop = MutableStateFlow(TokenHopState())
    val tokenHop: StateFlow<TokenHopState> = _tokenHop.asStateFlow()

    private val _burstFxList = MutableStateFlow<List<BoardBurstFx>>(emptyList())
    val burstFxList: StateFlow<List<BoardBurstFx>> = _burstFxList.asStateFlow()

    private var marketTickerJob: Job? = null
    private var turnActionJob: Job? = null

    private fun triggerBurstFx(tileIndex: Int, colorHex: Long) {
        val now = System.currentTimeMillis()
        val fresh = BoardBurstFx(id = System.nanoTime(), tileIndex = tileIndex, colorHex = colorHex, createdAtMs = now)
        _burstFxList.value = _burstFxList.value.filter { now - it.createdAtMs < 1700L } + fresh
    }

    fun startNewMatch(config: GameConfig) {
        stopActiveLoops()
        val initial = BoardCatalog.createNewGame(config)
        _gameState.value = initial
        _selectedTileIndex.value = null
        resetCamera()
        startMarketTicker()
        viewModelScope.launch { repository.saveGameState(initial) }
        scheduleBotIfNeeded()
    }

    fun resumeSavedMatch(onLoaded: () -> Unit) {
        viewModelScope.launch {
            val loaded = repository.loadSavedGameState()
            if (loaded != null) {
                stopActiveLoops()
                _gameState.value = loaded.copy(isPaused = false)
                _selectedTileIndex.value = null
                startMarketTicker()
                onLoaded()
                scheduleBotIfNeeded()
            }
        }
    }

    fun leaveArena() {
        val current = _gameState.value
        stopActiveLoops()
        if (current != null && current.phase != TurnPhase.GAME_OVER) {
            viewModelScope.launch { repository.saveGameState(current) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    private fun stopActiveLoops() {
        marketTickerJob?.cancel()
        turnActionJob?.cancel()
        _diceAnim.value = DiceAnimState()
        _tokenHop.value = TokenHopState()
    }

    private fun startMarketTicker() {
        marketTickerJob?.cancel()
        marketTickerJob = viewModelScope.launch {
            while (true) {
                delay(2500L)
                val current = _gameState.value ?: continue
                if (!current.isPaused && current.phase != TurnPhase.GAME_OVER) {
                    _gameState.value = RealTimeEconomyEngine.tickMarket(current)
                }
            }
        }
    }

    // --- Camera 3D Controls ---

    fun updateCameraOrbit(deltaYaw: Float, deltaPitch: Float, zoomFactor: Float) {
        val cur = _cameraState.value
        val nextPitch = (cur.pitchDeg + deltaPitch).coerceIn(24f, 84f)
        val nextYaw = (cur.yawDeg + deltaYaw) % 360f
        val nextZoom = (cur.zoom * zoomFactor).coerceIn(0.68f, 2.25f)
        _cameraState.value = cur.copy(
            yawDeg = nextYaw,
            pitchDeg = nextPitch,
            zoom = nextZoom,
            isTopView = nextPitch > 76f
        )
    }

    fun resetCamera() {
        _cameraState.value = Camera3DState(yawDeg = 38f, pitchDeg = 44f, zoom = 1.0f, isTopView = false)
    }

    fun toggleTopView() {
        val cur = _cameraState.value
        _cameraState.value = if (cur.isTopView) {
            cur.copy(pitchDeg = 44f, yawDeg = 38f, isTopView = false)
        } else {
            cur.copy(pitchDeg = 82f, yawDeg = 0f, isTopView = true)
        }
    }

    fun toggleAutoFollow() {
        viewModelScope.launch {
            repository.setAutoFollowCamera(!autoFollowCamera.value)
        }
    }

    fun toggleSound() {
        val next = !soundEnabled.value
        soundEngine.isEnabled = next
        if (next) soundEngine.playUiTap()
        viewModelScope.launch {
            repository.setSoundEnabled(next)
        }
    }

    fun toggleBgm() {
        val next = !bgmEnabled.value
        soundEngine.playUiTap()
        bgmPlayer.updateState(bgmEnabled = next, isForeground = appInForeground)
        viewModelScope.launch {
            repository.setBgmEnabled(next)
        }
    }

    fun onAppForegroundChanged(isForeground: Boolean) {
        appInForeground = isForeground
        bgmPlayer.updateState(bgmEnabled = bgmEnabled.value, isForeground = isForeground)
    }

    fun selectTile(index: Int?) {
        if (index != null) soundEngine.playUiTap()
        _selectedTileIndex.value = index
    }

    fun togglePause() {
        val cur = _gameState.value ?: return
        _gameState.value = cur.copy(isPaused = !cur.isPaused)
    }

    // --- Turn & Board Gameplay ---

    fun confirmPassHandoff() {
        val cur = _gameState.value ?: return
        if (cur.phase != TurnPhase.PASS_HANDOFF) return
        _gameState.value = cur.copy(phase = TurnPhase.AWAITING_ROLL, activePromptMessage = null)
    }

    fun rollDice() {
        val cur = _gameState.value ?: return
        if (cur.phase != TurnPhase.AWAITING_ROLL || cur.isPaused) return
        val activePlayer = cur.currentPlayer
        if (activePlayer.isBankrupt) {
            advanceTurn()
            return
        }

        turnActionJob?.cancel()
        turnActionJob = viewModelScope.launch {
            executeRollAndMove(activePlayer.id)
        }
    }

    private suspend fun executeRollAndMove(playerId: Int) {
        val d1 = Random.nextInt(1, 7)
        val d2 = Random.nextInt(1, 7)
        val isDoubles = d1 == d2

        val initial = _gameState.value ?: return
        _gameState.value = initial.copy(
            phase = TurnPhase.ROLLING_DICE,
            diceOne = d1,
            diceTwo = d2,
            isDoubles = isDoubles,
            activePromptMessage = null
        )

        // 3D tumbling dice animation
        val steps = 16
        for (i in 1..steps) {
            _diceAnim.value = DiceAnimState(isRolling = true, spinProgress = i / steps.toFloat())
            if (i % 4 == 1) soundEngine.playDiceClick()
            delay(36L)
        }
        _diceAnim.value = DiceAnimState(isRolling = false, spinProgress = 1f)

        val afterRollState = _gameState.value ?: return
        val player = afterRollState.players.find { it.id == playerId } ?: return

        // Handle Cyber Quarantine (jail)
        if (player.quarantineTurns > 0) {
            if (isDoubles) {
                val freed = afterRollState.players.map {
                    if (it.id == playerId) it.copy(quarantineTurns = 0) else it
                }
                _gameState.value = RealTimeEconomyEngine.appendLog(
                    afterRollState.copy(players = freed),
                    "${player.name} melempar angka kembar ($d1+$d2) & bebas dari Karantina Siber!",
                    isPositive = true
                )
            } else {
                val decremented = afterRollState.players.map {
                    if (it.id == playerId) it.copy(quarantineTurns = it.quarantineTurns - 1) else it
                }
                val s = RealTimeEconomyEngine.appendLog(
                    afterRollState.copy(
                        players = decremented,
                        phase = TurnPhase.TILE_DECISION,
                        activePromptMessage = "${player.name} masih dalam Karantina Siber (${player.quarantineTurns - 1} giliran tersisa)."
                    ),
                    "${player.name} melempar $d1+$d2 (tetap di Karantina Siber).",
                    isPositive = false
                )
                _gameState.value = s
                if (player.isBot) {
                    delay(900L)
                    endTurn()
                }
                return
            }
        }

        val totalSteps = d1 + d2
        val latestState = _gameState.value ?: return
        _gameState.value = latestState.copy(phase = TurnPhase.MOVING_TOKEN)

        var currentPos = latestState.players.find { it.id == playerId }?.position ?: 0
        var passedStart = false

        for (step in 1..totalSteps) {
            val nextPos = (currentPos + 1) % 24
            if (nextPos == 0) passedStart = true

            // Smooth hop arc between adjacent tiles
            soundEngine.playTokenHop()
            val hopSubSteps = 5
            for (h in 1..hopSubSteps) {
                _tokenHop.value = TokenHopState(
                    playerId = playerId,
                    fromTileIndex = currentPos,
                    toTileIndex = nextPos,
                    hopFraction = h / hopSubSteps.toFloat()
                )
                delay(24L)
            }
            currentPos = nextPos

            val curS = _gameState.value ?: return
            val updatedPlayers = curS.players.map {
                if (it.id == playerId) it.copy(position = currentPos) else it
            }
            _gameState.value = curS.copy(players = updatedPlayers)
            if (autoFollowCamera.value) {
                focusCameraOnTile(currentPos)
            }
        }
        _tokenHop.value = TokenHopState()

        var postMove = _gameState.value ?: return
        if (passedStart) {
            val playersWithBonus = postMove.players.map {
                if (it.id == playerId) {
                    it.copy(
                        ncrBalance = (it.ncrBalance + 250.0).round2(),
                        aecBalance = (it.aecBalance + 0.5).round2()
                    )
                } else it
            }
            postMove = RealTimeEconomyEngine.appendLog(
                postMove.copy(players = playersWithBonus),
                "${player.name} melewati Nexus Start (+₡ 250 & +⚡ 0.5 AEC)",
                isPositive = true
            )
        }

        val resolved = resolveLandingTile(postMove, playerId, currentPos)
        _gameState.value = resolved
        _selectedTileIndex.value = currentPos

        // Auto-resolve bot decisions or finish
        val postPlayer = resolved.players.find { it.id == playerId }
        if (postPlayer != null && postPlayer.isBot && resolved.phase != TurnPhase.GAME_OVER) {
            delay(850L)
            runBotDecisions(playerId)
        } else {
            viewModelScope.launch { repository.saveGameState(resolved) }
        }
    }

    private fun focusCameraOnTile(tileIndex: Int) {
        val targetYaw = when {
            tileIndex in 0..6 -> 32f
            tileIndex in 7..12 -> 122f
            tileIndex in 13..18 -> 212f
            else -> 302f
        }
        val cur = _cameraState.value
        if (!cur.isTopView) {
            _cameraState.value = cur.copy(yawDeg = targetYaw)
        }
    }

    private fun resolveLandingTile(state: GameState, playerId: Int, tileIndex: Int): GameState {
        val player = state.players.find { it.id == playerId } ?: return state
        val tile = state.tiles.find { it.index == tileIndex } ?: return state
        var next = state.copy(phase = TurnPhase.TILE_DECISION)

        when (tile.kind) {
            TileKind.START_NEXUS -> {
                val bonusPlayers = next.players.map {
                    if (it.id == playerId) it.copy(ncrBalance = (it.ncrBalance + 100.0).round2()) else it
                }
                triggerBurstFx(tileIndex, 0xFF00E676)
                soundEngine.playPositiveBonus()
                next = RealTimeEconomyEngine.appendLog(
                    next.copy(
                        players = bonusPlayers,
                        activePromptMessage = "Tiba tepat di Nexus Start! Bonus ekstra +₡ 100."
                    ),
                    "${player.name} mendarat di Nexus Start (+₡ 100).",
                    isPositive = true
                )
            }

            TileKind.PROPERTY -> {
                val ownerId = tile.ownerId
                if (ownerId == null) {
                    next = RealTimeEconomyEngine.appendLog(
                        next.copy(activePromptMessage = "${tile.name} tersedia seharga ₡ ${tile.basePrice}!"),
                        "${player.name} mendarat di ${tile.name} (tersedia ₡ ${tile.basePrice})."
                    )
                } else if (ownerId == playerId) {
                    next = next.copy(
                        activePromptMessage = "Properti milik Anda (${tile.name}). Anda dapat meningkatkan Menara 3D!"
                    )
                } else if (!tile.isMortgaged) {
                    val rent = RealTimeEconomyEngine.calculateRent(tile, next)
                    val owner = next.players.find { it.id == ownerId }
                    val paidPlayers = next.players.map { p ->
                        when (p.id) {
                            playerId -> p.copy(ncrBalance = (p.ncrBalance - rent).round2())
                            ownerId -> p.copy(ncrBalance = (p.ncrBalance + rent).round2())
                            else -> p
                        }
                    }
                    next = RealTimeEconomyEngine.appendLog(
                        next.copy(
                            players = paidPlayers,
                            activePromptMessage = "${player.name} membayar sewa ₡ ${rent.toInt()} ke ${owner?.name ?: "Pemilik"}."
                        ),
                        "${player.name} membayar sewa ₡ ${rent.toInt()} di ${tile.name}.",
                        isPositive = false
                    )
                    tile.district?.let { district ->
                        next = RealTimeEconomyEngine.distributeDistrictDividends(next, district, rent)
                    }
                    triggerBurstFx(tileIndex, owner?.colorHex ?: 0xFFFF2E93)
                    soundEngine.playPenaltyAlert()
                } else {
                    next = next.copy(activePromptMessage = "${tile.name} sedang dihipotek — bebas biaya sewa.")
                }
            }

            TileKind.STOCK_EXCHANGE -> {
                val divBonus = 140.0
                val updatedPlayers = next.players.map {
                    if (it.id == playerId) it.copy(ncrBalance = (it.ncrBalance + divBonus).round2()) else it
                }
                triggerBurstFx(tileIndex, 0xFFFFB800)
                soundEngine.playPositiveBonus()
                next = RealTimeEconomyEngine.appendLog(
                    next.copy(
                        players = updatedPlayers,
                        activePromptMessage = "Selamat datang di Bursa Pusat! Klaim bonus likuiditas +₡ 140."
                    ),
                    "${player.name} mengunjungi Bursa Pusat (+₡ 140).",
                    isPositive = true
                )
            }

            TileKind.QUARANTINE -> {
                val jailedPlayers = next.players.map {
                    if (it.id == playerId) it.copy(quarantineTurns = 2) else it
                }
                soundEngine.playPenaltyAlert()
                next = RealTimeEconomyEngine.appendLog(
                    next.copy(
                        players = jailedPlayers,
                        activePromptMessage = "${player.name} masuk Karantina Siber (2 giliran atau lempar kembar)."
                    ),
                    "${player.name} ditahan di Karantina Siber!",
                    isPositive = false
                )
            }

            TileKind.ORBIT_TELEPORT -> {
                val targetIndex = (tileIndex + 6) % 24
                val movedPlayers = next.players.map {
                    if (it.id == playerId) {
                        it.copy(
                            position = targetIndex,
                            aecBalance = (it.aecBalance + 0.4).round2()
                        )
                    } else it
                }
                soundEngine.playPositiveBonus()
                next = RealTimeEconomyEngine.appendLog(
                    next.copy(
                        players = movedPlayers,
                        activePromptMessage = "Teleport Orbit memindahkan ${player.name} ke ${next.tiles[targetIndex].name} (+⚡ 0.4 AEC)!"
                    ),
                    "${player.name} melakukan Teleport Orbit (+⚡ 0.4 AEC).",
                    isPositive = true
                )
            }

            TileKind.DATA_TAX -> {
                val taxAmount = (player.ncrBalance * 0.08).coerceIn(75.0, 260.0).round2()
                val taxedPlayers = next.players.map {
                    if (it.id == playerId) it.copy(ncrBalance = (it.ncrBalance - taxAmount).round2()) else it
                }
                soundEngine.playPenaltyAlert()
                next = RealTimeEconomyEngine.appendLog(
                    next.copy(
                        players = taxedPlayers,
                        activePromptMessage = "${tile.name}: ${player.name} membayar pajak kota ₡ ${taxAmount.toInt()}."
                    ),
                    "${player.name} membayar ${tile.name} sebesar ₡ ${taxAmount.toInt()}.",
                    isPositive = false
                )
            }

            TileKind.MARKET_EVENT -> {
                triggerBurstFx(tileIndex, 0xFFFF2E93)
                soundEngine.playMarketTrade()
                next = RealTimeEconomyEngine.triggerMarketEvent(next, player)
            }
        }

        return checkBankruptcyAndWinner(next, playerId)
    }

    private fun checkBankruptcyAndWinner(state: GameState, affectedPlayerId: Int): GameState {
        val player = state.players.find { it.id == affectedPlayerId } ?: return state
        if (player.ncrBalance >= 0.0) return state

        // Auto-liquidate AEC if player is negative in NCR
        var current = state
        if (player.aecBalance > 0.0) {
            current = RealTimeEconomyEngine.convertAecToNcr(current, affectedPlayerId, player.aecBalance)
        }
        val afterAec = current.players.find { it.id == affectedPlayerId } ?: return current
        if (afterAec.ncrBalance >= 0.0) return current

        // Mark player bankrupt and release properties
        val updatedPlayers = current.players.map {
            if (it.id == affectedPlayerId) it.copy(isBankrupt = true, ncrBalance = 0.0) else it
        }
        val releasedTiles = current.tiles.map {
            if (it.ownerId == affectedPlayerId) it.copy(ownerId = null, buildingLevel = 0, isMortgaged = false) else it
        }
        var result = RealTimeEconomyEngine.appendLog(
            current.copy(players = updatedPlayers, tiles = releasedTiles),
            "${player.name} dinyatakan BANGKRUT! Semua propertinya dilepas ke pasar.",
            isPositive = false
        )

        val activePlayers = result.players.filter { !it.isBankrupt }
        if (activePlayers.size <= 1) {
            val winner = activePlayers.firstOrNull()
            result = result.copy(
                phase = TurnPhase.GAME_OVER,
                winnerId = winner?.id,
                activePromptMessage = "${winner?.name ?: "Taipan"} menguasai Metropolis NeonPoly!"
            )
            soundEngine.playVictoryFanfare()
            viewModelScope.launch { repository.recordMatchResult(result) }
        }
        return result
    }

    // --- Property & Market Player Actions ---

    fun buyProperty(tileIndex: Int) {
        val cur = _gameState.value ?: return
        val player = cur.currentPlayer
        val tile = cur.tiles.find { it.index == tileIndex } ?: return
        if (tile.kind != TileKind.PROPERTY || tile.ownerId != null) return
        if (player.ncrBalance < tile.basePrice) return

        val updatedPlayers = cur.players.map {
            if (it.id == player.id) it.copy(ncrBalance = (it.ncrBalance - tile.basePrice).round2()) else it
        }
        val updatedTiles = cur.tiles.map {
            if (it.index == tileIndex) it.copy(ownerId = player.id, buildingLevel = 1) else it
        }
        val updatedStocks = cur.stocks.map { stock ->
            if (stock.district == tile.district) stock.copy(demandBoost = stock.demandBoost + 2.5) else stock
        }
        val next = RealTimeEconomyEngine.appendLog(
            cur.copy(
                players = updatedPlayers,
                tiles = updatedTiles,
                stocks = updatedStocks,
                activePromptMessage = "${player.name} mengakuisisi ${tile.name} & mendirikan Outpost 3D!"
            ),
            "${player.name} membeli ${tile.name} (₡ ${tile.basePrice})",
            isPositive = true
        )
        _gameState.value = next
        triggerBurstFx(tileIndex, player.colorHex)
        soundEngine.playBuildSuccess()
        viewModelScope.launch { repository.saveGameState(next) }
    }

    fun upgradeTile(tileIndex: Int) {
        val cur = _gameState.value ?: return
        val player = cur.currentPlayer
        val tile = cur.tiles.find { it.index == tileIndex } ?: return
        if (tile.ownerId != player.id || tile.isMortgaged || tile.buildingLevel >= 4) return
        if (player.ncrBalance < tile.upgradeCost) return

        val nextLevel = tile.buildingLevel + 1
        val levelLabel = when (nextLevel) {
            1 -> "Outpost"
            2 -> "Holo-Plaza"
            3 -> "Mega-Tower"
            else -> "Hyper-Spire"
        }

        val updatedPlayers = cur.players.map {
            if (it.id == player.id) it.copy(ncrBalance = (it.ncrBalance - tile.upgradeCost).round2()) else it
        }
        val updatedTiles = cur.tiles.map {
            if (it.index == tileIndex) it.copy(buildingLevel = nextLevel) else it
        }
        val updatedStocks = cur.stocks.map { stock ->
            if (stock.district == tile.district) stock.copy(demandBoost = stock.demandBoost + 4.0) else stock
        }
        val next = RealTimeEconomyEngine.appendLog(
            cur.copy(
                players = updatedPlayers,
                tiles = updatedTiles,
                stocks = updatedStocks,
                activePromptMessage = "${tile.name} ditingkatkan ke $levelLabel (Lv.$nextLevel)!"
            ),
            "${player.name} membangun $levelLabel di ${tile.name}",
            isPositive = true
        )
        _gameState.value = next
        triggerBurstFx(tileIndex, tile.district?.colorHex ?: player.colorHex)
        soundEngine.playBuildSuccess()
        viewModelScope.launch { repository.saveGameState(next) }
    }

    fun toggleMortgage(tileIndex: Int) {
        val cur = _gameState.value ?: return
        val player = cur.currentPlayer
        val tile = cur.tiles.find { it.index == tileIndex } ?: return
        if (tile.ownerId != player.id) return

        val mortgageValue = (tile.basePrice * 0.55).round2()
        val redeemCost = (tile.basePrice * 0.62).round2()

        val next = if (!tile.isMortgaged) {
            val updatedPlayers = cur.players.map {
                if (it.id == player.id) it.copy(ncrBalance = (it.ncrBalance + mortgageValue).round2()) else it
            }
            val updatedTiles = cur.tiles.map {
                if (it.index == tileIndex) it.copy(isMortgaged = true) else it
            }
            RealTimeEconomyEngine.appendLog(
                cur.copy(players = updatedPlayers, tiles = updatedTiles),
                "${player.name} menghipotekkan ${tile.name} (+₡ ${mortgageValue.toInt()})",
                isPositive = null
            )
        } else {
            if (player.ncrBalance < redeemCost) return
            val updatedPlayers = cur.players.map {
                if (it.id == player.id) it.copy(ncrBalance = (it.ncrBalance - redeemCost).round2()) else it
            }
            val updatedTiles = cur.tiles.map {
                if (it.index == tileIndex) it.copy(isMortgaged = false) else it
            }
            RealTimeEconomyEngine.appendLog(
                cur.copy(players = updatedPlayers, tiles = updatedTiles),
                "${player.name} menebus hipotek ${tile.name} (-₡ ${redeemCost.toInt()})",
                isPositive = true
            )
        }
        _gameState.value = next
    }

    fun buyShares(district: DistrictId, qty: Int) {
        val cur = _gameState.value ?: return
        val active = cur.currentPlayer
        if (active.isBot) return
        soundEngine.playMarketTrade()
        _gameState.value = RealTimeEconomyEngine.buyShares(cur, active.id, district, qty)
    }

    fun sellShares(district: DistrictId, qty: Int) {
        val cur = _gameState.value ?: return
        val active = cur.currentPlayer
        if (active.isBot) return
        soundEngine.playMarketTrade()
        _gameState.value = RealTimeEconomyEngine.sellShares(cur, active.id, district, qty)
    }

    fun convertNcrToAec(aecAmount: Double) {
        val cur = _gameState.value ?: return
        val active = cur.currentPlayer
        if (active.isBot) return
        soundEngine.playMarketTrade()
        _gameState.value = RealTimeEconomyEngine.convertNcrToAec(cur, active.id, aecAmount)
    }

    fun convertAecToNcr(aecAmount: Double) {
        val cur = _gameState.value ?: return
        val active = cur.currentPlayer
        if (active.isBot) return
        soundEngine.playMarketTrade()
        _gameState.value = RealTimeEconomyEngine.convertAecToNcr(cur, active.id, aecAmount)
    }

    fun endTurn() {
        val cur = _gameState.value ?: return
        if (cur.phase == TurnPhase.GAME_OVER) return

        // If player rolled doubles and isn't in quarantine, grant bonus roll!
        val currentP = cur.currentPlayer
        if (cur.isDoubles && currentP.quarantineTurns == 0 && !currentP.isBankrupt) {
            val bonusRollState = RealTimeEconomyEngine.appendLog(
                cur.copy(
                    phase = TurnPhase.AWAITING_ROLL,
                    isDoubles = false,
                    activePromptMessage = "Dadu Kembar! ${currentP.name} mendapat giliran lempar bonus."
                ),
                "${currentP.name} mendapat lemparan bonus (Dadu Kembar)!",
                isPositive = true
            )
            _gameState.value = bonusRollState
            scheduleBotIfNeeded()
            return
        }

        advanceTurn()
    }

    private fun advanceTurn() {
        val cur = _gameState.value ?: return
        if (cur.phase == TurnPhase.GAME_OVER) return

        val totalPlayers = cur.players.size
        var nextIndex = (cur.currentPlayerIndex + 1) % totalPlayers
        var guard = 0
        while (cur.players[nextIndex].isBankrupt && guard < totalPlayers) {
            nextIndex = (nextIndex + 1) % totalPlayers
            guard++
        }
        val wrapped = nextIndex <= cur.currentPlayerIndex
        val nextTurn = if (wrapped) cur.turnNumber + 1 else cur.turnNumber
        val nextPlayer = cur.players[nextIndex]

        val nextPhase = if (cur.config.mode == GameMode.PASS_AND_PLAY && !nextPlayer.isBot) {
            TurnPhase.PASS_HANDOFF
        } else {
            TurnPhase.AWAITING_ROLL
        }

        val updated = cur.copy(
            currentPlayerIndex = nextIndex,
            turnNumber = nextTurn,
            phase = nextPhase,
            isDoubles = false,
            activePromptMessage = null
        )
        _gameState.value = updated
        _selectedTileIndex.value = null
        if (autoFollowCamera.value) {
            focusCameraOnTile(nextPlayer.position)
        }
        viewModelScope.launch { repository.saveGameState(updated) }
        scheduleBotIfNeeded()
    }

    fun finishMatchNowByNetWorth() {
        val cur = _gameState.value ?: return
        val winner = cur.players
            .filter { !it.isBankrupt }
            .maxByOrNull { cur.calculateNetWorth(it) } ?: cur.players.first()
        val finished = cur.copy(
            phase = TurnPhase.GAME_OVER,
            winnerId = winner.id,
            activePromptMessage = "${winner.name} menang berdasarkan Net Worth tertinggi!"
        )
        _gameState.value = finished
        soundEngine.playVictoryFanfare()
        stopActiveLoops()
        viewModelScope.launch { repository.recordMatchResult(finished) }
    }

    private fun scheduleBotIfNeeded() {
        val cur = _gameState.value ?: return
        val active = cur.currentPlayer
        if (!active.isBot || cur.phase != TurnPhase.AWAITING_ROLL || cur.isPaused) return

        turnActionJob?.cancel()
        turnActionJob = viewModelScope.launch {
            delay(750L)
            val fresh = _gameState.value ?: return@launch
            if (fresh.currentPlayer.isBot && fresh.phase == TurnPhase.AWAITING_ROLL && !fresh.isPaused) {
                executeRollAndMove(fresh.currentPlayer.id)
            }
        }
    }

    private suspend fun runBotDecisions(botId: Int) {
        val cur = _gameState.value ?: return
        val bot = cur.players.find { it.id == botId } ?: return
        val landedTile = cur.tiles.find { it.index == bot.position }

        if (landedTile != null && BotAiPlanner.shouldBuyProperty(bot, landedTile)) {
            buyProperty(landedTile.index)
            delay(650L)
        }

        val stateAfterBuy = _gameState.value ?: return
        val updatedBot = stateAfterBuy.players.find { it.id == botId } ?: return
        val upgradeCandidate = BotAiPlanner.chooseUpgradeTile(updatedBot, stateAfterBuy)
        if (upgradeCandidate != null) {
            upgradeTile(upgradeCandidate.index)
            delay(600L)
        }

        val stateBeforeMarket = _gameState.value ?: return
        val latestBot = stateBeforeMarket.players.find { it.id == botId } ?: return
        _gameState.value = BotAiPlanner.performBotMarketAction(latestBot, stateBeforeMarket)

        delay(700L)
        endTurn()
    }

    override fun onCleared() {
        super.onCleared()
        bgmPlayer.release()
    }
}
