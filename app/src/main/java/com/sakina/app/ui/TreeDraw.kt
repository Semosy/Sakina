package com.sakina.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.R
import kotlinx.coroutines.delay

private enum class TreePhase { INTRO, DRAW }

private fun smoothPath(pts: List<Offset>): Path {
    val path = Path()
    if (pts.isEmpty()) return path
    path.moveTo(pts[0].x, pts[0].y)
    if (pts.size == 1) {
        path.lineTo(pts[0].x + 0.1f, pts[0].y)
        return path
    }
    for (i in 1 until pts.size - 1) {
        val mx = (pts[i].x + pts[i + 1].x) / 2f
        val my = (pts[i].y + pts[i + 1].y) / 2f
        path.quadraticTo(pts[i].x, pts[i].y, mx, my)
    }
    path.lineTo(pts.last().x, pts.last().y)
    return path
}

@Composable
fun TreeActivity(onClose: () -> Unit) {
    val p = LocalPalette.current
    var phase by remember { mutableStateOf(TreePhase.INTRO) }
    when (phase) {
        TreePhase.INTRO -> {
            val clock = rememberClock()
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.tree_intro),
                            color = p.text,
                            fontSize = 24.sp,
                            lineHeight = 36.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(32.dp))
                        BreathCircle(Modifier.size(96.dp), clock, 4000L, 6000L, p.accent)
                    }
                }
                QuietButton(stringResource(R.string.tree_start), { phase = TreePhase.DRAW }, primary = true)
            }
        }
        TreePhase.DRAW -> TreePad(onClose)
    }
}

private fun partial(pts: List<Offset>, f: Float): List<Offset> {
    if (pts.size < 2 || f >= 1f) return pts
    if (f <= 0f) return emptyList()
    val pos = f * (pts.size - 1)
    val i = pos.toInt().coerceIn(0, pts.size - 2)
    val t = pos - i
    val out = ArrayList<Offset>(i + 2)
    for (k in 0..i) out.add(pts[k])
    out.add(Offset(pts[i].x + (pts[i + 1].x - pts[i].x) * t, pts[i].y + (pts[i + 1].y - pts[i].y) * t))
    return out
}

private fun statusFor(kind: MoveKind): Int = when (kind) {
    MoveKind.EXTEND -> R.string.tree_mv_extend
    MoveKind.FORK -> R.string.tree_mv_fork
    MoveKind.SHOOT -> R.string.tree_mv_shoot
    MoveKind.LEAVES -> R.string.tree_mv_leaves
    MoveKind.ROOT -> R.string.tree_mv_root
}

@Composable
private fun TreePad(onClose: () -> Unit) {
    val p = LocalPalette.current
    val strokes = remember { mutableStateListOf<TStroke>() }
    val live = remember { mutableStateListOf<Offset>() }
    val mind = remember { TreeMind() }
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    var version by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var companion by remember { mutableStateOf(true) }
    var active by remember { mutableStateOf<TStroke?>(null) }
    var status by remember { mutableStateOf<Int?>(null) }
    var finalLeaves by remember { mutableStateOf<List<LeafPt>>(emptyList()) }
    val progress = remember { Animatable(0f) }
    val leafAlpha = remember { Animatable(0f) }
    val drawing by remember { derivedStateOf { live.isNotEmpty() } }

    // Turn taking: when the person pauses, the companion joins in with one move at a time. It reads the whole
    // drawing before each move, so every move depends on what is already there. Drawing again hands the turn back.
    LaunchedEffect(version, drawing, finished, companion) {
        active = null
        status = null
        val still = CalmState.amp == 0f
        if (finished) {
            leafAlpha.animateTo(1f, tween(if (still) 1 else 3500))
            return@LaunchedEffect
        }
        leafAlpha.snapTo(0f)
        if (drawing || !companion || strokes.isEmpty()) return@LaunchedEffect
        delay(2500)
        var made = 0
        while (made < MAX_TURNS) {
            while (CalmState.paused) delay(300)
            val mv = mind.nextMove(strokes.toList(), padSize.width.toFloat(), padSize.height.toFloat()) ?: break
            status = statusFor(mv.kind)
            active = mv.stroke
            progress.snapTo(0f)
            progress.animateTo(1f, tween(if (still) 1 else if (mv.kind == MoveKind.LEAVES) 1200 else 2200))
            strokes.add(mv.stroke)
            active = null
            made++
            delay(if (still) 800 else 2200)
        }
        status = null
    }

    val shape = RoundedCornerShape(24.dp)
    val branchColor = lerp(p.muted, Color(0xFF9A7B5C), 0.55f)
    val engineColor = lerp(p.text, p.accent, 0.55f).copy(alpha = 0.9f)
    val ink by animateColorAsState(if (finished) branchColor else p.text.copy(alpha = 0.9f), tween(1500), label = "ink")
    val eng by animateColorAsState(if (finished) branchColor else engineColor, tween(1500), label = "eng")
    val leafColors = listOf(
        p.accent,
        lerp(p.accent, Color(0xFF86A992), 0.5f),
        lerp(p.accent, p.text, 0.35f)
    )
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(
                    when {
                        finished -> R.string.tree_grown
                        status != null -> status!!
                        else -> R.string.tree_hint
                    }
                ),
                color = p.muted,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            )
            if (!finished) {
                Chip(stringResource(R.string.tree_companion), companion) { companion = !companion }
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(shape)
                .background(p.surface)
                .border(1.dp, p.outline, shape)
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { padSize = it }
                    .pointerInput(finished) {
                        if (finished) return@pointerInput
                        detectDragGestures(
                            onDragStart = { o ->
                                live.clear()
                                live.add(o)
                            },
                            onDragEnd = {
                                if (live.isNotEmpty()) strokes.add(TStroke(live.toList(), false))
                                live.clear()
                                version++
                            },
                            onDragCancel = { live.clear() },
                            onDrag = { change: PointerInputChange, _: Offset ->
                                change.consume()
                                live.add(change.position)
                            }
                        )
                    }
            ) {
                val basePx = 5.dp.toPx()
                val minW = 1.5.dp.toPx()
                fun drawLeaves(list: List<LeafPt>, alpha: Float) {
                    for (l in list) {
                        drawCircle(
                            leafColors[l.tone].copy(alpha = l.a * alpha * 0.85f),
                            l.r,
                            Offset(l.x, l.y)
                        )
                    }
                }
                for (s in strokes) {
                    if (s.pts.isEmpty()) {
                        drawLeaves(s.leaves, 1f)
                    } else {
                        drawPath(
                            smoothPath(s.pts),
                            if (s.byEngine) eng else ink,
                            style = Stroke(
                                width = (s.width * basePx).coerceAtLeast(minW),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
                val a = active
                if (a != null) {
                    val f = ease(progress.value)
                    if (a.pts.isEmpty()) {
                        drawLeaves(a.leaves, f)
                    } else {
                        val part = partial(a.pts, f)
                        if (part.size >= 2) {
                            drawPath(
                                smoothPath(part),
                                eng,
                                style = Stroke(
                                    width = (a.width * basePx).coerceAtLeast(minW),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
                if (live.isNotEmpty()) {
                    drawPath(
                        smoothPath(live.toList()),
                        ink,
                        style = Stroke(width = basePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                val la = leafAlpha.value
                if (la > 0f) drawLeaves(finalLeaves, la)
            }
        }
        if (!finished) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton(
                    stringResource(R.string.tree_undo),
                    {
                        if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                        version++
                    },
                    Modifier.weight(1f)
                )
                QuietButton(
                    stringResource(R.string.tree_clear),
                    {
                        strokes.clear()
                        version++
                    },
                    Modifier.weight(1f)
                )
                QuietButton(
                    stringResource(R.string.tree_finish),
                    {
                        finalLeaves = mind.tipLeaves(
                            strokes.toList(),
                            padSize.width.toFloat(),
                            padSize.height.toFloat()
                        )
                        finished = true
                    },
                    Modifier.weight(1f),
                    primary = true
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton(
                    stringResource(R.string.tree_again),
                    {
                        strokes.clear()
                        finalLeaves = emptyList()
                        finished = false
                        version++
                    },
                    Modifier.weight(1f)
                )
                QuietButton(stringResource(R.string.sess_done), onClose, Modifier.weight(1f), primary = true)
            }
        }
    }
}

private const val MAX_TURNS = 10
