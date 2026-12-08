package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.viewmodel.Camera3DState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val TILE_STEP = 1.08f
const val BOARD_HALF = 3.92f

data class Vec3(val x: Float, val y: Float, val z: Float)

data class ProjectedPoint(val x: Float, val y: Float, val depth: Float, val scale: Float)

data class RenderItem3D(
    val depth: Float,
    val draw: DrawScope.() -> Unit
)

class CameraProjector(
    width: Float,
    height: Float,
    camera: Camera3DState
) {
    private val yaw = (camera.yawDeg * PI / 180.0).toFloat()
    private val pitch = (camera.pitchDeg * PI / 180.0).toFloat()
    private val cosY = cos(yaw)
    private val sinY = sin(yaw)
    private val cosP = cos(pitch)
    private val sinP = sin(pitch)
    private val camDist = 15.2f
    private val scaleBase = min(width, height) * 0.90f * camera.zoom
    private val centerX = width * 0.5f + camera.panX
    private val centerY = height * 0.51f + camera.panY

    fun project(v: Vec3): ProjectedPoint {
        val x1 = v.x * cosY - v.z * sinY
        val z1 = v.x * sinY + v.z * cosY
        val y1 = v.y

        val y2 = y1 * cosP - z1 * sinP
        val z2 = y1 * sinP + z1 * cosP

        val depth = (camDist - z2).coerceAtLeast(2.0f)
        val persp = 1.15f / depth
        val sx = centerX + x1 * persp * scaleBase
        val sy = centerY - y2 * persp * scaleBase
        return ProjectedPoint(sx, sy, depth, persp * scaleBase)
    }
}

fun DrawScope.drawPrism3D(
    cam: CameraProjector,
    cx: Float,
    cz: Float,
    halfW: Float,
    halfD: Float,
    yBottom: Float,
    yTop: Float,
    topColor: Color,
    sideColor: Color,
    edgeColor: Color,
    edgeWidth: Float
) {
    val bot = listOf(
        cam.project(Vec3(cx - halfW, yBottom, cz - halfD)),
        cam.project(Vec3(cx + halfW, yBottom, cz - halfD)),
        cam.project(Vec3(cx + halfW, yBottom, cz + halfD)),
        cam.project(Vec3(cx - halfW, yBottom, cz + halfD))
    )
    val top = listOf(
        cam.project(Vec3(cx - halfW, yTop, cz - halfD)),
        cam.project(Vec3(cx + halfW, yTop, cz - halfD)),
        cam.project(Vec3(cx + halfW, yTop, cz + halfD)),
        cam.project(Vec3(cx - halfW, yTop, cz + halfD))
    )

    val sides = (0..3).map { i ->
        val next = (i + 1) % 4
        val depth = (bot[i].depth + bot[next].depth + top[i].depth + top[next].depth) / 4f
        Triple(i, next, depth)
    }.sortedByDescending { it.third }

    for ((i, next, _) in sides) {
        val shade = if (i % 2 == 0) sideColor else sideColor.copy(alpha = (sideColor.alpha * 0.80f).coerceIn(0f, 1f))
        val path = Path().apply {
            moveTo(bot[i].x, bot[i].y)
            lineTo(bot[next].x, bot[next].y)
            lineTo(top[next].x, top[next].y)
            lineTo(top[i].x, top[i].y)
            close()
        }
        drawPath(path, color = shade)
        drawPath(path, color = edgeColor.copy(alpha = 0.65f), style = Stroke(width = edgeWidth * 0.85f))
    }

    val topPath = Path().apply {
        moveTo(top[0].x, top[0].y)
        top.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(topPath, color = topColor)
    drawPath(topPath, color = edgeColor, style = Stroke(width = edgeWidth))
}

fun DrawScope.drawLitBuilding3D(
    cam: CameraProjector,
    cx: Float,
    cz: Float,
    halfW: Float,
    halfD: Float,
    yBottom: Float,
    yTop: Float,
    bodyColor: Color,
    accentColor: Color,
    windowRows: Int,
    edgeWidth: Float = 1.4f
) {
    drawPrism3D(
        cam = cam,
        cx = cx,
        cz = cz,
        halfW = halfW,
        halfD = halfD,
        yBottom = yBottom,
        yTop = yTop,
        topColor = accentColor.copy(alpha = 0.52f),
        sideColor = bodyColor,
        edgeColor = accentColor.copy(alpha = 0.82f),
        edgeWidth = edgeWidth
    )

    // Glowing horizontal neon window bands around front-facing walls
    val heightSpan = yTop - yBottom
    for (r in 1..windowRows) {
        val wy = yBottom + (r / (windowRows + 1f)) * heightSpan
        val corners = listOf(
            cam.project(Vec3(cx - halfW, wy, cz - halfD)),
            cam.project(Vec3(cx + halfW, wy, cz - halfD)),
            cam.project(Vec3(cx + halfW, wy, cz + halfD)),
            cam.project(Vec3(cx - halfW, wy, cz + halfD))
        )
        val bandAlpha = if (r % 2 == 0) 0.72f else 0.38f
        for (i in 0..3) {
            val next = (i + 1) % 4
            drawLine(
                color = accentColor.copy(alpha = bandAlpha),
                start = androidx.compose.ui.geometry.Offset(corners[i].x, corners[i].y),
                end = androidx.compose.ui.geometry.Offset(corners[next].x, corners[next].y),
                strokeWidth = 1.5f
            )
        }
    }
}
