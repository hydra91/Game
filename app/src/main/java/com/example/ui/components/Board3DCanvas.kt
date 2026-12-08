package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import com.example.domain.model.GameState
import com.example.domain.model.PlayerState
import com.example.domain.model.TileKind
import com.example.domain.model.TileState
import com.example.domain.model.TokenShape
import com.example.ui.theme.CrimsonDrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSurge
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.ObsidianMidnight
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.SolarAmber
import com.example.ui.viewmodel.BoardBurstFx
import com.example.ui.viewmodel.Camera3DState
import com.example.ui.viewmodel.DiceAnimState
import com.example.ui.viewmodel.TokenHopState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun Board3DCanvas(
    gameState: GameState,
    cameraState: Camera3DState,
    selectedTileIndex: Int?,
    diceAnim: DiceAnimState,
    tokenHop: TokenHopState,
    burstFxList: List<BoardBurstFx>,
    onCameraTransform: (deltaYaw: Float, deltaPitch: Float, zoomFactor: Float) -> Unit,
    onTileTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "city_motion")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "city_loop"
    )
    val pulsePhase = animProgress * 6f * PI.toFloat()

    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onCameraTransform(
                        pan.x * 0.28f,
                        pan.y * 0.22f,
                        zoom
                    )
                }
            }
            .pointerInput(gameState.tiles, cameraState) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val cam = CameraProjector(w, h, cameraState)
                    var bestIndex: Int? = null
                    var bestDist = Float.MAX_VALUE
                    val maxHitDist = min(w, h) * 0.11f * cameraState.zoom.coerceIn(0.8f, 1.5f)
                    for (tile in gameState.tiles) {
                        val wx = (tile.gridX - 3f) * TILE_STEP
                        val wz = (tile.gridZ - 3f) * TILE_STEP
                        val p = cam.project(Vec3(wx, 0.1f, wz))
                        val dist = hypot(tapOffset.x - p.x, tapOffset.y - p.y)
                        if (dist < maxHitDist && dist < bestDist) {
                            bestDist = dist
                            bestIndex = tile.index
                        }
                    }
                    if (bestIndex != null) {
                        onTileTapped(bestIndex)
                    }
                }
            }
    ) {
        // Rich cyber-skyline radial atmosphere
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF15294F), Color(0xFF0A1429), ObsidianMidnight),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = maxOf(size.width, size.height) * 0.85f
            )
        )

        val cam = CameraProjector(size.width, size.height, cameraState)

        // 1. Base 3D Board Platform, Neon Roadways & Central FX Plaza
        drawBoardBase3D(cam, gameState, pulsePhase, labelPaint)
        drawNeonRoadways(cam, pulsePhase)

        // 2. Collect depth-sorted 3D items (skyline, parks, vehicles, tiles, skyscrapers, tokens, dice, FX)
        val renderQueue = ArrayList<RenderItem3D>(160)

        enqueueCityProps3D(
            renderQueue = renderQueue,
            cam = cam,
            gameState = gameState,
            pulsePhase = pulsePhase,
            animProgress = animProgress,
            burstFxList = burstFxList,
            labelPaint = labelPaint
        )

        for (tile in gameState.tiles) {
            val wx = (tile.gridX - 3f) * TILE_STEP
            val wz = (tile.gridZ - 3f) * TILE_STEP
            val tileDepth = cam.project(Vec3(wx, 0f, wz)).depth
            val isSelected = selectedTileIndex == tile.index
            val isActivePlayerHere = gameState.currentPlayer.position == tile.index

            renderQueue.add(
                RenderItem3D(tileDepth + 0.32f) {
                    drawTilePad3D(
                        cam = cam,
                        tile = tile,
                        gameState = gameState,
                        isSelected = isSelected,
                        isActivePlayerHere = isActivePlayerHere,
                        pulsePhase = pulsePhase,
                        labelPaint = labelPaint
                    )
                }
            )

            // Iconic 3D Corner Landmarks (Start Arch, Bursa Pyramid, Quarantine Cage, Orbit Ring)
            if (tile.kind == TileKind.START_NEXUS ||
                tile.kind == TileKind.STOCK_EXCHANGE ||
                tile.kind == TileKind.QUARANTINE ||
                tile.kind == TileKind.ORBIT_TELEPORT
            ) {
                val cornerDepth = cam.project(Vec3(wx, 0.35f, wz)).depth
                renderQueue.add(
                    RenderItem3D(cornerDepth) {
                        drawCornerLandmark3D(cam, tile, pulsePhase)
                    }
                )
            }

            if (tile.kind == TileKind.PROPERTY && tile.buildingLevel > 0) {
                val bldgDepth = cam.project(Vec3(wx, 0.3f * tile.buildingLevel, wz)).depth
                renderQueue.add(
                    RenderItem3D(bldgDepth) {
                        drawSkyscraper3D(
                            cam = cam,
                            wx = wx,
                            wz = wz,
                            tile = tile,
                            gameState = gameState,
                            pulsePhase = pulsePhase
                        )
                    }
                )
            }
        }

        // 3. Player 3D Tokens (with arc-hop interpolation)
        val playersByTile = gameState.players.filter { !it.isBankrupt }.groupBy { it.position }
        for (player in gameState.players) {
            if (player.isBankrupt) continue
            val tokenWorldPos = computeTokenWorldPos(
                player = player,
                tiles = gameState.tiles,
                playersByTile = playersByTile,
                tokenHop = tokenHop,
                pulsePhase = pulsePhase
            )
            val depth = cam.project(tokenWorldPos).depth - 0.18f
            val isCurrent = player.id == gameState.currentPlayer.id
            renderQueue.add(
                RenderItem3D(depth) {
                    drawPlayerToken3D(cam, tokenWorldPos, player, isCurrent, pulsePhase)
                }
            )
        }

        // 4. Floating 3D Tumbling Dice in Central Plaza
        val d1Pos = Vec3(-0.62f, if (diceAnim.isRolling) 1.15f + sin(diceAnim.spinProgress * PI.toFloat()) * 0.7f else 0.56f, 0.88f)
        val d2Pos = Vec3(0.62f, if (diceAnim.isRolling) 1.15f + sin(diceAnim.spinProgress * PI.toFloat()) * 0.85f else 0.56f, 0.56f)

        renderQueue.add(
            RenderItem3D(cam.project(d1Pos).depth - 0.25f) {
                drawDie3D(
                    cam = cam,
                    center = d1Pos,
                    faceValue = gameState.diceOne,
                    spinAngle = if (diceAnim.isRolling) diceAnim.spinProgress * 12f else 0.35f,
                    accent = ElectricCyan
                )
            }
        )
        renderQueue.add(
            RenderItem3D(cam.project(d2Pos).depth - 0.25f) {
                drawDie3D(
                    cam = cam,
                    center = d2Pos,
                    faceValue = gameState.diceTwo,
                    spinAngle = if (diceAnim.isRolling) -diceAnim.spinProgress * 14f else -0.45f,
                    accent = HyperMagenta
                )
            }
        )

        renderQueue.sortByDescending { it.depth }
        for (item in renderQueue) {
            item.draw(this)
        }
    }
}

private fun DrawScope.drawBoardBase3D(
    cam: CameraProjector,
    gameState: GameState,
    pulsePhase: Float,
    labelPaint: Paint
) {
    // Outer metropolis ground grid halo extending beyond board
    val outerGridHalf = 6.2f
    for (g in -6..6) {
        val pos = g * (outerGridHalf / 6f)
        val a = cam.project(Vec3(-outerGridHalf, -0.34f, pos))
        val b = cam.project(Vec3(outerGridHalf, -0.34f, pos))
        drawLine(ElectricCyan.copy(alpha = 0.08f), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 1f)

        val c = cam.project(Vec3(pos, -0.34f, -outerGridHalf))
        val d = cam.project(Vec3(pos, -0.34f, outerGridHalf))
        drawLine(HyperMagenta.copy(alpha = 0.07f), Offset(c.x, c.y), Offset(d.x, d.y), strokeWidth = 1f)
    }

    val topCorners = listOf(
        Vec3(-BOARD_HALF, -0.01f, -BOARD_HALF),
        Vec3(BOARD_HALF, -0.01f, -BOARD_HALF),
        Vec3(BOARD_HALF, -0.01f, BOARD_HALF),
        Vec3(-BOARD_HALF, -0.01f, BOARD_HALF)
    )
    val botCorners = topCorners.map { it.copy(y = -0.34f) }

    val topProj = topCorners.map { cam.project(it) }
    val botProj = botCorners.map { cam.project(it) }

    for (i in 0..3) {
        val next = (i + 1) % 4
        val sidePath = Path().apply {
            moveTo(topProj[i].x, topProj[i].y)
            lineTo(topProj[next].x, topProj[next].y)
            lineTo(botProj[next].x, botProj[next].y)
            lineTo(botProj[i].x, botProj[i].y)
            close()
        }
        drawPath(sidePath, color = Color(0xFF0C1830))
        drawPath(sidePath, color = ElectricCyan.copy(alpha = 0.35f), style = Stroke(width = 1.8f))
    }

    val deckPath = Path().apply {
        moveTo(topProj[0].x, topProj[0].y)
        topProj.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(deckPath, color = Color(0xFF0A1426))
    drawPath(deckPath, color = ElectricCyan.copy(alpha = 0.65f), style = Stroke(width = 2.6f))

    // Holographic inner plaza grid
    val innerHalf = 2.58f
    for (g in -5..5) {
        val pos = g * (innerHalf / 5f)
        val a = cam.project(Vec3(-innerHalf, 0f, pos))
        val b = cam.project(Vec3(innerHalf, 0f, pos))
        drawLine(ElectricCyan.copy(alpha = 0.16f), Offset(a.x, a.y), Offset(b.x, b.y), strokeWidth = 1f)

        val c = cam.project(Vec3(pos, 0f, -innerHalf))
        val d = cam.project(Vec3(pos, 0f, innerHalf))
        drawLine(ElectricCyan.copy(alpha = 0.16f), Offset(c.x, c.y), Offset(d.x, d.y), strokeWidth = 1f)
    }

    // Live FX sparkline hologram across central plaza
    val fxHistory = gameState.exchangeRate.history
    if (fxHistory.size >= 2) {
        val minRate = fxHistory.minOrNull() ?: 100.0
        val maxRate = (fxHistory.maxOrNull() ?: 200.0).coerceAtLeast(minRate + 10.0)
        val isUp = gameState.exchangeRate.changePercent >= 0.0
        val lineColor = if (isUp) EmeraldSurge else CrimsonDrop
        val path = Path()
        fxHistory.forEachIndexed { idx, value ->
            val t = idx / (fxHistory.size - 1).toFloat()
            val wx = -1.35f + t * 2.70f
            val normY = ((value - minRate) / (maxRate - minRate)).toFloat()
            val wy = 0.12f + normY * 0.45f
            val wz = 1.25f
            val p = cam.project(Vec3(wx, wy, wz))
            if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color = lineColor.copy(alpha = 0.9f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
    }

    val centerProj = cam.project(Vec3(0f, 0.05f, 0.15f))
    val glowAlpha = 0.72f + 0.25f * sin(pulsePhase)
    labelPaint.color = ElectricCyan.copy(alpha = glowAlpha).toArgb()
    labelPaint.textSize = (centerProj.scale * 0.21f).coerceIn(13f, 30f)
    drawContext.canvas.nativeCanvas.drawText("NEONPOLY METROPOLIS", centerProj.x, centerProj.y, labelPaint)
    labelPaint.color = SolarAmber.copy(alpha = 0.95f).toArgb()
    labelPaint.textSize = (centerProj.scale * 0.17f).coerceIn(10f, 24f)
    drawContext.canvas.nativeCanvas.drawText(
        "1 AEC = ₡ ${gameState.exchangeRate.aecToNcrRate.toInt()}",
        centerProj.x,
        centerProj.y + labelPaint.textSize * 1.25f,
        labelPaint
    )
}

private fun DrawScope.drawTilePad3D(
    cam: CameraProjector,
    tile: TileState,
    gameState: GameState,
    isSelected: Boolean,
    isActivePlayerHere: Boolean,
    pulsePhase: Float,
    labelPaint: Paint
) {
    val cx = (tile.gridX - 3f) * TILE_STEP
    val cz = (tile.gridZ - 3f) * TILE_STEP
    val half = 0.49f
    val padHeight = if (isSelected) 0.14f else 0.07f

    val accent = when {
        tile.district != null -> Color(tile.district.colorHex)
        tile.kind == TileKind.START_NEXUS -> EmeraldSurge
        tile.kind == TileKind.STOCK_EXCHANGE -> SolarAmber
        tile.kind == TileKind.QUARANTINE -> CrimsonDrop
        tile.kind == TileKind.ORBIT_TELEPORT -> QuantumViolet
        tile.kind == TileKind.MARKET_EVENT -> HyperMagenta
        else -> Color(0xFF94A3B8)
    }

    val ownerColor = tile.ownerId?.let { id ->
        gameState.players.find { it.id == id }?.let { Color(it.colorHex) }
    }

    // Vibrant colored district tile surface
    val topSurface = when {
        tile.isMortgaged -> Color(0xFF1F2333)
        isSelected -> accent.copy(alpha = 0.48f)
        else -> Color(0xFF152646).copy(alpha = 0.95f)
    }

    drawPrism3D(
        cam = cam,
        cx = cx,
        cz = cz,
        halfW = half,
        halfD = half,
        yBottom = 0f,
        yTop = padHeight,
        topColor = topSurface,
        sideColor = accent.copy(alpha = 0.35f),
        edgeColor = if (isSelected) Color.White else accent.copy(alpha = if (isActivePlayerHere) 1f else 0.85f),
        edgeWidth = if (isSelected) 3.2f else 2.0f
    )

    // Bright colored district header strip across tile
    drawPrism3D(
        cam = cam,
        cx = cx,
        cz = cz,
        halfW = half * 0.88f,
        halfD = half * 0.88f,
        yBottom = padHeight,
        yTop = padHeight + 0.015f,
        topColor = (ownerColor ?: accent).copy(alpha = if (ownerColor != null) 0.36f else 0.22f),
        sideColor = (ownerColor ?: accent).copy(alpha = 0.6f),
        edgeColor = ownerColor ?: accent,
        edgeWidth = 1.6f
    )

    val topCenter = cam.project(Vec3(cx, padHeight + 0.02f, cz))
    if (topCenter.scale > 16f) {
        val shortName = when (tile.kind) {
            TileKind.START_NEXUS -> "START"
            TileKind.STOCK_EXCHANGE -> "BURSA"
            TileKind.QUARANTINE -> "KARANTINA"
            TileKind.ORBIT_TELEPORT -> "ORBIT"
            TileKind.MARKET_EVENT -> "SINYAL"
            TileKind.DATA_TAX -> "PAJAK"
            TileKind.PROPERTY -> tile.district?.ticker ?: tile.name.take(5)
        }
        labelPaint.color = Color.White.toArgb()
        labelPaint.textSize = (topCenter.scale * 0.13f).coerceIn(9f, 20f)
        drawContext.canvas.nativeCanvas.drawText(shortName, topCenter.x, topCenter.y, labelPaint)

        if (tile.kind == TileKind.PROPERTY) {
            labelPaint.color = accent.toArgb()
            labelPaint.textSize = (topCenter.scale * 0.11f).coerceIn(8f, 17f)
            drawContext.canvas.nativeCanvas.drawText(
                "₡${tile.basePrice}",
                topCenter.x,
                topCenter.y + labelPaint.textSize * 1.15f,
                labelPaint
            )
        }
    }

    if (isSelected) {
        val beamBot = cam.project(Vec3(cx, padHeight, cz))
        val beamTop = cam.project(Vec3(cx, 2.05f + 0.16f * sin(pulsePhase), cz))
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0f), accent.copy(alpha = 0.95f)),
                startY = beamTop.y,
                endY = beamBot.y
            ),
            start = Offset(beamTop.x, beamTop.y),
            end = Offset(beamBot.x, beamBot.y),
            strokeWidth = 5.5f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSkyscraper3D(
    cam: CameraProjector,
    wx: Float,
    wz: Float,
    tile: TileState,
    gameState: GameState,
    pulsePhase: Float
) {
    val ownerColor = tile.ownerId?.let { id ->
        gameState.players.find { it.id == id }?.let { Color(it.colorHex) }
    } ?: ElectricCyan
    val districtColor = tile.district?.let { Color(it.colorHex) } ?: ownerColor
    val alphaDim = if (tile.isMortgaged) 0.35f else 1.0f

    val baseY = 0.09f
    when (tile.buildingLevel) {
        1 -> {
            drawLitBuilding3D(
                cam, wx, wz, 0.25f, 0.25f, baseY, baseY + 0.42f,
                bodyColor = Color(0xFF172C52).copy(alpha = alphaDim),
                accentColor = districtColor.copy(alpha = alphaDim),
                windowRows = 2,
                edgeWidth = 1.7f
            )
        }
        2 -> {
            drawLitBuilding3D(
                cam, wx, wz, 0.29f, 0.29f, baseY, baseY + 0.44f,
                bodyColor = Color(0xFF152647).copy(alpha = alphaDim),
                accentColor = districtColor.copy(alpha = alphaDim),
                windowRows = 2,
                edgeWidth = 1.7f
            )
            drawLitBuilding3D(
                cam, wx, wz, 0.20f, 0.20f, baseY + 0.44f, baseY + 0.84f,
                bodyColor = Color(0xFF1F3866).copy(alpha = alphaDim),
                accentColor = ownerColor.copy(alpha = alphaDim),
                windowRows = 3,
                edgeWidth = 1.9f
            )
        }
        3 -> {
            drawLitBuilding3D(
                cam, wx, wz, 0.31f, 0.31f, baseY, baseY + 0.48f,
                bodyColor = Color(0xFF142442),
                accentColor = districtColor,
                windowRows = 2,
                edgeWidth = 1.8f
            )
            drawLitBuilding3D(
                cam, wx, wz, 0.23f, 0.23f, baseY + 0.48f, baseY + 1.24f,
                bodyColor = Color(0xFF1F3869),
                accentColor = ownerColor,
                windowRows = 5,
                edgeWidth = 2.0f
            )
        }
        else -> {
            drawLitBuilding3D(
                cam, wx, wz, 0.33f, 0.33f, baseY, baseY + 0.52f,
                bodyColor = Color(0xFF172A4D),
                accentColor = districtColor,
                windowRows = 2,
                edgeWidth = 1.8f
            )
            drawLitBuilding3D(
                cam, wx, wz, 0.24f, 0.24f, baseY + 0.52f, baseY + 1.32f,
                bodyColor = Color(0xFF213C73),
                accentColor = ownerColor,
                windowRows = 5,
                edgeWidth = 2.0f
            )
            drawLitBuilding3D(
                cam, wx, wz, 0.14f, 0.14f, baseY + 1.32f, baseY + 1.74f,
                bodyColor = districtColor.copy(alpha = 0.75f),
                accentColor = SolarAmber,
                windowRows = 2,
                edgeWidth = 1.9f
            )
            val spireBase = cam.project(Vec3(wx, baseY + 1.74f, wz))
            val spireTip = cam.project(Vec3(wx, baseY + 2.15f, wz))
            drawLine(
                color = ownerColor.copy(alpha = 0.7f + 0.3f * sin(pulsePhase)),
                start = Offset(spireBase.x, spireBase.y),
                end = Offset(spireTip.x, spireTip.y),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun computeTokenWorldPos(
    player: PlayerState,
    tiles: List<TileState>,
    playersByTile: Map<Int, List<PlayerState>>,
    tokenHop: TokenHopState,
    pulsePhase: Float
): Vec3 {
    val hoverY = 0.28f + 0.05f * sin(pulsePhase + player.id)

    if (tokenHop.playerId == player.id) {
        val fromTile = tiles.getOrElse(tokenHop.fromTileIndex) { tiles.first() }
        val toTile = tiles.getOrElse(tokenHop.toTileIndex) { tiles.first() }
        val fx = (fromTile.gridX - 3f) * TILE_STEP
        val fz = (fromTile.gridZ - 3f) * TILE_STEP
        val tx = (toTile.gridX - 3f) * TILE_STEP
        val tz = (toTile.gridZ - 3f) * TILE_STEP
        val t = tokenHop.hopFraction
        val arcY = hoverY + sin(t * PI.toFloat()) * 0.58f
        return Vec3(
            x = fx + (tx - fx) * t,
            y = arcY,
            z = fz + (tz - fz) * t
        )
    }

    val tile = tiles.getOrElse(player.position) { tiles.first() }
    val peers = playersByTile[player.position].orEmpty()
    val slotIdx = peers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
    val offsetSpread = if (peers.size > 1) {
        val angle = (slotIdx.toFloat() / peers.size) * (2f * PI.toFloat())
        Offset(cos(angle) * 0.22f, sin(angle) * 0.22f)
    } else {
        Offset.Zero
    }
    return Vec3(
        x = (tile.gridX - 3f) * TILE_STEP + offsetSpread.x,
        y = hoverY + (if (tile.buildingLevel > 0) 0.14f else 0f),
        z = (tile.gridZ - 3f) * TILE_STEP + offsetSpread.y
    )
}

private fun DrawScope.drawPlayerToken3D(
    cam: CameraProjector,
    pos: Vec3,
    player: PlayerState,
    isCurrent: Boolean,
    pulsePhase: Float
) {
    val pColor = Color(player.colorHex)
    val shadowProj = cam.project(Vec3(pos.x, 0.09f, pos.z))
    drawCircle(
        color = pColor.copy(alpha = if (isCurrent) 0.48f + 0.22f * sin(pulsePhase) else 0.28f),
        radius = (shadowProj.scale * 0.22f).coerceIn(8f, 30f),
        center = Offset(shadowProj.x, shadowProj.y)
    )

    when (player.tokenShape) {
        TokenShape.CYBER_DRONE, TokenShape.QUANTUM_CUBE -> {
            drawPrism3D(
                cam = cam,
                cx = pos.x,
                cz = pos.z,
                halfW = 0.16f,
                halfD = 0.16f,
                yBottom = pos.y,
                yTop = pos.y + 0.35f,
                topColor = pColor,
                sideColor = pColor.copy(alpha = 0.58f),
                edgeColor = if (isCurrent) Color.White else pColor,
                edgeWidth = if (isCurrent) 2.6f else 1.5f
            )
        }
        TokenShape.HOLO_PRISM, TokenShape.APEX_PYRAMID -> {
            val basePts = listOf(
                Vec3(pos.x - 0.18f, pos.y, pos.z - 0.18f),
                Vec3(pos.x + 0.18f, pos.y, pos.z - 0.18f),
                Vec3(pos.x + 0.18f, pos.y, pos.z + 0.18f),
                Vec3(pos.x - 0.18f, pos.y, pos.z + 0.18f)
            ).map { cam.project(it) }
            val apex = cam.project(Vec3(pos.x, pos.y + 0.46f, pos.z))

            val faces = (0..3).map { i ->
                val next = (i + 1) % 4
                val avgD = (basePts[i].depth + basePts[next].depth + apex.depth) / 3f
                Triple(i, next, avgD)
            }.sortedByDescending { it.third }

            for ((i, next, _) in faces) {
                val tri = Path().apply {
                    moveTo(basePts[i].x, basePts[i].y)
                    lineTo(basePts[next].x, basePts[next].y)
                    lineTo(apex.x, apex.y)
                    close()
                }
                drawPath(tri, color = pColor.copy(alpha = 0.75f))
                drawPath(
                    tri,
                    color = if (isCurrent) Color.White else pColor,
                    style = Stroke(width = if (isCurrent) 2.4f else 1.5f)
                )
            }
        }
    }
}

private fun DrawScope.drawDie3D(
    cam: CameraProjector,
    center: Vec3,
    faceValue: Int,
    spinAngle: Float,
    accent: Color
) {
    val half = 0.25f
    val cosA = cos(spinAngle)
    val sinA = sin(spinAngle)
    val cosB = cos(spinAngle * 0.7f)
    val sinB = sin(spinAngle * 0.7f)

    fun rot(lx: Float, ly: Float, lz: Float): Vec3 {
        val x1 = lx * cosA - lz * sinA
        val z1 = lx * sinA + lz * cosA
        val y2 = ly * cosB - z1 * sinB
        val z2 = ly * sinB + z1 * cosB
        return Vec3(center.x + x1, center.y + y2, center.z + z2)
    }

    val vertices = listOf(
        rot(-half, -half, -half),
        rot(half, -half, -half),
        rot(half, half, -half),
        rot(-half, half, -half),
        rot(-half, -half, half),
        rot(half, -half, half),
        rot(half, half, half),
        rot(-half, half, half)
    ).map { cam.project(it) }

    val cubeFaces = listOf(
        listOf(0, 1, 2, 3),
        listOf(4, 5, 6, 7),
        listOf(0, 1, 5, 4),
        listOf(2, 3, 7, 6),
        listOf(1, 2, 6, 5),
        listOf(0, 3, 7, 4)
    ).map { indices ->
        val avgDepth = indices.sumOf { vertices[it].depth.toDouble() }.toFloat() / 4f
        indices to avgDepth
    }.sortedByDescending { it.second }.takeLast(4)

    for ((indices, _) in cubeFaces) {
        val path = Path().apply {
            moveTo(vertices[indices[0]].x, vertices[indices[0]].y)
            indices.drop(1).forEach { lineTo(vertices[it].x, vertices[it].y) }
            close()
        }
        drawPath(path, color = Color(0xFF15223D))
        drawPath(path, color = accent, style = Stroke(width = 2.2f))
    }

    val topFace = cubeFaces.last().first
    val cx = topFace.sumOf { vertices[it].x.toDouble() }.toFloat() / 4f
    val cy = topFace.sumOf { vertices[it].y.toDouble() }.toFloat() / 4f
    val pipR = (vertices[topFace[0]].scale * 0.036f).coerceIn(2.5f, 6.5f)
    val spread = pipR * 2.3f

    val pipOffsets = when (faceValue) {
        1 -> listOf(Offset.Zero)
        2 -> listOf(Offset(-spread, -spread), Offset(spread, spread))
        3 -> listOf(Offset(-spread, -spread), Offset.Zero, Offset(spread, spread))
        4 -> listOf(Offset(-spread, -spread), Offset(spread, -spread), Offset(-spread, spread), Offset(spread, spread))
        5 -> listOf(Offset(-spread, -spread), Offset(spread, -spread), Offset.Zero, Offset(-spread, spread), Offset(spread, spread))
        else -> listOf(
            Offset(-spread, -spread), Offset(spread, -spread),
            Offset(-spread, 0f), Offset(spread, 0f),
            Offset(-spread, spread), Offset(spread, spread)
        )
    }
    for (p in pipOffsets) {
        drawCircle(color = accent, radius = pipR, center = Offset(cx + p.x, cy + p.y))
    }
}
