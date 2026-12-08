package com.example.domain

import com.example.domain.model.DistrictId
import com.example.domain.model.GameState
import com.example.domain.model.MarketLogEntry
import com.example.domain.model.PlayerState
import com.example.domain.model.TileState
import kotlin.math.max
import kotlin.random.Random

object RealTimeEconomyEngine {

    fun tickMarket(state: GameState, random: Random = Random.Default): GameState {
        val vol = state.config.volatility.multiplier

        val updatedStocks = state.stocks.map { stock ->
            val districtTiles = state.tiles.filter { it.district == stock.district }
            val builtLevels = districtTiles.sumOf { it.buildingLevel }
            val ownedCount = districtTiles.count { it.ownerId != null }
            val fundamentalTarget = stock.basePrice * (1.0 + ownedCount * 0.05 + builtLevels * 0.07)

            val meanReversion = (fundamentalTarget - stock.currentPrice) * 0.08
            val noise = (random.nextDouble() - 0.49) * stock.currentPrice * 0.045 * vol
            val demandPush = stock.demandBoost * 0.45

            val nextPrice = (stock.currentPrice + meanReversion + noise + demandPush)
                .coerceIn(stock.basePrice * 0.55, stock.basePrice * 2.4)
                .round2()

            val nextHistory = (stock.history + nextPrice).takeLast(24)
            stock.copy(
                previousPrice = stock.currentPrice,
                currentPrice = nextPrice,
                history = nextHistory,
                demandBoost = stock.demandBoost * 0.55
            )
        }

        val currentFx = state.exchangeRate
        val fxTarget = 168.0 + (updatedStocks.sumOf { it.changePercent } * 0.9)
        val fxRevert = (fxTarget - currentFx.aecToNcrRate) * 0.07
        val fxNoise = (random.nextDouble() - 0.5) * 9.5 * vol
        val nextFxRate = (currentFx.aecToNcrRate + fxRevert + fxNoise)
            .coerceIn(95.0, 340.0)
            .round2()

        val nextShockRemaining = max(0, currentFx.shockTicksRemaining - 1)
        val nextFx = currentFx.copy(
            previousRate = currentFx.aecToNcrRate,
            aecToNcrRate = nextFxRate,
            history = (currentFx.history + nextFxRate).takeLast(24),
            shockTicksRemaining = nextShockRemaining,
            activeShockLabel = if (nextShockRemaining == 0) null else currentFx.activeShockLabel
        )

        return state.copy(
            stocks = updatedStocks,
            exchangeRate = nextFx,
            lastUpdatedAt = System.currentTimeMillis()
        )
    }

    fun calculateRent(tile: TileState, state: GameState): Double {
        if (tile.ownerId == null || tile.isMortgaged || tile.district == null) return 0.0
        val levelMultiplier = when (tile.buildingLevel) {
            0 -> 1.0
            1 -> 1.9
            2 -> 3.2
            3 -> 5.0
            else -> 7.5
        }
        val districtTiles = state.tiles.filter { it.district == tile.district }
        val hasDistrictMonopoly = districtTiles.isNotEmpty() &&
            districtTiles.all { it.ownerId == tile.ownerId && !it.isMortgaged }
        val monopolyBonus = if (hasDistrictMonopoly) 1.35 else 1.0
        val stockMultiplier = state.stocks.find { it.district == tile.district }?.indexMultiplier ?: 1.0
        return (tile.baseRent * levelMultiplier * monopolyBonus * stockMultiplier).round2()
    }

    fun buyShares(
        state: GameState,
        playerId: Int,
        district: DistrictId,
        quantity: Int
    ): GameState {
        if (quantity <= 0) return state
        val player = state.players.find { it.id == playerId } ?: return state
        val stock = state.stocks.find { it.district == district } ?: return state
        val cost = (stock.currentPrice * quantity).round2()
        if (player.ncrBalance < cost) return state

        val currentOwned = player.shares[district.name] ?: 0
        val updatedPlayers = state.players.map {
            if (it.id == playerId) {
                it.copy(
                    ncrBalance = (it.ncrBalance - cost).round2(),
                    shares = it.shares + (district.name to (currentOwned + quantity))
                )
            } else it
        }
        val updatedStocks = state.stocks.map {
            if (it.district == district) {
                it.copy(demandBoost = it.demandBoost + quantity * 0.9)
            } else it
        }
        return appendLog(
            state.copy(players = updatedPlayers, stocks = updatedStocks),
            "${player.name} membeli $quantity saham ${stock.ticker} seharga ₡ ${cost.toInt()}",
            isPositive = true
        )
    }

    fun sellShares(
        state: GameState,
        playerId: Int,
        district: DistrictId,
        quantity: Int
    ): GameState {
        if (quantity <= 0) return state
        val player = state.players.find { it.id == playerId } ?: return state
        val owned = player.shares[district.name] ?: 0
        val sellQty = quantity.coerceAtMost(owned)
        if (sellQty <= 0) return state

        val stock = state.stocks.find { it.district == district } ?: return state
        val proceeds = (stock.currentPrice * sellQty).round2()
        val remaining = owned - sellQty
        val updatedShares = if (remaining > 0) {
            player.shares + (district.name to remaining)
        } else {
            player.shares - district.name
        }
        val updatedPlayers = state.players.map {
            if (it.id == playerId) {
                it.copy(
                    ncrBalance = (it.ncrBalance + proceeds).round2(),
                    shares = updatedShares
                )
            } else it
        }
        val updatedStocks = state.stocks.map {
            if (it.district == district) {
                it.copy(demandBoost = it.demandBoost - sellQty * 0.7)
            } else it
        }
        return appendLog(
            state.copy(players = updatedPlayers, stocks = updatedStocks),
            "${player.name} menjual $sellQty saham ${stock.ticker} (+₡ ${proceeds.toInt()})",
            isPositive = true
        )
    }

    fun convertNcrToAec(state: GameState, playerId: Int, aecAmount: Double): GameState {
        if (aecAmount <= 0.0) return state
        val player = state.players.find { it.id == playerId } ?: return state
        val rate = state.exchangeRate.aecToNcrRate
        val ncrCost = (aecAmount * rate).round2()
        if (player.ncrBalance < ncrCost) return state

        val updatedPlayers = state.players.map {
            if (it.id == playerId) {
                it.copy(
                    ncrBalance = (it.ncrBalance - ncrCost).round2(),
                    aecBalance = (it.aecBalance + aecAmount).round2()
                )
            } else it
        }
        return appendLog(
            state.copy(players = updatedPlayers),
            "${player.name} menukar ₡ ${ncrCost.toInt()} → ⚡ ${aecAmount.round2()} AEC",
            isPositive = true
        )
    }

    fun convertAecToNcr(state: GameState, playerId: Int, aecAmount: Double): GameState {
        if (aecAmount <= 0.0) return state
        val player = state.players.find { it.id == playerId } ?: return state
        val sellAec = aecAmount.coerceAtMost(player.aecBalance).round2()
        if (sellAec <= 0.0) return state
        val rate = state.exchangeRate.aecToNcrRate
        val ncrGain = (sellAec * rate).round2()

        val updatedPlayers = state.players.map {
            if (it.id == playerId) {
                it.copy(
                    ncrBalance = (it.ncrBalance + ncrGain).round2(),
                    aecBalance = (it.aecBalance - sellAec).round2()
                )
            } else it
        }
        return appendLog(
            state.copy(players = updatedPlayers),
            "${player.name} mencairkan ⚡ $sellAec AEC → +₡ ${ncrGain.toInt()}",
            isPositive = true
        )
    }

    fun distributeDistrictDividends(
        state: GameState,
        district: DistrictId,
        rentPaid: Double
    ): GameState {
        val dividendPool = rentPaid * 0.25
        var totalPayout = 0.0
        val updatedPlayers = state.players.map { player ->
            val sharesOwned = player.shares[district.name] ?: 0
            if (sharesOwned > 0 && !player.isBankrupt) {
                val div = (sharesOwned * (dividendPool * 0.15).coerceAtLeast(3.5)).round2()
                totalPayout += div
                player.copy(
                    ncrBalance = (player.ncrBalance + div).round2(),
                    totalDividendsEarned = (player.totalDividendsEarned + div).round2()
                )
            } else player
        }
        return if (totalPayout > 0.0) {
            appendLog(
                state.copy(players = updatedPlayers),
                "Dividen ${district.ticker} dibagikan ke pemegang saham (+₡ ${totalPayout.toInt()})",
                isPositive = true
            )
        } else state
    }

    fun triggerMarketEvent(state: GameState, player: PlayerState, random: Random = Random.Default): GameState {
        return when (random.nextInt(4)) {
            0 -> {
                val targetStock = state.stocks.random(random)
                val surgedPrice = (targetStock.currentPrice * 1.18).round2()
                val updatedStocks = state.stocks.map {
                    if (it.district == targetStock.district) {
                        it.copy(
                            previousPrice = it.currentPrice,
                            currentPrice = surgedPrice,
                            history = (it.history + surgedPrice).takeLast(24),
                            demandBoost = it.demandBoost + 6.0
                        )
                    } else it
                }
                appendLog(
                    state.copy(
                        stocks = updatedStocks,
                        activePromptMessage = "Bull Run ${targetStock.ticker}! Harga saham melonjak +18%."
                    ),
                    "Sinyal Pasar: Saham ${targetStock.ticker} melonjak +18%!",
                    isPositive = true
                )
            }
            1 -> {
                val boostedFx = (state.exchangeRate.aecToNcrRate * 1.16).coerceAtMost(340.0).round2()
                val nextFx = state.exchangeRate.copy(
                    previousRate = state.exchangeRate.aecToNcrRate,
                    aecToNcrRate = boostedFx,
                    history = (state.exchangeRate.history + boostedFx).takeLast(24),
                    activeShockLabel = "Lonjakan Kurs AEC +16%",
                    shockTicksRemaining = 5
                )
                appendLog(
                    state.copy(
                        exchangeRate = nextFx,
                        activePromptMessage = "Lonjakan AetherCoin! Kurs 1 AEC naik ke ₡ ${boostedFx.toInt()}."
                    ),
                    "Sinyal Pasar: Kurs AEC melonjak ke ₡ ${boostedFx.toInt()}!",
                    isPositive = true
                )
            }
            2 -> {
                val bonusNcr = 180.0
                val updatedPlayers = state.players.map {
                    if (it.id == player.id) it.copy(ncrBalance = (it.ncrBalance + bonusNcr).round2()) else it
                }
                appendLog(
                    state.copy(
                        players = updatedPlayers,
                        activePromptMessage = "${player.name} menerima hibah inovasi sebesar ₡ 180!"
                    ),
                    "${player.name} mendapat hibah riset korporasi +₡ 180.",
                    isPositive = true
                )
            }
            else -> {
                val auditFee = 110.0
                val updatedPlayers = state.players.map {
                    if (it.id == player.id) it.copy(ncrBalance = (it.ncrBalance - auditFee).round2()) else it
                }
                appendLog(
                    state.copy(
                        players = updatedPlayers,
                        activePromptMessage = "Regulasi Siber! ${player.name} membayar penyesuaian ₡ 110."
                    ),
                    "${player.name} terkena penyesuaian regulasi siber (-₡ 110).",
                    isPositive = false
                )
            }
        }
    }

    fun appendLog(state: GameState, message: String, isPositive: Boolean? = null): GameState {
        val entry = MarketLogEntry(
            id = System.nanoTime(),
            timestampLabel = "G${state.turnNumber}",
            message = message,
            isPositive = isPositive
        )
        return state.copy(logs = (listOf(entry) + state.logs).take(30))
    }
}
