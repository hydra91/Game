package com.example.domain

import com.example.domain.model.BotPersonality
import com.example.domain.model.DistrictId
import com.example.domain.model.DistrictStock
import com.example.domain.model.ExchangeRateState
import com.example.domain.model.GameConfig
import com.example.domain.model.GameMode
import com.example.domain.model.GameState
import com.example.domain.model.MarketLogEntry
import com.example.domain.model.PlayerSlotConfig
import com.example.domain.model.PlayerState
import com.example.domain.model.TileKind
import com.example.domain.model.TileState
import com.example.domain.model.TokenShape
import com.example.domain.model.TurnPhase
import java.util.UUID

object BoardCatalog {

    val playerAccentColors = listOf(
        0xFF00F0FF, // Electric Cyan
        0xFFFF2E93, // Hyper Magenta
        0xFF00E676, // Emerald Surge
        0xFFFFB800  // Solar Amber
    )

    fun defaultSlotsForMode(mode: GameMode, count: Int = 3): List<PlayerSlotConfig> {
        val shapes = TokenShape.entries
        return (0 until count.coerceIn(2, 4)).map { idx ->
            val isHuman = when (mode) {
                GameMode.SOLO_VS_AI -> idx == 0
                GameMode.PASS_AND_PLAY -> true
            }
            val botPersonality = when (idx) {
                1 -> BotPersonality.AGGRESSIVE
                2 -> BotPersonality.SPECULATOR
                else -> BotPersonality.CONSERVATIVE
            }
            val defaultName = if (isHuman) "Taipan ${idx + 1}" else when (idx) {
                1 -> "Vortex AI"
                2 -> "Apex Quant"
                else -> "Nova Bot"
            }
            PlayerSlotConfig(
                id = idx,
                name = defaultName,
                isBot = !isHuman,
                botPersonality = botPersonality,
                tokenShape = shapes[idx % shapes.size],
                colorHex = playerAccentColors[idx % playerAccentColors.size]
            )
        }
    }

    fun createInitialTiles(): List<TileState> = listOf(
        // Bottom edge (z = 6, x = 6 down to 0)
        TileState(0, "Nexus Start", TileKind.START_NEXUS, null, 6, 6),
        TileState(1, "Sub-Grid 09", TileKind.PROPERTY, DistrictId.CYBER, 5, 6, 120, 28, 80),
        TileState(2, "Neon Alley", TileKind.PROPERTY, DistrictId.CYBER, 4, 6, 140, 32, 90),
        TileState(3, "Pajak Data", TileKind.DATA_TAX, null, 3, 6),
        TileState(4, "Synth Lab", TileKind.PROPERTY, DistrictId.BIO, 2, 6, 180, 42, 110),
        TileState(5, "Helix Spire", TileKind.PROPERTY, DistrictId.BIO, 1, 6, 200, 48, 120),
        TileState(6, "Karantina Siber", TileKind.QUARANTINE, null, 0, 6),

        // Left edge (x = 0, z = 5 down to 0)
        TileState(7, "Qubit Node", TileKind.PROPERTY, DistrictId.QUANTUM, 0, 5, 240, 58, 140),
        TileState(8, "Sinyal Pasar", TileKind.MARKET_EVENT, null, 0, 4),
        TileState(9, "Photon Gate", TileKind.PROPERTY, DistrictId.QUANTUM, 0, 3, 260, 64, 150),
        TileState(10, "Hyper Core", TileKind.PROPERTY, DistrictId.QUANTUM, 0, 2, 280, 70, 160),
        TileState(11, "Dock Alpha", TileKind.PROPERTY, DistrictId.ORBITAL, 0, 1, 300, 76, 180),
        TileState(12, "Bursa Pusat", TileKind.STOCK_EXCHANGE, null, 0, 0),

        // Top edge (z = 0, x = 1 to 6)
        TileState(13, "Cargo Nexus", TileKind.PROPERTY, DistrictId.ORBITAL, 1, 0, 320, 82, 190),
        TileState(14, "Orbit Pier", TileKind.PROPERTY, DistrictId.ORBITAL, 2, 0, 340, 88, 200),
        TileState(15, "Sinyal Pasar", TileKind.MARKET_EVENT, null, 3, 0),
        TileState(16, "Helios Array", TileKind.PROPERTY, DistrictId.SOLAR, 4, 0, 380, 98, 220),
        TileState(17, "Fusion Vault", TileKind.PROPERTY, DistrictId.SOLAR, 5, 0, 400, 106, 240),
        TileState(18, "Teleport Orbit", TileKind.ORBIT_TELEPORT, null, 6, 0),

        // Right edge (x = 6, z = 1 to 5)
        TileState(19, "Plasma Grid", TileKind.PROPERTY, DistrictId.SOLAR, 6, 1, 420, 114, 250),
        TileState(20, "Pajak Energi", TileKind.DATA_TAX, null, 6, 2),
        TileState(21, "Aether Spire", TileKind.PROPERTY, DistrictId.AETHER, 6, 3, 480, 132, 280),
        TileState(22, "Crown Plaza", TileKind.PROPERTY, DistrictId.AETHER, 6, 4, 520, 148, 300),
        TileState(23, "Citadel Apex", TileKind.PROPERTY, DistrictId.AETHER, 6, 5, 580, 170, 340)
    )

    fun createInitialStocks(): List<DistrictStock> {
        val basePrices = mapOf(
            DistrictId.CYBER to 45.0,
            DistrictId.BIO to 62.0,
            DistrictId.QUANTUM to 84.0,
            DistrictId.ORBITAL to 98.0,
            DistrictId.SOLAR to 118.0,
            DistrictId.AETHER to 145.0
        )
        return DistrictId.entries.map { district ->
            val base = basePrices[district] ?: 60.0
            val seedHistory = List(16) { i ->
                (base * (0.94 + ((i * 7 + district.ordinal * 3) % 13) * 0.01)).round2()
            }
            DistrictStock(
                district = district,
                ticker = district.ticker,
                companyName = district.companyName,
                currentPrice = seedHistory.last(),
                previousPrice = seedHistory[seedHistory.size - 2],
                basePrice = base,
                history = seedHistory,
                demandBoost = 0.0
            )
        }
    }

    fun createInitialExchangeRate(): ExchangeRateState {
        val seed = listOf(158.0, 160.5, 162.0, 159.4, 163.2, 166.8, 164.1, 165.0)
        return ExchangeRateState(
            aecToNcrRate = seed.last(),
            previousRate = seed[seed.size - 2],
            history = seed
        )
    }

    fun createNewGame(config: GameConfig): GameState {
        val slots = config.playerSlots.ifEmpty { defaultSlotsForMode(config.mode, 3) }
        val players = slots.map { slot ->
            PlayerState(
                id = slot.id,
                name = slot.name,
                isBot = slot.isBot,
                botPersonality = slot.botPersonality,
                tokenShape = slot.tokenShape,
                colorHex = slot.colorHex,
                position = 0,
                ncrBalance = config.startingNcr,
                aecBalance = config.startingAec
            )
        }
        val initialPhase = if (config.mode == GameMode.PASS_AND_PLAY && !players.first().isBot) {
            TurnPhase.PASS_HANDOFF
        } else {
            TurnPhase.AWAITING_ROLL
        }
        return GameState(
            matchId = UUID.randomUUID().toString(),
            config = config.copy(playerSlots = slots),
            tiles = createInitialTiles(),
            players = players,
            stocks = createInitialStocks(),
            exchangeRate = createInitialExchangeRate(),
            currentPlayerIndex = 0,
            turnNumber = 1,
            phase = initialPhase,
            logs = listOf(
                MarketLogEntry(
                    id = System.currentTimeMillis(),
                    timestampLabel = "G1",
                    message = "Bursa Metropolis dibuka! ${players.first().name} memulai giliran.",
                    isPositive = true
                )
            )
        )
    }
}

fun Double.round2(): Double = kotlin.math.round(this * 100.0) / 100.0
