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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
fun CalmCard(
    title: String,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: IconKind? = null
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .calmClick(onClick = onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(lerp(p.surface, p.text, 0.06f), p.surface)))
            .border(1.dp, p.outline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            IconBadge(icon)
            Spacer(Modifier.height(12.dp))
        }
        Text(title, color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        if (desc.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(desc, color = p.muted, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
fun IconBadge(kind: IconKind, size: Dp = 40.dp) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(p.accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        SakinaIcon(kind, p.accent, 22.dp)
    }
}

@Composable
fun RoundIconButton(kind: IconKind, desc: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier
            .size(48.dp)
            .calmClick(onClick = onClick)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(p.surface)
                .border(1.dp, p.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            SakinaIcon(kind, p.text, 22.dp)
        }
    }
}

@Composable
fun ScreenTopBar(title: String, backDesc: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIconButton(IconKind.BACK, backDesc, onBack)
        Spacer(Modifier.width(8.dp))
        Text(title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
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
            .background(if (selected) p.accent.copy(alpha = 0.2f) else p.surface)
            .border(1.dp, if (selected) p.accent else p.outline, shape)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) p.text else p.muted,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .calmClick(onClick = onClick)
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (primary) p.accent else p.surface)
            .border(1.dp, if (primary) p.accent else p.outline, shape)
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) p.bg else p.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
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
