package com.example.domain.model

import com.squareup.moshi.JsonClass

enum class GameMode(val label: String) {
    SOLO_VS_AI("Solo vs AI Bot"),
    PASS_AND_PLAY("Pass & Play Lokal")
}

enum class BotPersonality(val label: String, val riskFactor: Double) {
    CONSERVATIVE("Konservatif", 0.45),
    AGGRESSIVE("Tycoon Agresif", 0.85),
    SPECULATOR("Spekulan Bursa", 0.72)
}

enum class MarketVolatility(val label: String, val multiplier: Double) {
    STABLE("Stabil", 0.65),
    DYNAMIC("Dinamis", 1.0),
    HYPER("Hiper-Volatil", 1.65)
}

enum class TokenShape(val label: String) {
    CYBER_DRONE("Cyber Drone"),
    HOLO_PRISM("Holo Prism"),
    QUANTUM_CUBE("Quantum Cube"),
    APEX_PYRAMID("Apex Pyramid")
}

enum class DistrictId(
    val displayName: String,
    val ticker: String,
    val companyName: String,
    val colorHex: Long
) {
    CYBER("Cyber Slums", "CYB", "CyberCore Infra", 0xFF00F0FF),
    BIO("Bio-Tech Park", "BIO", "Helix BioSystems", 0xFF00E676),
    QUANTUM("Quantum Hub", "QTM", "Qubit Photonics", 0xFFA855F7),
    ORBITAL("Orbital Docks", "ORB", "Orbital Logistics", 0xFF38BDF8),
    SOLAR("Solar Core", "SLR", "Helios Fusion", 0xFFFFB800),
    AETHER("Aether Citadel", "AET", "Aether Holdings", 0xFFFF2E93)
}

enum class TileKind {
    START_NEXUS,
    PROPERTY,
    STOCK_EXCHANGE,
    QUARANTINE,
    ORBIT_TELEPORT,
    DATA_TAX,
    MARKET_EVENT
}

enum class TurnPhase {
    PASS_HANDOFF,
    AWAITING_ROLL,
    ROLLING_DICE,
    MOVING_TOKEN,
    TILE_DECISION,
    GAME_OVER
}

@JsonClass(generateAdapter = true)
data class PlayerSlotConfig(
    val id: Int,
    val name: String,
    val isBot: Boolean,
    val botPersonality: BotPersonality = BotPersonality.AGGRESSIVE,
    val tokenShape: TokenShape,
    val colorHex: Long
)

@JsonClass(generateAdapter = true)
data class GameConfig(
    val mode: GameMode = GameMode.SOLO_VS_AI,
    val playerSlots: List<PlayerSlotConfig> = emptyList(),
    val startingNcr: Double = 2200.0,
    val startingAec: Double = 3.0,
    val volatility: MarketVolatility = MarketVolatility.DYNAMIC
)

@JsonClass(generateAdapter = true)
data class TileState(
    val index: Int,
    val name: String,
    val kind: TileKind,
    val district: DistrictId? = null,
    val gridX: Int,
    val gridZ: Int,
    val basePrice: Int = 0,
    val baseRent: Int = 0,
    val upgradeCost: Int = 0,
    val ownerId: Int? = null,
    val buildingLevel: Int = 0,
    val isMortgaged: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DistrictStock(
    val district: DistrictId,
    val ticker: String,
    val companyName: String,
    val currentPrice: Double,
    val previousPrice: Double,
    val basePrice: Double,
    val history: List<Double>,
    val demandBoost: Double = 0.0
) {
    val changePercent: Double
        get() = if (previousPrice <= 0.0) 0.0 else ((currentPrice - previousPrice) / previousPrice) * 100.0

    val indexMultiplier: Double
        get() = (currentPrice / basePrice).coerceIn(0.65, 1.85)
}

@JsonClass(generateAdapter = true)
data class ExchangeRateState(
    val aecToNcrRate: Double = 165.0,
    val previousRate: Double = 165.0,
    val history: List<Double> = listOf(165.0),
    val activeShockLabel: String? = null,
    val shockTicksRemaining: Int = 0
) {
    val changePercent: Double
        get() = if (previousRate <= 0.0) 0.0 else ((aecToNcrRate - previousRate) / previousRate) * 100.0
}

@JsonClass(generateAdapter = true)
data class PlayerState(
    val id: Int,
    val name: String,
    val isBot: Boolean,
    val botPersonality: BotPersonality,
    val tokenShape: TokenShape,
    val colorHex: Long,
    val position: Int = 0,
    val ncrBalance: Double,
    val aecBalance: Double,
    val shares: Map<String, Int> = emptyMap(),
    val quarantineTurns: Int = 0,
    val isBankrupt: Boolean = false,
    val totalDividendsEarned: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class MarketLogEntry(
    val id: Long,
    val timestampLabel: String,
    val message: String,
    val isPositive: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class GameState(
    val matchId: String,
    val config: GameConfig,
    val tiles: List<TileState>,
    val players: List<PlayerState>,
    val stocks: List<DistrictStock>,
    val exchangeRate: ExchangeRateState,
    val currentPlayerIndex: Int = 0,
    val turnNumber: Int = 1,
    val phase: TurnPhase = TurnPhase.AWAITING_ROLL,
    val diceOne: Int = 1,
    val diceTwo: Int = 1,
    val isDoubles: Boolean = false,
    val logs: List<MarketLogEntry> = emptyList(),
    val activePromptMessage: String? = null,
    val winnerId: Int? = null,
    val isPaused: Boolean = false,
    val lastUpdatedAt: Long = System.currentTimeMillis()
) {
    val currentPlayer: PlayerState
        get() = players.getOrElse(currentPlayerIndex) { players.first() }

    fun calculateNetWorth(player: PlayerState): Double {
        val aecValue = player.aecBalance * exchangeRate.aecToNcrRate
        val propertyValue = tiles.filter { it.ownerId == player.id }.sumOf { tile ->
            val baseVal = if (tile.isMortgaged) tile.basePrice * 0.5 else tile.basePrice.toDouble()
            val buildVal = tile.buildingLevel * tile.upgradeCost * 0.75
            baseVal + buildVal
        }
        val stockValue = player.shares.entries.sumOf { (districtKey, count) ->
            val stock = stocks.find { it.district.name == districtKey }
            (stock?.currentPrice ?: 0.0) * count
        }
        return player.ncrBalance + aecValue + propertyValue + stockValue
    }
}
