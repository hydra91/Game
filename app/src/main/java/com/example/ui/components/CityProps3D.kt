package com.example.ui.components

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.domain.model.DistrictId
import com.example.domain.model.GameState
import com.example.domain.model.TileState
import com.example.domain.round2
import com.example.ui.theme.CrimsonDrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSurge
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.SolarAmber
import com.example.ui.viewmodel.BoardBurstFx
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class OuterSkyscraperSpec(
    val x: Float,
    val z: Float,
    val halfW: Float,
    val halfD: Float,
    val height: Float,
    val accent: Color,
    val rows: Int
)

object CityLayoutCatalog {
    val outerTowers: List<OuterSkyscraperSpec> = listOf(
        // North skyline (z < -4.7)
        OuterSkyscraperSpec(-4.2f, -5.1f, 0.42f, 0.42f, 2.35f, ElectricCyan, 5),
        OuterSkyscraperSpec(-2.5f, -5.3f, 0.48f, 0.38f, 3.05f, HyperMagenta, 6),
        OuterSkyscraperSpec(-0.8f, -5.1f, 0.36f, 0.36f, 1.95f, EmeraldSurge, 4),
        OuterSkyscraperSpec(1.1f, -5.4f, 0.50f, 0.44f, 3.25f, SolarAmber, 7),
        OuterSkyscraperSpec(3.1f, -5.0f, 0.40f, 0.40f, 2.45f, QuantumViolet, 5),
        // South skyline (z > 4.7)
        OuterSkyscraperSpec(-3.8f, 5.2f, 0.44f, 0.40f, 2.25f, QuantumViolet, 5),
        OuterSkyscraperSpec(-1.9f, 5.4f, 0.46f, 0.42f, 2.85f, ElectricCyan, 6),
        OuterSkyscraperSpec(0.3f, 5.2f, 0.38f, 0.38f, 1.85f, HyperMagenta, 4),
        OuterSkyscraperSpec(2.4f, 5.3f, 0.48f, 0.44f, 2.95f, EmeraldSurge, 6),
        OuterSkyscraperSpec(4.3f, 5.0f, 0.38f, 0.38f, 2.15f, SolarAmber, 4),
        // West skyline (x < -4.7)
        OuterSkyscraperSpec(-5.2f, -3.2f, 0.42f, 0.44f, 2.75f, SolarAmber, 6),
        OuterSkyscraperSpec(-5.4f, -1.2f, 0.46f, 0.48f, 3.35f, ElectricCyan, 7),
        OuterSkyscraperSpec(-5.1f, 1.1f, 0.38f, 0.38f, 2.10f, HyperMagenta, 4),
        OuterSkyscraperSpec(-5.3f, 3.1f, 0.44f, 0.42f, 2.60f, EmeraldSurge, 5),
        // East skyline (x > 4.7)
        OuterSkyscraperSpec(5.2f, -3.0f, 0.44f, 0.42f, 2.90f, HyperMagenta, 6),
        OuterSkyscraperSpec(5.4f, -0.8f, 0.48f, 0.46f, 3.45f, QuantumViolet, 7),
        OuterSkyscraperSpec(5.1f, 1.4f, 0.38f, 0.40f, 2.20f, ElectricCyan, 4),
        OuterSkyscraperSpec(5.3f, 3.3f, 0.44f, 0.42f, 2.70f, SolarAmber, 5)
    )

    val parkCorners: List<Pair<Float, Float>> = listOf(
        -1.95f to -1.95f,
        1.95f to -1.95f,
        1.95f to 1.95f,
        -1.95f to 1.95f
    )

    val streetLightCoords: List<Triple<Float, Float, Color>> = listOf(
        Triple(-2.3f, 2.66f, DistrictId.BIO.toColor()),
        Triple(0.0f, 2.66f, DistrictId.CYBER.toColor()),
        Triple(2.3f, 2.66f, DistrictId.CYBER.toColor()),
        Triple(-2.66f, 1.8f, DistrictId.QUANTUM.toColor()),
        Triple(-2.66f, -0.2f, DistrictId.QUANTUM.toColor()),
        Triple(-2.66f, -2.0f, DistrictId.ORBITAL.toColor()),
        Triple(-2.0f, -2.66f, DistrictId.ORBITAL.toColor()),
        Triple(0.0f, -2.66f, DistrictId.SOLAR.toColor()),
        Triple(2.1f, -2.66f, DistrictId.SOLAR.toColor()),
        Triple(2.66f, -1.9f, DistrictId.SOLAR.toColor()),
        Triple(2.66f, 0.1f, DistrictId.AETHER.toColor()),
        Triple(2.66f, 2.0f, DistrictId.AETHER.toColor())
    )
}

private fun DistrictId.toColor(): Color = Color(colorHex)

fun DrawScope.drawNeonRoadways(cam: CameraProjector, pulsePhase: Float) {
    // Full roadway circuit band around the board perimeter
    val outerR = 3.74f
    val innerR = 2.66f
    val midR = (outerR + innerR) * 0.5f

    // Inner curb glowing rim
    val innerPts = listOf(
        cam.project(Vec3(-innerR, 0.015f, -innerR)),
        cam.project(Vec3(innerR, 0.015f, -innerR)),
        cam.project(Vec3(innerR, 0.015f, innerR)),
        cam.project(Vec3(-innerR, 0.015f, innerR))
    )
    val innerPath = Path().apply {
        moveTo(innerPts[0].x, innerPts[0].y)
        innerPts.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(innerPath, color = Color(0xFF0E1D38))
    drawPath(innerPath, color = ElectricCyan.copy(alpha = 0.55f), style = Stroke(width = 2.4f))

    // Glowing dashed roadway lane lines along all 4 sides
    val dashCount = 12
    for (edge in 0..3) {
        for (i in 0 until dashCount) {
            if (i % 2 == 1) continue
            val t0 = -midR + (i / dashCount.toFloat()) * (midR * 2f)
            val t1 = -midR + ((i + 0.65f) / dashCount.toFloat()) * (midR * 2f)
            val (a, b) = when (edge) {
                0 -> Vec3(t0, 0.01f, midR) to Vec3(t1, 0.01f, midR)
                1 -> Vec3(midR, 0.01f, t0) to Vec3(midR, 0.01f, t1)
                2 -> Vec3(t0, 0.01f, -midR) to Vec3(t1, 0.01f, -midR)
                else -> Vec3(-midR, 0.01f, t0) to Vec3(-midR, 0.01f, t1)
            }
            val pa = cam.project(a)
            val pb = cam.project(b)
            val glow = 0.55f + 0.25f * sin(pulsePhase + i)
            drawLine(
                color = SolarAmber.copy(alpha = glow),
                start = Offset(pa.x, pa.y),
                end = Offset(pb.x, pb.y),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
    }

    // Elevated Monorail Track Rail (at y = 0.62f, r = 2.46f)
    val monoR = 2.46f
    val monoY = 0.58f
    val railPts = listOf(
        cam.project(Vec3(-monoR, monoY, -monoR)),
        cam.project(Vec3(monoR, monoY, -monoR)),
        cam.project(Vec3(monoR, monoY, monoR)),
        cam.project(Vec3(-monoR, monoY, monoR))
    )
    for (i in 0..3) {
        val next = (i + 1) % 4
        drawLine(
            color = ElectricCyan.copy(alpha = 0.68f),
            start = Offset(railPts[i].x, railPts[i].y),
            end = Offset(railPts[next].x, railPts[next].y),
            strokeWidth = 3.0f
        )
        // Corner support pylon
        val pylonBot = cam.project(
            when (i) {
                0 -> Vec3(-monoR, 0f, -monoR)
                1 -> Vec3(monoR, 0f, -monoR)
                2 -> Vec3(monoR, 0f, monoR)
                else -> Vec3(-monoR, 0f, monoR)
            }
        )
        drawLine(
            color = Color(0xFF284673),
            start = Offset(pylonBot.x, pylonBot.y),
            end = Offset(railPts[i].x, railPts[i].y),
            strokeWidth = 3.5f
        )
    }
}

fun enqueueCityProps3D(
    renderQueue: MutableList<RenderItem3D>,
    cam: CameraProjector,
    gameState: GameState,
    pulsePhase: Float,
    animProgress: Float,
    burstFxList: List<BoardBurstFx>,
    labelPaint: Paint
) {
    // 1. Outer Metropolis Skyscrapers (18 lit towers around perimeter)
    for (tower in CityLayoutCatalog.outerTowers) {
        val depth = cam.project(Vec3(tower.x, tower.height * 0.45f, tower.z)).depth + 0.5f
        renderQueue.add(
            RenderItem3D(depth) {
                drawLitBuilding3D(
                    cam = cam,
                    cx = tower.x,
                    cz = tower.z,
                    halfW = tower.halfW,
                    halfD = tower.halfD,
                    yBottom = -0.32f,
                    yTop = tower.height,
                    bodyColor = Color(0xFF0E1A33),
                    accentColor = tower.accent,
                    windowRows = tower.rows,
                    edgeWidth = 1.4f
                )
                // Rooftop beacon light
                val tip = cam.project(Vec3(tower.x, tower.height + 0.35f, tower.z))
                val roof = cam.project(Vec3(tower.x, tower.height, tower.z))
                drawLine(tower.accent.copy(alpha = 0.7f), Offset(roof.x, roof.y), Offset(tip.x, tip.y), strokeWidth = 2f)
                drawCircle(
                    color = tower.accent.copy(alpha = 0.5f + 0.45f * sin(pulsePhase + tower.x)),
                    radius = (tip.scale * 0.045f).coerceIn(2.5f, 6f),
                    center = Offset(tip.x, tip.y)
                )
            }
        )
    }

    // 2. Central Financial Twin Spires & Skybridge
    val spireADepth = cam.project(Vec3(-0.62f, 0.9f, -0.78f)).depth
    val spireBDepth = cam.project(Vec3(0.62f, 0.9f, -0.78f)).depth
    renderQueue.add(
        RenderItem3D(spireADepth) {
            drawLitBuilding3D(
                cam = cam, cx = -0.62f, cz = -0.78f,
                halfW = 0.30f, halfD = 0.30f, yBottom = 0.02f, yTop = 1.85f,
                bodyColor = Color(0xFF15284D), accentColor = ElectricCyan, windowRows = 5, edgeWidth = 1.8f
            )
        }
    )
    renderQueue.add(
        RenderItem3D(spireBDepth) {
            drawLitBuilding3D(
                cam = cam, cx = 0.62f, cz = -0.78f,
                halfW = 0.30f, halfD = 0.30f, yBottom = 0.02f, yTop = 2.05f,
                bodyColor = Color(0xFF1A254B), accentColor = HyperMagenta, windowRows = 6, edgeWidth = 1.8f
            )
            // Skybridge connecting Twin Spires
            drawPrism3D(
                cam = cam, cx = 0f, cz = -0.78f,
                halfW = 0.42f, halfD = 0.14f, yBottom = 1.15f, yTop = 1.32f,
                topColor = SolarAmber.copy(alpha = 0.75f),
                sideColor = Color(0xFF1E335E),
                edgeColor = ElectricCyan,
                edgeWidth = 1.5f
            )
        }
    )

    // 3. Hologram Parks (4 lush neon cyber-parks inside corners)
    for ((idx, coord) in CityLayoutCatalog.parkCorners.withIndex()) {
        val (px, pz) = coord
        val depth = cam.project(Vec3(px, 0.18f, pz)).depth
        renderQueue.add(
            RenderItem3D(depth) {
                drawPrism3D(
                    cam = cam, cx = px, cz = pz,
                    halfW = 0.44f, halfD = 0.44f, yBottom = 0.02f, yTop = 0.08f,
                    topColor = EmeraldSurge.copy(alpha = 0.38f),
                    sideColor = Color(0xFF0A2E25),
                    edgeColor = EmeraldSurge,
                    edgeWidth = 1.6f
                )
                // Glowing cyber-tree pods
                val treeOffsets = listOf(-0.20f to -0.18f, 0.20f to 0.18f, -0.18f to 0.20f)
                for ((ox, oz) in treeOffsets) {
                    drawPrism3D(
                        cam = cam, cx = px + ox, cz = pz + oz,
                        halfW = 0.09f, halfD = 0.09f, yBottom = 0.08f, yTop = 0.34f + (idx % 2) * 0.06f,
                        topColor = EmeraldSurge.copy(alpha = 0.85f),
                        sideColor = Color(0xFF0F6B4B),
                        edgeColor = Color(0xFF69F0AE),
                        edgeWidth = 1.2f
                    )
                }
                // Central holo fountain
                val fBot = cam.project(Vec3(px, 0.08f, pz))
                val fTop = cam.project(Vec3(px, 0.42f + 0.08f * sin(pulsePhase + idx), pz))
                drawLine(ElectricCyan.copy(alpha = 0.85f), Offset(fBot.x, fBot.y), Offset(fTop.x, fTop.y), strokeWidth = 3f, cap = StrokeCap.Round)
            }
        )
    }

    // 4. Colorful Streetlights lining the roadway
    for ((idx, light) in CityLayoutCatalog.streetLightCoords.withIndex()) {
        val (lx, lz, lColor) = light
        val depth = cam.project(Vec3(lx, 0.25f, lz)).depth
        renderQueue.add(
            RenderItem3D(depth) {
                val pBot = cam.project(Vec3(lx, 0.02f, lz))
                val pTop = cam.project(Vec3(lx, 0.38f, lz))
                drawLine(Color(0xFF54729E), Offset(pBot.x, pBot.y), Offset(pTop.x, pTop.y), strokeWidth = 2.2f)
                val glow = 0.65f + 0.3f * sin(pulsePhase + idx * 0.6f)
                drawCircle(
                    color = lColor.copy(alpha = glow),
                    radius = (pTop.scale * 0.048f).coerceIn(3f, 7f),
                    center = Offset(pTop.x, pTop.y)
                )
            }
        )
    }

    // 5. Neon Holo-Billboards displaying live stock & FX signs
    val billboardCoords = listOf(
        Triple(-1.55f, 0.35f, 0),
        Triple(1.55f, 0.35f, 1),
        Triple(0f, 1.85f, 2)
    )
    for ((bx, bz, stockIdx) in billboardCoords) {
        val stock = gameState.stocks.getOrNull(stockIdx) ?: continue
        val bColor = Color(stock.district.colorHex)
        val depth = cam.project(Vec3(bx, 0.6f, bz)).depth
        renderQueue.add(
            RenderItem3D(depth) {
                val pBot = cam.project(Vec3(bx, 0.02f, bz))
                val pTop = cam.project(Vec3(bx, 0.72f, bz))
                drawLine(bColor.copy(alpha = 0.7f), Offset(pBot.x, pBot.y), Offset(pTop.x, pTop.y), strokeWidth = 2.6f)

                val boardW = (pTop.scale * 0.36f).coerceIn(34f, 68f)
                val boardH = boardW * 0.44f
                drawRect(
                    color = Color(0xFF0A1429).copy(alpha = 0.92f),
                    topLeft = Offset(pTop.x - boardW * 0.5f, pTop.y - boardH * 0.5f),
                    size = androidx.compose.ui.geometry.Size(boardW, boardH)
                )
                drawRect(
                    color = bColor,
                    topLeft = Offset(pTop.x - boardW * 0.5f, pTop.y - boardH * 0.5f),
                    size = androidx.compose.ui.geometry.Size(boardW, boardH),
                    style = Stroke(width = 2f)
                )
                val signColor = if (stock.changePercent >= 0.0) EmeraldSurge else CrimsonDrop
                labelPaint.color = signColor.toArgb()
                labelPaint.textSize = (boardH * 0.52f).coerceIn(8f, 16f)
                drawContext.canvas.nativeCanvas.drawText(
                    "${stock.ticker} ₡${stock.currentPrice.toInt()}",
                    pTop.x,
                    pTop.y + labelPaint.textSize * 0.34f,
                    labelPaint
                )
            }
        )
    }

    // 6. Moving Elevated Monorail Train (3 connected neon cars looping around monoR = 2.46f)
    val monoR = 2.46f
    for (carIdx in 0..2) {
        val t = (animProgress - carIdx * 0.028f + 1f) % 1f
        val pos = pointOnSquareLoop(t, monoR, 0.64f)
        val carColor = if (carIdx == 0) ElectricCyan else HyperMagenta
        val depth = cam.project(pos).depth - 0.08f
        renderQueue.add(
            RenderItem3D(depth) {
                drawPrism3D(
                    cam = cam, cx = pos.x, cz = pos.z,
                    halfW = 0.14f, halfD = 0.14f, yBottom = pos.y - 0.05f, yTop = pos.y + 0.11f,
                    topColor = carColor, sideColor = Color(0xFF1A2D54), edgeColor = Color.White, edgeWidth = 1.6f
                )
            }
        )
    }

    // 7. Flying Hover-Cars & Patrol Drones
    val flyerSpecs = listOf(
        Triple(3.2f, 1.05f, ElectricCyan),
        Triple(3.2f, 1.32f, HyperMagenta),
        Triple(1.8f, 1.55f, SolarAmber),
        Triple(3.9f, 1.48f, EmeraldSurge)
    )
    flyerSpecs.forEachIndexed { idx, (radius, alt, fColor) ->
        val speedOffset = (animProgress * (if (idx % 2 == 0) 1.5f else -1.2f) + idx * 0.27f + 4f) % 1f
        val pos = pointOnSquareLoop(speedOffset, radius, alt + 0.08f * sin(pulsePhase + idx))
        val trailPos = pointOnSquareLoop((speedOffset - 0.03f + 1f) % 1f, radius, pos.y)
        val depth = cam.project(pos).depth - 0.12f
        renderQueue.add(
            RenderItem3D(depth) {
                val pHead = cam.project(pos)
                val pTail = cam.project(trailPos)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(fColor.copy(alpha = 0f), fColor),
                        start = Offset(pTail.x, pTail.y),
                        end = Offset(pHead.x, pHead.y)
                    ),
                    start = Offset(pTail.x, pTail.y),
                    end = Offset(pHead.x, pHead.y),
                    strokeWidth = 4.2f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White,
                    radius = (pHead.scale * 0.038f).coerceIn(2.5f, 5.5f),
                    center = Offset(pHead.x, pHead.y)
                )
            }
        )
    }

    // Orbiting Patrol Drones around Central Twin Spires
    for (d in 0..2) {
        val angle = pulsePhase + d * (2f * PI.toFloat() / 3f)
        val dx = cos(angle) * 1.25f
        val dz = -0.65f + sin(angle) * 0.95f
        val dy = 1.68f + 0.12f * sin(pulsePhase * 2f + d)
        val dPos = Vec3(dx, dy, dz)
        val depth = cam.project(dPos).depth - 0.15f
        renderQueue.add(
            RenderItem3D(depth) {
                val p = cam.project(dPos)
                val pGround = cam.project(Vec3(dx, 0.05f, dz))
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(ElectricCyan.copy(alpha = 0.35f), Color.Transparent),
                        startY = p.y,
                        endY = pGround.y
                    ),
                    start = Offset(p.x, p.y),
                    end = Offset(pGround.x, pGround.y),
                    strokeWidth = 2.0f
                )
                drawCircle(
                    color = QuantumViolet,
                    radius = (p.scale * 0.045f).coerceIn(3.5f, 7f),
                    center = Offset(p.x, p.y)
                )
                drawCircle(
                    color = ElectricCyan,
                    radius = (p.scale * 0.022f).coerceIn(2f, 3.5f),
                    center = Offset(p.x, p.y)
                )
            }
        )
    }

    // 8. Ambient Floating Data Particles
    val particleColors = listOf(ElectricCyan, HyperMagenta, EmeraldSurge, SolarAmber, QuantumViolet)
    for (pIdx in 0 until 20) {
        val angle = pIdx * 1.37f
        val r = 1.6f + (pIdx % 5) * 0.85f
        val px = cos(angle) * r
        val pz = sin(angle) * r
        val rise = ((animProgress * 2f + pIdx * 0.17f) % 1f)
        val py = 0.25f + rise * 2.4f
        val pt = Vec3(px, py, pz)
        val proj = cam.project(pt)
        val pColor = particleColors[pIdx % particleColors.size]
        renderQueue.add(
            RenderItem3D(proj.depth) {
                val alpha = sin(rise * PI.toFloat()).coerceIn(0f, 1f) * 0.78f
                drawCircle(
                    color = pColor.copy(alpha = alpha),
                    radius = (proj.scale * 0.025f).coerceIn(2f, 4.5f),
                    center = Offset(proj.x, proj.y)
                )
            }
        )
    }

    // 9. Transaction Light Burst FX on active tiles
    val now = System.currentTimeMillis()
    for (burst in burstFxList) {
        val elapsed = (now - burst.createdAtMs).coerceAtLeast(0L)
        if (elapsed > 1650L) continue
        val progress = elapsed / 1650f
        val tile = gameState.tiles.find { it.index == burst.tileIndex } ?: continue
        val wx = (tile.gridX - 3f) * TILE_STEP
        val wz = (tile.gridZ - 3f) * TILE_STEP
        val bColor = Color(burst.colorHex)
        val depth = cam.project(Vec3(wx, 0.5f, wz)).depth - 0.3f

        renderQueue.add(
            RenderItem3D(depth) {
                val ringR = 0.25f + progress * 0.95f
                val alpha = (1f - progress).coerceIn(0f, 1f)
                val ringPts = (0..11).map { k ->
                    val a = (k / 12f) * 2f * PI.toFloat()
                    cam.project(Vec3(wx + cos(a) * ringR, 0.12f + progress * 0.45f, wz + sin(a) * ringR))
                }
                val ringPath = Path().apply {
                    moveTo(ringPts[0].x, ringPts[0].y)
                    ringPts.drop(1).forEach { lineTo(it.x, it.y) }
                    close()
                }
                drawPath(ringPath, color = bColor.copy(alpha = alpha), style = Stroke(width = 4.5f * alpha + 1f))

                // Upward burst sparks
                for (s in 0..7) {
                    val sa = (s / 8f) * 2f * PI.toFloat()
                    val sr = progress * 0.55f
                    val sy = 0.15f + progress * (1.1f + (s % 3) * 0.35f)
                    val sp = cam.project(Vec3(wx + cos(sa) * sr, sy, wz + sin(sa) * sr))
                    drawCircle(
                        color = bColor.copy(alpha = alpha),
                        radius = (sp.scale * 0.042f).coerceIn(3f, 7f),
                        center = Offset(sp.x, sp.y)
                    )
                }
            }
        )
    }
}

fun DrawScope.drawCornerLandmark3D(
    cam: CameraProjector,
    tile: TileState,
    pulsePhase: Float
) {
    val cx = (tile.gridX - 3f) * TILE_STEP
    val cz = (tile.gridZ - 3f) * TILE_STEP
    when (tile.kind) {
        com.example.domain.model.TileKind.START_NEXUS -> {
            // Neon Gateway Arch
            drawPrism3D(cam, cx - 0.28f, cz, 0.08f, 0.08f, 0.08f, 0.72f, EmeraldSurge, Color(0xFF0E3B2B), EmeraldSurge, 1.5f)
            drawPrism3D(cam, cx + 0.28f, cz, 0.08f, 0.08f, 0.08f, 0.72f, EmeraldSurge, Color(0xFF0E3B2B), EmeraldSurge, 1.5f)
            drawPrism3D(cam, cx, cz, 0.36f, 0.10f, 0.72f, 0.86f, EmeraldSurge, Color(0xFF134D38), Color.White, 1.6f)
        }
        com.example.domain.model.TileKind.STOCK_EXCHANGE -> {
            // Golden Pyramid Beacon
            val top = cam.project(Vec3(cx, 0.92f + 0.06f * sin(pulsePhase), cz))
            val base = listOf(
                cam.project(Vec3(cx - 0.28f, 0.08f, cz - 0.28f)),
                cam.project(Vec3(cx + 0.28f, 0.08f, cz - 0.28f)),
                cam.project(Vec3(cx + 0.28f, 0.08f, cz + 0.28f)),
                cam.project(Vec3(cx - 0.28f, 0.08f, cz + 0.28f))
            )
            for (i in 0..3) {
                val n = (i + 1) % 4
                val tri = Path().apply {
                    moveTo(base[i].x, base[i].y)
                    lineTo(base[n].x, base[n].y)
                    lineTo(top.x, top.y)
                    close()
                }
                drawPath(tri, color = SolarAmber.copy(alpha = 0.55f))
                drawPath(tri, color = SolarAmber, style = Stroke(width = 1.8f))
            }
        }
        com.example.domain.model.TileKind.QUARANTINE -> {
            // Crimson Laser Cage
            val corners = listOf(-0.26f to -0.26f, 0.26f to -0.26f, 0.26f to 0.26f, -0.26f to 0.26f)
            corners.forEach { (ox, oz) ->
                val pB = cam.project(Vec3(cx + ox, 0.08f, cz + oz))
                val pT = cam.project(Vec3(cx + ox, 0.65f, cz + oz))
                drawLine(CrimsonDrop.copy(alpha = 0.85f), Offset(pB.x, pB.y), Offset(pT.x, pT.y), strokeWidth = 2.4f)
            }
            val topPts = corners.map { (ox, oz) -> cam.project(Vec3(cx + ox, 0.65f, cz + oz)) }
            val cageTop = Path().apply {
                moveTo(topPts[0].x, topPts[0].y)
                topPts.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(cageTop, color = CrimsonDrop, style = Stroke(width = 2.0f))
        }
        com.example.domain.model.TileKind.ORBIT_TELEPORT -> {
            // Violet Floating Portal Ring
            val hover = 0.52f + 0.08f * sin(pulsePhase)
            val pts = (0..9).map { k ->
                val a = (k / 10f) * 2f * PI.toFloat()
                cam.project(Vec3(cx + cos(a) * 0.28f, hover + sin(a) * 0.14f, cz + sin(a) * 0.28f))
            }
            val ring = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(ring, color = QuantumViolet, style = Stroke(width = 3.2f))
        }
        else -> Unit
    }
}

private fun pointOnSquareLoop(tNorm: Float, halfSize: Float, y: Float): Vec3 {
    val t = ((tNorm % 1f) + 1f) % 1f
    val segment = t * 4f
    return when {
        segment < 1f -> {
            val u = segment
            Vec3(-halfSize + u * (halfSize * 2f), y, halfSize)
        }
        segment < 2f -> {
            val u = segment - 1f
            Vec3(halfSize, y, halfSize - u * (halfSize * 2f))
        }
        segment < 3f -> {
            val u = segment - 2f
            Vec3(halfSize - u * (halfSize * 2f), y, -halfSize)
        }
        else -> {
            val u = segment - 3f
            Vec3(-halfSize, y, -halfSize + u * (halfSize * 2f))
        }
    }
}
