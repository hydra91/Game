package com.example.domain

import com.example.domain.model.BotPersonality
import com.example.domain.model.GameState
import com.example.domain.model.PlayerState
import com.example.domain.model.TileKind
import com.example.domain.model.TileState

object BotAiPlanner {

    fun shouldBuyProperty(bot: PlayerState, tile: TileState): Boolean {
        if (tile.kind != TileKind.PROPERTY || tile.ownerId != null) return false
        val reserve = when (bot.botPersonality) {
            BotPersonality.CONSERVATIVE -> 420.0
            BotPersonality.SPECULATOR -> 280.0
            BotPersonality.AGGRESSIVE -> 150.0
        }
        return bot.ncrBalance - tile.basePrice >= reserve
    }

    fun chooseUpgradeTile(bot: PlayerState, state: GameState): TileState? {
        val ownedUpgradeable = state.tiles.filter { tile ->
            tile.ownerId == bot.id &&
                !tile.isMortgaged &&
                tile.buildingLevel < 4 &&
                bot.ncrBalance - tile.upgradeCost >= when (bot.botPersonality) {
                    BotPersonality.CONSERVATIVE -> 520.0
                    BotPersonality.SPECULATOR -> 380.0
                    BotPersonality.AGGRESSIVE -> 180.0
                }
        }
        return ownedUpgradeable.maxByOrNull { it.baseRent * (it.buildingLevel + 1) }
    }

    fun performBotMarketAction(bot: PlayerState, state: GameState): GameState {
        var nextState = state
        val fxRate = state.exchangeRate.aecToNcrRate

        // Speculators and aggressive bots trade AEC when undervalued or overvalued
        if (fxRate < 142.0 && bot.ncrBalance > 650.0) {
            nextState = RealTimeEconomyEngine.convertNcrToAec(nextState, bot.id, 1.5)
        } else if (fxRate > 205.0 && bot.aecBalance >= 1.5) {
            nextState = RealTimeEconomyEngine.convertAecToNcr(nextState, bot.id, 1.5)
        }

        val updatedBot = nextState.players.find { it.id == bot.id } ?: return nextState

        // Buy undervalued or booming district shares
        val attractiveStock = nextState.stocks
            .filter { it.currentPrice <= it.basePrice * 1.15 && updatedBot.ncrBalance > it.currentPrice * 2 + 420.0 }
            .maxByOrNull { it.changePercent }

        if (attractiveStock != null && updatedBot.botPersonality != BotPersonality.CONSERVATIVE) {
            nextState = RealTimeEconomyEngine.buyShares(nextState, bot.id, attractiveStock.district, 2)
        } else {
            // Take profit if holding high-gaining shares
            val heldDistrict = updatedBot.shares.entries.firstOrNull { (key, qty) ->
                val stock = nextState.stocks.find { s -> s.district.name == key }
                qty >= 2 && stock != null && stock.currentPrice > stock.basePrice * 1.25
            }
            if (heldDistrict != null) {
                val stock = nextState.stocks.first { it.district.name == heldDistrict.key }
                nextState = RealTimeEconomyEngine.sellShares(nextState, bot.id, stock.district, 1)
            }
        }

        return nextState
    }
}
