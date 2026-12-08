package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.ShowChart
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DistrictId
import com.example.domain.model.DistrictStock
import com.example.domain.model.ExchangeRateState
import com.example.domain.model.PlayerState
import com.example.domain.round2
import com.example.ui.theme.CrimsonDrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSurge
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianMidnight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@Composable
fun SparklineChart(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = (values.maxOrNull() ?: 1.0).coerceAtLeast(minVal + 0.01)
        val range = maxVal - minVal

        val strokePath = Path()
        val fillPath = Path()
        values.forEachIndexed { idx, v ->
            val x = (idx / (values.size - 1).toFloat()) * size.width
            val norm = ((v - minVal) / range).toFloat()
            val y = size.height - norm * (size.height * 0.84f) - size.height * 0.08f
            if (idx == 0) {
                strokePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                strokePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun LiveTickerStrip(
    stocks: List<DistrictStock>,
    exchangeRate: ExchangeRateState,
    onTickerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceNavy.copy(alpha = 0.88f))
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onTickerClick)
            .horizontalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("live_ticker_strip"),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // FX Rate Chip
        val fxUp = exchangeRate.changePercent >= 0.0
        val fxColor = if (fxUp) SolarAmber else CrimsonDrop
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = "Kurs AetherCoin",
                tint = SolarAmber,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "AEC ₡${exchangeRate.aecToNcrRate.toInt()}",
                style = MaterialTheme.typography.labelMedium,
                color = SolarAmber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${if (fxUp) "+" else ""}${exchangeRate.changePercent.round2()}%",
                style = MaterialTheme.typography.labelSmall,
                color = fxColor
            )
        }

        // District Stock Chips
        stocks.forEach { stock ->
            val isUp = stock.changePercent >= 0.0
            val deltaColor = if (isUp) EmeraldSurge else CrimsonDrop
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(stock.district.colorHex))
                )
                Text(
                    text = stock.ticker,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₡${stock.currentPrice.toInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = "${if (isUp) "▲" else "▼"}${abs(stock.changePercent).round2()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = deltaColor
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketExchangeSheet(
    player: PlayerState,
    stocks: List<DistrictStock>,
    exchangeRate: ExchangeRateState,
    onBuyShares: (DistrictId, Int) -> Unit,
    onSellShares: (DistrictId, Int) -> Unit,
    onConvertNcrToAec: (Double) -> Unit,
    onConvertAecToNcr: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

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
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Bursa Real-Time & Valuta",
                        style = MaterialTheme.typography.titleLarge,
                        color = ElectricCyan
                    )
                    Text(
                        text = "${player.name}  •  ₡ ${player.ncrBalance.toInt()} NCR  |  ⚡ ${player.aecBalance.round2()} AEC",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_market_sheet")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup Bursa")
                }
            }

            if (player.isBot) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mode pantau: AI Bot sedang memegang giliran saat ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolarAmber
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceElevated,
                contentColor = ElectricCyan,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Saham Distrik") },
                    icon = { Icon(Icons.Filled.ShowChart, contentDescription = null) },
                    modifier = Modifier.testTag("tab_stocks")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Kurs NCR ↔ AEC") },
                    icon = { Icon(Icons.Filled.CurrencyExchange, contentDescription = null) },
                    modifier = Modifier.testTag("tab_fx")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(stocks, key = { it.ticker }) { stock ->
                        val owned = player.shares[stock.district.name] ?: 0
                        val isUp = stock.changePercent >= 0.0
                        val trendColor = if (isUp) EmeraldSurge else CrimsonDrop
                        val districtColor = Color(stock.district.colorHex)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                            border = BorderStroke(1.dp, districtColor.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = stock.ticker,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = districtColor
                                            )
                                            Text(
                                                text = stock.companyName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            text = "Kepemilikan: $owned lbr  •  Sewa ×${stock.indexMultiplier.round2()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }

                                    SparklineChart(
                                        values = stock.history,
                                        lineColor = trendColor,
                                        modifier = Modifier
                                            .width(72.dp)
                                            .height(34.dp)
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "₡ ${stock.currentPrice.round2()}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (isUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                                contentDescription = null,
                                                tint = trendColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "${if (isUp) "+" else ""}${stock.changePercent.round2()}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = trendColor
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onBuyShares(stock.district, 1) },
                                        enabled = !player.isBot && player.ncrBalance >= stock.currentPrice,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("buy_stock_${stock.ticker}_1"),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSurge, contentColor = ObsidianMidnight)
                                    ) {
                                        Text("+1 Beli")
                                    }
                                    FilledTonalButton(
                                        onClick = { onBuyShares(stock.district, 5) },
                                        enabled = !player.isBot && player.ncrBalance >= stock.currentPrice * 5,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("buy_stock_${stock.ticker}_5")
                                    ) {
                                        Text("+5 Beli")
                                    }
                                    OutlinedButton(
                                        onClick = { onSellShares(stock.district, 1) },
                                        enabled = !player.isBot && owned >= 1,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("sell_stock_${stock.ticker}_1")
                                    ) {
                                        Text("Jual 1")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // FX Exchange Tab
                var aecAmount by remember { mutableFloatStateOf(1.0f) }
                val fxUp = exchangeRate.changePercent >= 0.0
                val fxColor = if (fxUp) EmeraldSurge else CrimsonDrop
                val ncrEquivalent = (aecAmount * exchangeRate.aecToNcrRate).round2()

                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "NILAI TUKAR LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarAmber
                                )
                                Text(
                                    text = "1 AEC = ₡ ${exchangeRate.aecToNcrRate.round2()}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${if (fxUp) "+" else ""}${exchangeRate.changePercent.round2()}% dari tick sebelumnya",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fxColor
                                )
                            }
                            SparklineChart(
                                values = exchangeRate.history,
                                lineColor = SolarAmber,
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(52.dp)
                            )
                        }

                        if (exchangeRate.activeShockLabel != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "⚡ ${exchangeRate.activeShockLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Jumlah Konversi: ⚡ ${aecAmount.toDouble().round2()} AEC  (≈ ₡ ${ncrEquivalent.toInt()} NCR)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )

                        Slider(
                            value = aecAmount,
                            onValueChange = { aecAmount = (kotlin.math.round(it * 2f) / 2f).coerceAtLeast(0.5f) },
                            valueRange = 0.5f..8.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = SolarAmber,
                                activeTrackColor = SolarAmber
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onConvertNcrToAec(aecAmount.toDouble()) },
                                enabled = !player.isBot && player.ncrBalance >= ncrEquivalent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_buy_aec"),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianMidnight)
                            ) {
                                Text("Beli AEC")
                            }
                            Button(
                                onClick = { onConvertAecToNcr(aecAmount.toDouble()) },
                                enabled = !player.isBot && player.aecBalance >= aecAmount,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_sell_aec"),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianMidnight)
                            ) {
                                Text("Cairkan ke NCR")
                            }
                        }
                    }
                }
            }
        }
    }
}
