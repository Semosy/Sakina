package com.sakina.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos

fun Modifier.calmClick(label: String? = null, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val alpha by animateFloatAsState(if (pressed) 0.78f else 1f, tween(500), label = "press")
    this
        .graphicsLayer { this.alpha = alpha }
        .clickable(
            interactionSource = source,
            indication = null,
            onClickLabel = label,
            role = Role.Button,
            onClick = onClick
        )
}

@Composable
fun CalmCard(title: String, desc: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .calmClick(onClick = onClick)
            .clip(shape)
            .background(p.surface)
            .border(1.dp, p.outline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(desc, color = p.muted, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .calmClick(onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) p.accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(1.dp, if (selected) p.accent else p.outline, shape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = p.text, fontSize = 16.sp)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .calmClick(onClick = onClick)
            .heightIn(min = 56.dp)
            .clip(shape)
            .border(1.dp, p.outline, shape)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = p.text, fontSize = 17.sp)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = LocalPalette.current.muted,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier.padding(top = 8.dp)
    )
}

enum class IconKind { SPEAKER, MUTED, PAUSE, PLAY, CALM, LEVELS }

@Composable
fun BarIcon(kind: IconKind, color: Color, size: Dp = 28.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            IconKind.SPEAKER, IconKind.MUTED -> {
                val body = Path().apply {
                    moveTo(w * 0.10f, h * 0.38f)
                    lineTo(w * 0.28f, h * 0.38f)
                    lineTo(w * 0.48f, h * 0.20f)
                    lineTo(w * 0.48f, h * 0.80f)
                    lineTo(w * 0.28f, h * 0.62f)
                    lineTo(w * 0.10f, h * 0.62f)
                    close()
                }
                drawPath(body, color)
                if (kind == IconKind.SPEAKER) {
                    drawArc(
                        color, -45f, 90f, false,
                        topLeft = Offset(w * 0.30f, h * 0.30f),
                        size = Size(w * 0.40f, h * 0.40f),
                        style = stroke
                    )
                    drawArc(
                        color, -45f, 90f, false,
                        topLeft = Offset(w * 0.16f, h * 0.16f),
                        size = Size(w * 0.68f, h * 0.68f),
                        style = stroke
                    )
                } else {
                    drawLine(color, Offset(w * 0.64f, h * 0.38f), Offset(w * 0.90f, h * 0.62f), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(w * 0.64f, h * 0.62f), Offset(w * 0.90f, h * 0.38f), stroke.width, StrokeCap.Round)
                }
            }
            IconKind.PAUSE -> {
                drawRoundRect(color, Offset(w * 0.24f, h * 0.20f), Size(w * 0.18f, h * 0.60f), CornerRadius(w * 0.05f))
                drawRoundRect(color, Offset(w * 0.58f, h * 0.20f), Size(w * 0.18f, h * 0.60f), CornerRadius(w * 0.05f))
            }
            IconKind.PLAY -> {
                val tri = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.80f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.82f)
                    close()
                }
                drawPath(tri, color)
            }
            IconKind.CALM -> {
                drawCircle(color, radius = w * 0.12f, center = Offset(w / 2f, h / 2f))
                drawCircle(color, radius = w * 0.34f, center = Offset(w / 2f, h / 2f), style = stroke)
            }
            IconKind.LEVELS -> {
                drawLine(color, Offset(w * 0.14f, h * 0.26f), Offset(w * 0.86f, h * 0.26f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(w * 0.14f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(w * 0.14f, h * 0.74f), Offset(w * 0.86f, h * 0.74f), stroke.width, StrokeCap.Round)
                drawCircle(color, w * 0.09f, Offset(w * 0.34f, h * 0.26f))
                drawCircle(color, w * 0.09f, Offset(w * 0.66f, h * 0.50f))
                drawCircle(color, w * 0.09f, Offset(w * 0.44f, h * 0.74f))
            }
        }
    }
}

fun ease(x: Float): Float = ((1 - cos(PI * x.coerceIn(0f, 1f))) / 2).toFloat()

@Composable
fun BreathCircle(
    modifier: Modifier,
    clock: LongState,
    inhaleMs: Long,
    exhaleMs: Long,
    color: Color,
    offsetMs: Long = 0L
) {
    Canvas(modifier) {
        val cycle = inhaleMs + exhaleMs
        val t = (clock.longValue + offsetMs) % cycle
        val e = if (t < inhaleMs) ease(t.toFloat() / inhaleMs) else 1f - ease((t - inhaleMs).toFloat() / exhaleMs)
        val amp = CalmState.amp
        val minScale = 1f - 0.42f * amp
        val scale = minScale + (1f - minScale) * e
        val boost = if (amp == 0f) 0.5f + 0.5f * e else 1f
        val r = size.minDimension / 2f * scale
        drawCircle(color.copy(alpha = 0.10f * boost), radius = r)
        drawCircle(color.copy(alpha = 0.22f * boost), radius = r * 0.82f)
        drawCircle(color.copy(alpha = 0.55f * boost), radius = r * 0.82f, style = Stroke(width = 3.dp.toPx()))
    }
}
