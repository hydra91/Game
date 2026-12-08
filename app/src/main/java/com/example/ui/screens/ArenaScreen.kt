package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DistrictId
import com.example.domain.model.GameState
import com.example.domain.model.TurnPhase
import com.example.domain.round2
import com.example.ui.components.Board3DCanvas
import com.example.ui.components.LiveTickerStrip
import com.example.ui.components.MarketExchangeSheet
import com.example.ui.components.PropertyInspectionSheet
import com.example.ui.theme.CrimsonDrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSurge
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.BoardBurstFx
import com.example.ui.viewmodel.Camera3DState
import com.example.ui.viewmodel.DiceAnimState
import com.example.ui.viewmodel.TokenHopState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArenaScreen(
    gameState: GameState,
    cameraState: Camera3DState,
    selectedTileIndex: Int?,
    diceAnim: DiceAnimState,
    tokenHop: TokenHopState,
    burstFxList: List<BoardBurstFx>,
    autoFollowCamera: Boolean,
    bgmEnabled: Boolean,
    soundEnabled: Boolean,
    onCameraTransform: (Float, Float, Float) -> Unit,
    onResetCamera: () -> Unit,
    onToggleTopView: () -> Unit,
    onToggleAutoFollow: () -> Unit,
    onToggleBgm: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectTile: (Int?) -> Unit,
    onConfirmPassHandoff: () -> Unit,
    onRollDice: () -> Unit,
    onBuyProperty: (Int) -> Unit,
    onUpgradeTile: (Int) -> Unit,
    onToggleMortgage: (Int) -> Unit,
    onBuyShares: (DistrictId, Int) -> Unit,
    onSellShares: (DistrictId, Int) -> Unit,
    onConvertNcrToAec: (Double) -> Unit,
    onConvertAecToNcr: (Double) -> Unit,
    onEndTurn: () -> Unit,
    onTogglePause: () -> Unit,
    onFinishByNetWorth: () -> Unit,
    onExitToLobby: () -> Unit
) {
    var showMarketSheet by remember { mutableStateOf(false) }
    var showLogSheet by remember { mutableStateOf(false) }
    val currentPlayer = gameState.currentPlayer

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Interactive 3D Metropolis Board Canvas
        Board3DCanvas(
            gameState = gameState,
            cameraState = cameraState,
            selectedTileIndex = selectedTileIndex,
            diceAnim = diceAnim,
            tokenHop = tokenHop,
            burstFxList = burstFxList,
            onCameraTransform = onCameraTransform,
            onTileTapped = { tileIdx -> onSelectTile(tileIdx) },
            modifier = Modifier
                .fillMaxSize()
                .testTag("board_3d_canvas")
        )

        // 2. Top Floating HUD (Ticker + Player Net Worth Strip)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiveTickerStrip(
                stocks = gameState.stocks,
                exchangeRate = gameState.exchangeRate,
                onTickerClick = { showMarketSheet = true }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gameState.players.forEach { player ->
                    val isActive = player.id == currentPlayer.id
                    val pColor = Color(player.colorHex)
                    val netWorth = gameState.calculateNetWorth(player)

                    Surface(
                        color = if (isActive) SurfaceElevated.copy(alpha = 0.94f) else SurfaceNavy.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isActive) 1.8.dp else 1.dp,
                            color = if (player.isBankrupt) CrimsonDrop.copy(alpha = 0.4f) else if (isActive) pColor else GlassBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (player.isBankrupt) CrimsonDrop else pColor)
                                )
                                Text(
                                    text = player.name + if (player.isBot) " (AI)" else "",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (player.isBankrupt) TextSecondary else TextPrimary
                                )
                            }
                            Text(
                                text = if (player.isBankrupt) "BANGKRUT" else "₡ ${player.ncrBalance.toInt()}  •  ⚡ ${player.aecBalance.round2()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (player.isBankrupt) CrimsonDrop else ElectricCyan
                            )
                            Text(
                                text = "NW: ₡ ${netWorth.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarAmber
                            )
                        }
                    }
                }
            }
        }

        // 3. Right Side Camera 3D Controls & Pause
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CameraToolButton(
                icon = Icons.Filled.Pause,
                contentDescription = "Jeda permainan",
                tint = TextPrimary,
                onClick = onTogglePause,
                testTag = "btn_pause"
            )
            CameraToolButton(
                icon = Icons.Filled.CenterFocusStrong,
                contentDescription = stringResource(id = R.string.cd_camera_reset),
                tint = ElectricCyan,
                onClick = onResetCamera,
                testTag = "btn_cam_reset"
            )
            CameraToolButton(
                icon = Icons.Filled.Layers,
                contentDescription = stringResource(id = R.string.cd_camera_top),
                tint = if (cameraState.isTopView) SolarAmber else TextPrimary,
                onClick = onToggleTopView,
                testTag = "btn_cam_top"
            )
            CameraToolButton(
                icon = Icons.Filled.GpsFixed,
                contentDescription = stringResource(id = R.string.cd_camera_follow),
                tint = if (autoFollowCamera) EmeraldSurge else TextSecondary,
                onClick = onToggleAutoFollow,
                testTag = "btn_cam_follow"
            )
            CameraToolButton(
                icon = if (bgmEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                contentDescription = if (bgmEnabled) "Matikan musik latar" else "Nyalakan musik latar",
                tint = if (bgmEnabled) ElectricCyan else TextSecondary,
                onClick = onToggleBgm,
                testTag = "btn_bgm_toggle"
            )
            CameraToolButton(
                icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (soundEnabled) "Matikan efek suara" else "Nyalakan efek suara",
                tint = if (soundEnabled) ElectricCyan else TextSecondary,
                onClick = onToggleSound,
                testTag = "btn_sound_toggle"
            )
        }

        // 4. Bottom Action Dock + Active Prompt Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = gameState.activePromptMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    color = SurfaceNavy.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = gameState.activePromptMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Surface(
                color = SurfaceNavy.copy(alpha = 0.94f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Primary Roll / End Turn Button
                    val canHumanAct = !currentPlayer.isBot
                    when (gameState.phase) {
                        TurnPhase.AWAITING_ROLL -> {
                            Button(
                                onClick = onRollDice,
                                enabled = canHumanAct,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = ObsidianMidnight
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                                    .testTag("btn_roll_dice")
                            ) {
                                Icon(Icons.Filled.Casino, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (canHumanAct) stringResource(id = R.string.action_roll_dice) else "${currentPlayer.name}...",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        TurnPhase.ROLLING_DICE, TurnPhase.MOVING_TOKEN -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                            ) {
                                Text("Dadu: ${gameState.diceOne} + ${gameState.diceTwo}")
                            }
                        }
                        TurnPhase.TILE_DECISION -> {
                            Button(
                                onClick = onEndTurn,
                                enabled = canHumanAct,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (gameState.isDoubles) SolarAmber else EmeraldSurge,
                                    contentColor = ObsidianMidnight
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                                    .testTag("btn_end_turn")
                            ) {
                                Icon(Icons.Filled.DoneAll, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (gameState.isDoubles) "Lempar Bonus!" else stringResource(id = R.string.action_end_turn),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        else -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                            ) {
                                Text("Menunggu...")
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { showMarketSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_open_market")
                    ) {
                        Icon(Icons.Filled.ShowChart, contentDescription = stringResource(id = R.string.cd_market_drawer))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bursa")
                    }

                    Surface(
                        onClick = { showLogSheet = true },
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("btn_open_logs")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.History, contentDescription = "Log aktivitas pasar", tint = TextPrimary)
                        }
                    }
                }
            }
        }

        // 5. Pass & Play Turn Handoff Overlay
        if (gameState.phase == TurnPhase.PASS_HANDOFF) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianMidnight.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                    border = BorderStroke(2.dp, Color(currentPlayer.colorHex)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "GILIRAN PASS & PLAY",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Serahkan Perangkat ke ${currentPlayer.name}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Likuiditas: ₡ ${currentPlayer.ncrBalance.toInt()} NCR  •  ⚡ ${currentPlayer.aecBalance.round2()} AEC",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onConfirmPassHandoff,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(currentPlayer.colorHex),
                                contentColor = ObsidianMidnight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_confirm_handoff")
                        ) {
                            Text("Siap Bermain", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Selected 3D Tile Property Inspection Sheet
    val selectedTile = selectedTileIndex?.let { idx -> gameState.tiles.find { it.index == idx } }
    if (selectedTile != null && !gameState.isPaused && gameState.phase != TurnPhase.GAME_OVER) {
        PropertyInspectionSheet(
            tile = selectedTile,
            gameState = gameState,
            onBuyProperty = onBuyProperty,
            onUpgradeTile = onUpgradeTile,
            onToggleMortgage = onToggleMortgage,
            onDismiss = { onSelectTile(null) }
        )
    }

    // Real-Time Stock Exchange & FX Sheet
    if (showMarketSheet) {
        MarketExchangeSheet(
            player = currentPlayer,
            stocks = gameState.stocks,
            exchangeRate = gameState.exchangeRate,
            onBuyShares = onBuyShares,
            onSellShares = onSellShares,
            onConvertNcrToAec = onConvertNcrToAec,
            onConvertAecToNcr = onConvertAecToNcr,
            onDismiss = { showMarketSheet = false }
        )
    }

    // Live Activity Log Sheet
    if (showLogSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLogSheet = false },
            containerColor = SurfaceNavy,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Log Transaksi & Bursa",
                    style = MaterialTheme.typography.titleLarge,
                    color = ElectricCyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(gameState.logs, key = { it.id }) { entry ->
                        val color = when (entry.isPositive) {
                            true -> EmeraldSurge
                            false -> CrimsonDrop
                            null -> TextSecondary
                        }
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = color
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Pause Dialog
    if (gameState.isPaused && gameState.phase != TurnPhase.GAME_OVER) {
        AlertDialog(
            onDismissRequest = onTogglePause,
            containerColor = SurfaceNavy,
            title = { Text("Permainan Dijeda", color = ElectricCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Simulasi pasar real-time dihentikan sementara. Pilih tindakan berikutnya.")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleBgm,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (bgmEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                contentDescription = null,
                                tint = if (bgmEnabled) ElectricCyan else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (bgmEnabled) "Musik: On" else "Musik: Off")
                        }
                        OutlinedButton(
                            onClick = onToggleSound,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = null,
                                tint = if (soundEnabled) ElectricCyan else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (soundEnabled) "SFX: On" else "SFX: Off")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = onTogglePause) { Text("Lanjutkan") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onFinishByNetWorth) { Text("Hitung Pemenang", color = SolarAmber) }
                    TextButton(onClick = onExitToLobby) { Text("Ke Lobi", color = CrimsonDrop) }
                }
            }
        )
    }

    // Game Over Victory Dialog
    if (gameState.phase == TurnPhase.GAME_OVER) {
        val winner = gameState.players.find { it.id == gameState.winnerId }
            ?: gameState.players.maxByOrNull { gameState.calculateNetWorth(it) }
        AlertDialog(
            onDismissRequest = {},
            containerColor = SurfaceNavy,
            icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(40.dp)) },
            title = {
                Text(
                    text = "${winner?.name ?: "Taipan"} Menang!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SolarAmber
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Rekor kekayaan bersih telah disimpan ke Peringkat Korporasi lokal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    gameState.players.sortedByDescending { gameState.calculateNetWorth(it) }.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(p.name, color = Color(p.colorHex))
                            Text("₡ ${gameState.calculateNetWorth(p).toInt()}", color = TextPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onExitToLobby,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianMidnight)
                ) {
                    Text("Kembali ke Lobi")
                }
            }
        )
    }
}

@Composable
private fun CameraToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = SurfaceNavy.copy(alpha = 0.88f),
        shape = CircleShape,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = tint)
        }
    }
}
