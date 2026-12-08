package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavedMatchEntity
import com.example.domain.BoardCatalog
import com.example.domain.model.BotPersonality
import com.example.domain.model.GameConfig
import com.example.domain.model.GameMode
import com.example.domain.model.MarketVolatility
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyScreen(
    savedMatch: SavedMatchEntity?,
    bgmEnabled: Boolean,
    soundEnabled: Boolean,
    onToggleBgm: () -> Unit,
    onToggleSound: () -> Unit,
    onResumeMatch: () -> Unit,
    onStartMatch: (GameConfig) -> Unit,
    onOpenHistory: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(GameMode.SOLO_VS_AI) }
    var playerCount by remember { mutableIntStateOf(3) }
    var slots by remember { mutableStateOf(BoardCatalog.defaultSlotsForMode(GameMode.SOLO_VS_AI, 3)) }
    var volatility by remember { mutableStateOf(MarketVolatility.DYNAMIC) }
    var startingNcr by remember { mutableDoubleStateOf(2200.0) }

    fun rebuildSlots(newMode: GameMode, newCount: Int) {
        selectedMode = newMode
        playerCount = newCount
        slots = BoardCatalog.defaultSlotsForMode(newMode, newCount)
    }

    Scaffold(
        containerColor = ObsidianMidnight,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0C1730), ObsidianMidnight)
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Skyline Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.height(210.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_lobby_skyline),
                                contentDescription = stringResource(id = R.string.cd_lobby_hero),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                ObsidianMidnight.copy(alpha = 0.25f),
                                                ObsidianMidnight.copy(alpha = 0.92f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = SurfaceNavy.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, if (bgmEnabled) ElectricCyan.copy(alpha = 0.65f) else GlassBorder)
                                ) {
                                    IconButton(
                                        onClick = onToggleBgm,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("btn_lobby_bgm")
                                    ) {
                                        Icon(
                                            imageVector = if (bgmEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                                            contentDescription = if (bgmEnabled) "Matikan musik latar" else "Nyalakan musik latar",
                                            tint = if (bgmEnabled) ElectricCyan else TextSecondary
                                        )
                                    }
                                }
                                Surface(
                                    color = SurfaceNavy.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, if (soundEnabled) ElectricCyan.copy(alpha = 0.65f) else GlassBorder)
                                ) {
                                    IconButton(
                                        onClick = onToggleSound,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("btn_lobby_sfx")
                                    ) {
                                        Icon(
                                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                            contentDescription = if (soundEnabled) "Matikan efek suara" else "Nyalakan efek suara",
                                            tint = if (soundEnabled) ElectricCyan else TextSecondary
                                        )
                                    }
                                }
                                Surface(
                                    color = SurfaceNavy.copy(alpha = 0.85f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                                ) {
                                    IconButton(
                                        onClick = onOpenHistory,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("btn_open_history")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = stringResource(id = R.string.cd_history),
                                            tint = SolarAmber
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.tagline_cyber_monopoly),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = stringResource(id = R.string.app_name),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Bursa Saham Properti • Nilai Tukar Real-Time • Kota 3D",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Resume Saved Match Banner
                if (savedMatch != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                            border = BorderStroke(1.5.dp, EmeraldSurge.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sesi Aktif Tersimpan • Giliran ${savedMatch.turnNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldSurge
                                    )
                                    Text(
                                        text = "${savedMatch.modeLabel} — Memimpin: ${savedMatch.leaderName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Net Worth: ₡ ${savedMatch.leaderNetWorth.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = onResumeMatch,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSurge, contentColor = ObsidianMidnight),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_resume_match")
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lanjut")
                                }
                            }
                        }
                    }
                }

                // Mode Selection
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                        border = BorderStroke(1.dp, GlassBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Mode Permainan",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModeOptionCard(
                                    title = stringResource(id = R.string.label_mode_solo),
                                    subtitle = "1 Pemain vs AI Cerdas",
                                    icon = Icons.Filled.SmartToy,
                                    selected = selectedMode == GameMode.SOLO_VS_AI,
                                    accent = ElectricCyan,
                                    onClick = { rebuildSlots(GameMode.SOLO_VS_AI, playerCount) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_solo")
                                )
                                ModeOptionCard(
                                    title = stringResource(id = R.string.label_mode_pass_play),
                                    subtitle = "Main Bersama di 1 Layar",
                                    icon = Icons.Filled.Groups,
                                    selected = selectedMode == GameMode.PASS_AND_PLAY,
                                    accent = HyperMagenta,
                                    onClick = { rebuildSlots(GameMode.PASS_AND_PLAY, playerCount) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_pass_play")
                                )
                            }

                            Text(
                                text = "Jumlah Taipan",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 3, 4).forEach { count ->
                                    FilterChip(
                                        selected = playerCount == count,
                                        onClick = { rebuildSlots(selectedMode, count) },
                                        label = { Text("$count Pemain") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                            selectedLabelColor = ElectricCyan
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Player Slots Editor
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                        border = BorderStroke(1.dp, GlassBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Konfigurasi Pemain & AI Bot",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            slots.forEachIndexed { idx, slot ->
                                val slotColor = Color(slot.colorHex)
                                Surface(
                                    color = SurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, slotColor.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(slotColor)
                                            )
                                            OutlinedTextField(
                                                value = slot.name,
                                                onValueChange = { updatedName ->
                                                    slots = slots.mapIndexed { i, s ->
                                                        if (i == idx) s.copy(name = updatedName.take(16)) else s
                                                    }
                                                },
                                                singleLine = true,
                                                label = { Text(slot.tokenShape.label) },
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = slotColor,
                                                    focusedLabelColor = slotColor
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = if (slot.isBot) "AI" else "Manusia",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (slot.isBot) SolarAmber else ElectricCyan
                                                )
                                                Switch(
                                                    checked = slot.isBot,
                                                    enabled = idx > 0,
                                                    onCheckedChange = { checked ->
                                                        slots = slots.mapIndexed { i, s ->
                                                            if (i == idx) s.copy(isBot = checked) else s
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        if (slot.isBot) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                BotPersonality.entries.forEach { persona ->
                                                    FilterChip(
                                                        selected = slot.botPersonality == persona,
                                                        onClick = {
                                                            slots = slots.mapIndexed { i, s ->
                                                                if (i == idx) s.copy(botPersonality = persona) else s
                                                            }
                                                        },
                                                        label = { Text(persona.label) },
                                                        leadingIcon = {
                                                            Icon(
                                                                Icons.Filled.SmartToy,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Economy Configuration
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                        border = BorderStroke(1.dp, GlassBorder),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Parameter Ekonomi Real-Time",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Volatilitas Bursa & Kurs",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MarketVolatility.entries.forEach { vol ->
                                    FilterChip(
                                        selected = volatility == vol,
                                        onClick = { volatility = vol },
                                        label = { Text(vol.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                            Text(
                                text = "Modal Awal NCR",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1600.0, 2200.0, 3000.0).forEach { cap ->
                                    FilterChip(
                                        selected = startingNcr == cap,
                                        onClick = { startingNcr = cap },
                                        label = { Text("₡ ${cap.toInt()}") },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Launch Actions
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val sanitizedSlots = slots.mapIndexed { i, s ->
                                    s.copy(name = s.name.trim().ifEmpty { "Taipan ${i + 1}" })
                                }
                                onStartMatch(
                                    GameConfig(
                                        mode = selectedMode,
                                        playerSlots = sanitizedSlots,
                                        startingNcr = startingNcr,
                                        startingAec = 3.0,
                                        volatility = volatility
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianMidnight
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("btn_start_new_match")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.action_start_new_match),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_lobby_history")
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = SolarAmber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.action_history_rankings))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.14f) else SurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) accent else GlassBorder),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextSecondary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) TextPrimary else TextSecondary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
