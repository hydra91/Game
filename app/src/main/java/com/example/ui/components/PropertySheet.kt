package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DomainAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.RealTimeEconomyEngine
import com.example.domain.model.GameState
import com.example.domain.model.TileKind
import com.example.domain.model.TileState
import com.example.domain.round2
import com.example.ui.theme.CrimsonDrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSurge
import com.example.ui.theme.ObsidianMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertyInspectionSheet(
    tile: TileState,
    gameState: GameState,
    onBuyProperty: (Int) -> Unit,
    onUpgradeTile: (Int) -> Unit,
    onToggleMortgage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentPlayer = gameState.currentPlayer
    val owner = tile.ownerId?.let { id -> gameState.players.find { it.id == id } }
    val districtColor = tile.district?.let { Color(it.colorHex) } ?: ElectricCyan
    val stock = tile.district?.let { d -> gameState.stocks.find { it.district == d } }
    val liveRent = RealTimeEconomyEngine.calculateRent(tile, gameState)
    val isPlayerStandingHere = currentPlayer.position == tile.index && !currentPlayer.isBot

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(districtColor)
                    )
                    Column {
                        Text(
                            text = tile.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = tile.district?.let { "${it.displayName} (${it.ticker})" }
                                ?: "Zona Infrastruktur Metropolis",
                            style = MaterialTheme.typography.labelMedium,
                            color = districtColor
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup detail petak")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (tile.kind == TileKind.PROPERTY) {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, districtColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatRow("Pemilik", owner?.name ?: "Belum Dimiliki", owner?.let { Color(it.colorHex) } ?: EmeraldSurge)
                        StatRow("Harga Akuisisi", "₡ ${tile.basePrice} NCR", TextPrimary)
                        StatRow("Biaya Upgrade 3D", "₡ ${tile.upgradeCost} NCR", SolarAmber)
                        StatRow(
                            "Sewa Real-Time",
                            if (tile.isMortgaged) "Hipotek (₡ 0)" else "₡ ${liveRent.toInt()} NCR (Indeks ×${stock?.indexMultiplier?.round2() ?: 1.0})",
                            if (tile.isMortgaged) CrimsonDrop else ElectricCyan
                        )
                        val tierName = when (tile.buildingLevel) {
                            0 -> "Lahan Kosong"
                            1 -> "Lv.1 Outpost"
                            2 -> "Lv.2 Holo-Plaza"
                            3 -> "Lv.3 Mega-Tower"
                            else -> "Lv.4 Hyper-Spire"
                        }
                        StatRow("Struktur 3D", tierName, districtColor)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (tile.ownerId == null) {
                        Button(
                            onClick = { onBuyProperty(tile.index) },
                            enabled = isPlayerStandingHere && currentPlayer.ncrBalance >= tile.basePrice,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_buy_property_${tile.index}"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSurge, contentColor = ObsidianMidnight)
                        ) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (isPlayerStandingHere) "Beli ₡${tile.basePrice}" else "Harus di Petak Ini")
                        }
                    } else if (tile.ownerId == currentPlayer.id && !currentPlayer.isBot) {
                        Button(
                            onClick = { onUpgradeTile(tile.index) },
                            enabled = !tile.isMortgaged && tile.buildingLevel < 4 && currentPlayer.ncrBalance >= tile.upgradeCost,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_upgrade_property_${tile.index}"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianMidnight)
                        ) {
                            Icon(Icons.Filled.DomainAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (tile.buildingLevel >= 4) "Maksimal" else "Upgrade ₡${tile.upgradeCost}")
                        }
                        OutlinedButton(
                            onClick = { onToggleMortgage(tile.index) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("btn_mortgage_${tile.index}")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(if (tile.isMortgaged) "Tebus" else "Hipotek")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Apartment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Dimiliki ${owner?.name ?: "Korporasi"}")
                        }
                    }
                }
            } else {
                val description = when (tile.kind) {
                    TileKind.START_NEXUS -> "Lewati untuk menerima bonus gaji ₡ 250 NCR + ⚡ 0.5 AEC. Mendarat tepat memberi ekstra +₡ 100."
                    TileKind.STOCK_EXCHANGE -> "Pusat Likuiditas Metropolis. Mendarat di sini memberi bonus dividen instan +₡ 140 NCR."
                    TileKind.QUARANTINE -> "Zona Karantina Siber. Pemain yang tertahan di sini menunggu 2 giliran atau melempar dadu kembar."
                    TileKind.ORBIT_TELEPORT -> "Stasiun Teleportasi Orbit. Memindahkan token melintasi kota & mengisi +⚡ 0.4 AEC."
                    TileKind.DATA_TAX -> "Pajak Infrastruktur Kota. Memotong 8% dari likuiditas NCR aktif (min ₡75, maks ₡260)."
                    TileKind.MARKET_EVENT -> "Memicu Sinyal Pasar real-time: bisa berupa Bull Run saham, lonjakan kurs AEC, atau regulasi siber."
                    TileKind.PROPERTY -> ""
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor)
    }
}
