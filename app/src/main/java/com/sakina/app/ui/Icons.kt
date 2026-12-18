package com.sakina.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class IconKind {
    SPEAKER, MUTED, PAUSE, PLAY, CALM, LEVELS,
    BACK, CLOSE, SETTINGS,
    BREATH, SOUNDS, BODY, LOG
}

/**
 * Modern outline icon set drawn on a 24-unit grid: 2-unit rounded strokes,
 * round caps and joins, no sharp corners.
 */
@Composable
fun SakinaIcon(kind: IconKind, color: Color, size: Dp = 24.dp) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val sw = 2f * u
        val line = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        fun seg(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, o(x1, y1), o(x2, y2), sw, StrokeCap.Round)

        when (kind) {
            IconKind.SPEAKER, IconKind.MUTED -> {
                val body = Path().apply {
                    moveTo(3f * u, 9.5f * u)
                    lineTo(7f * u, 9.5f * u)
                    lineTo(12f * u, 5.5f * u)
                    lineTo(12f * u, 18.5f * u)
                    lineTo(7f * u, 14.5f * u)
                    lineTo(3f * u, 14.5f * u)
                    close()
                }
                drawPath(body, color, style = line)
                if (kind == IconKind.SPEAKER) {
                    drawArc(color, -50f, 100f, false, o(8f, 7.5f), Size(9f * u, 9f * u), style = line)
                    drawArc(color, -50f, 100f, false, o(4.5f, 4f), Size(16f * u, 16f * u), style = line)
                } else {
                    seg(16f, 9.5f, 21f, 14.5f)
                    seg(21f, 9.5f, 16f, 14.5f)
                }
            }
            IconKind.PAUSE -> {
                drawRoundRect(color, o(6f, 5f), Size(4f * u, 14f * u), CornerRadius(1.6f * u))
                drawRoundRect(color, o(14f, 5f), Size(4f * u, 14f * u), CornerRadius(1.6f * u))
            }
            IconKind.PLAY -> {
                val tri = Path().apply {
                    moveTo(8f * u, 5f * u)
                    lineTo(19f * u, 12f * u)
                    lineTo(8f * u, 19f * u)
                    close()
                }
                drawPath(tri, color)
                drawPath(tri, color, style = Stroke(width = 2.2f * u, join = StrokeJoin.Round))
            }
            IconKind.CALM -> {
                drawCircle(color, radius = 3f * u, center = o(12f, 12f))
                drawCircle(color, radius = 7.5f * u, center = o(12f, 12f), style = line)
                drawCircle(
                    color, radius = 10.6f * u, center = o(12f, 12f), alpha = 0.35f,
                    style = Stroke(width = 1.5f * u)
                )
            }
            IconKind.LEVELS -> {
                val xs = floatArrayOf(8f, 16f, 11f)
                val ys = floatArrayOf(6.5f, 12f, 17.5f)
                for (i in 0..2) {
                    seg(4f, ys[i], xs[i] - 3.4f, ys[i])
                    seg(xs[i] + 3.4f, ys[i], 20f, ys[i])
                    drawCircle(color, radius = 2.2f * u, center = o(xs[i], ys[i]), style = line)
                }
            }
            IconKind.BACK -> {
                scale(if (rtl) -1f else 1f, 1f, pivot = center) {
                    val chevron = Path().apply {
                        moveTo(14.5f * u, 5.5f * u)
                        lineTo(8f * u, 12f * u)
                        lineTo(14.5f * u, 18.5f * u)
                    }
                    drawPath(chevron, color, style = line)
                }
            }
            IconKind.CLOSE -> {
                seg(6f, 6f, 18f, 18f)
                seg(18f, 6f, 6f, 18f)
            }
            IconKind.SETTINGS -> {
                drawCircle(color, radius = 6.4f * u, center = o(12f, 12f), style = line)
                drawCircle(color, radius = 2.4f * u, center = o(12f, 12f), style = line)
                for (i in 0 until 8) {
                    val a = i * (PI / 4)
                    seg(
                        (12 + 8.9 * cos(a)).toFloat(), (12 + 8.9 * sin(a)).toFloat(),
                        (12 + 10.6 * cos(a)).toFloat(), (12 + 10.6 * sin(a)).toFloat()
                    )
                }
            }
            IconKind.BREATH -> {
                for (y in floatArrayOf(8.5f, 15.5f)) {
                    val wave = Path().apply {
                        moveTo(3f * u, y * u)
                        quadraticTo(6f * u, (y - 4f) * u, 9f * u, y * u)
                        quadraticTo(12f * u, (y + 4f) * u, 15f * u, y * u)
                        quadraticTo(18f * u, (y - 4f) * u, 21f * u, y * u)
                    }
                    drawPath(wave, color, style = line)
                }
            }
            IconKind.SOUNDS -> {
                val xs = floatArrayOf(4f, 8f, 12f, 16f, 20f)
                val hs = floatArrayOf(3f, 6.5f, 9f, 5f, 2.5f)
                for (i in xs.indices) seg(xs[i], 12f - hs[i], xs[i], 12f + hs[i])
            }
            IconKind.BODY -> {
                drawCircle(color, radius = 3.2f * u, center = o(12f, 6.5f), style = line)
                val shoulders = Path().apply {
                    moveTo(5f * u, 20.5f * u)
                    quadraticTo(5f * u, 12.5f * u, 12f * u, 12.5f * u)
                    quadraticTo(19f * u, 12.5f * u, 19f * u, 20.5f * u)
                }
                drawPath(shoulders, color, style = line)
            }
            IconKind.LOG -> {
                drawRoundRect(color, o(5f, 3.5f), Size(14f * u, 17f * u), CornerRadius(3.5f * u), style = line)
                seg(8.5f, 9f, 15.5f, 9f)
                seg(8.5f, 12.5f, 15.5f, 12.5f)
                seg(8.5f, 16f, 12.5f, 16f)
            }
        }
    }
}
