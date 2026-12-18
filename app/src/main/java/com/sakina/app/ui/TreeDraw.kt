package com.sakina.app.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class TreePhase { INTRO, DRAW, GROW }

private class Branch(
    val x1: Float, val y1: Float, val x2: Float, val y2: Float,
    val width: Float, val depth: Int
)

private class Leaf(val x: Float, val y: Float, val r: Float, val tone: Int, val a: Float)

private class TreeModel(
    val branches: List<Branch>,
    val leaves: List<Leaf>,
    val baseX: Float,
    val baseY: Float,
    val crown: Offset,
    val crownR: Float
)

private class TreeSeed(val baseX: Float, val spread: Float, val height: Float, val lean: Float, val seed: Int)

private const val MAX_DEPTH = 7
private const val GROW_MS = 9000f

/** Reads the shape of the person's drawing: where it stands, how tall, how wide, which way it leans. */
private fun seedFrom(strokes: List<List<Offset>>, w: Float, h: Float): TreeSeed {
    val pts = strokes.flatten()
    if (pts.size < 2 || w <= 0f || h <= 0f) return TreeSeed(0.5f, 0.6f, 0.62f, 0f, 7)
    val minX = pts.minOf { it.x }
    val maxX = pts.maxOf { it.x }
    val minY = pts.minOf { it.y }
    val maxY = pts.maxOf { it.y }
    val rangeY = (maxY - minY).coerceAtLeast(1f)
    val low = pts.filter { it.y >= maxY - 0.15f * rangeY }
    val high = pts.filter { it.y <= minY + 0.4f * rangeY }
    val baseX = (low.map { it.x }.average().toFloat() / w).coerceIn(0.2f, 0.8f)
    val crownX = high.map { it.x }.average().toFloat() / w
    val lean = (crownX - baseX).coerceIn(-0.25f, 0.25f)
    val height = (rangeY / h).coerceIn(0.4f, 0.92f)
    val spread = ((maxX - minX) / w).coerceIn(0.35f, 0.95f)
    val seed = pts.size * 31 + maxX.toInt() * 7 + minY.toInt() * 13
    return TreeSeed(baseX, spread, height, lean, seed)
}

/** Builds a complete, balanced tree that follows the person's drawing (position, height, spread, lean). */
private fun buildTree(s: TreeSeed, w: Float, h: Float): TreeModel {
    val rnd = Random(s.seed)
    val branches = ArrayList<Branch>()
    val leaves = ArrayList<Leaf>()
    val baseX = s.baseX * w
    val baseY = h * 0.9f
    val trunkLen = h * s.height * 0.3f
    val trunkW = (w * 0.05f).coerceIn(10f, 40f)
    val spreadAng = 0.32f + s.spread * 0.45f

    fun grow(x: Float, y: Float, ang: Float, len: Float, wid: Float, depth: Int) {
        val x2 = x + sin(ang) * len
        val y2 = y - cos(ang) * len
        branches.add(Branch(x, y, x2, y2, wid, depth))
        if (depth >= MAX_DEPTH) {
            val n = 3 + rnd.nextInt(3)
            for (i in 0 until n) {
                leaves.add(
                    Leaf(
                        x2 + (rnd.nextFloat() - 0.5f) * w * 0.07f,
                        y2 + (rnd.nextFloat() - 0.5f) * w * 0.07f,
                        w * (0.018f + rnd.nextFloat() * 0.022f),
                        rnd.nextInt(3),
                        0.5f + rnd.nextFloat() * 0.4f
                    )
                )
            }
            return
        }
        val kids = if (depth == 0 || (depth in 1..3 && rnd.nextFloat() < 0.5f)) 3 else 2
        for (k in 0 until kids) {
            val side = if (kids == 2) (if (k == 0) -1f else 1f) else (k - 1).toFloat()
            val a = ang + side * spreadAng * (0.7f + rnd.nextFloat() * 0.5f) + (rnd.nextFloat() - 0.5f) * 0.2f
            grow(x2, y2, a, len * (0.72f + rnd.nextFloat() * 0.08f), wid * 0.68f, depth + 1)
        }
    }
    grow(baseX, baseY, s.lean * 1.2f, trunkLen, trunkW, 0)

    var minX = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    for (b in branches) {
        minX = minOf(minX, b.x1, b.x2)
        maxX = maxOf(maxX, b.x1, b.x2)
        minY = minOf(minY, b.y1, b.y2)
    }
    for (l in leaves) {
        minX = minOf(minX, l.x - l.r)
        maxX = maxOf(maxX, l.x + l.r)
        minY = minOf(minY, l.y - l.r)
    }
    val bw = (maxX - minX).coerceAtLeast(1f)
    val bh = (baseY - minY).coerceAtLeast(1f)
    val f = minOf(1f, w * 0.9f / bw, (baseY - h * 0.05f) / bh)
    val nMinX = baseX + (minX - baseX) * f
    val nMaxX = baseX + (maxX - baseX) * f
    val shift = when {
        nMinX < w * 0.04f -> w * 0.04f - nMinX
        nMaxX > w * 0.96f -> w * 0.96f - nMaxX
        else -> 0f
    }
    fun tx(x: Float) = baseX + (x - baseX) * f + shift
    fun ty(y: Float) = baseY + (y - baseY) * f

    val sb = branches.map { Branch(tx(it.x1), ty(it.y1), tx(it.x2), ty(it.y2), it.width * f, it.depth) }
    val sl = leaves.map { Leaf(tx(it.x), ty(it.y), it.r * f.coerceAtLeast(0.7f), it.tone, it.a) }
    val top = ty(minY)
    val crown = Offset((nMinX + nMaxX) / 2f + shift, top + (baseY - top) * 0.3f)
    return TreeModel(sb, sl, baseX + shift, baseY, crown, (nMaxX - nMinX) * 0.6f)
}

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
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    var seed by remember { mutableStateOf<TreeSeed?>(null) }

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

        TreePhase.DRAW -> {
            val live = remember { mutableStateListOf<Offset>() }
            val shape = RoundedCornerShape(24.dp)
            val ink = p.text.copy(alpha = 0.9f)
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.tree_hint), color = p.muted, fontSize = 15.sp, lineHeight = 22.sp)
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
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { o ->
                                        live.clear()
                                        live.add(o)
                                    },
                                    onDragEnd = {
                                        if (live.isNotEmpty()) strokes.add(live.toList())
                                        live.clear()
                                    },
                                    onDragCancel = { live.clear() },
                                    onDrag = { change: PointerInputChange, _: Offset ->
                                        change.consume()
                                        live.add(change.position)
                                    }
                                )
                            }
                    ) {
                        val st = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        for (s in strokes) drawPath(smoothPath(s), ink, style = st)
                        if (live.isNotEmpty()) drawPath(smoothPath(live.toList()), ink, style = st)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuietButton(
                        stringResource(R.string.tree_undo),
                        { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        Modifier.weight(1f)
                    )
                    QuietButton(stringResource(R.string.tree_clear), { strokes.clear() }, Modifier.weight(1f))
                    QuietButton(
                        stringResource(R.string.tree_finish),
                        {
                            seed = seedFrom(
                                strokes.toList(),
                                padSize.width.toFloat(),
                                padSize.height.toFloat()
                            )
                            phase = TreePhase.GROW
                        },
                        Modifier.weight(1f),
                        primary = true
                    )
                }
            }
        }

        TreePhase.GROW -> {
            val clock = rememberClock()
            var area by remember { mutableStateOf(IntSize.Zero) }
            val sd = seed
            val model = remember(area, sd) {
                if (area.width == 0 || area.height == 0 || sd == null) null
                else buildTree(sd, area.width.toFloat(), area.height.toFloat())
            }
            val done by remember {
                derivedStateOf { CalmState.amp == 0f || clock.longValue >= GROW_MS }
            }
            val branchColor = lerp(p.muted, Color(0xFF9A7B5C), 0.55f)
            val leafColors = listOf(
                p.accent,
                lerp(p.accent, Color(0xFF86A992), 0.5f),
                lerp(p.accent, p.text, 0.35f)
            )
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(if (done) R.string.tree_grown else R.string.tree_growing),
                    color = p.muted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Box(Modifier.weight(1f).fillMaxWidth().onSizeChanged { area = it }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val m = model
                        if (m != null) {
                            val prog = if (CalmState.amp == 0f) 1f else ease(clock.longValue / GROW_MS)
                            drawOval(
                                p.accent.copy(alpha = 0.12f),
                                topLeft = Offset(m.baseX - size.width * 0.28f, m.baseY - 9.dp.toPx()),
                                size = Size(size.width * 0.56f, 18.dp.toPx())
                            )
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(p.accent.copy(alpha = 0.14f * prog), Color.Transparent),
                                    center = m.crown,
                                    radius = m.crownR.coerceAtLeast(1f)
                                ),
                                m.crownR.coerceAtLeast(1f),
                                m.crown
                            )
                            val scaled = prog * (MAX_DEPTH + 1)
                            for (b in m.branches) {
                                val t = (scaled - b.depth).coerceIn(0f, 1f)
                                if (t <= 0f) continue
                                drawLine(
                                    branchColor,
                                    Offset(b.x1, b.y1),
                                    Offset(b.x1 + (b.x2 - b.x1) * t, b.y1 + (b.y2 - b.y1) * t),
                                    b.width.coerceAtLeast(2f),
                                    StrokeCap.Round
                                )
                            }
                            val leafA = ((prog - 0.7f) / 0.3f).coerceIn(0f, 1f)
                            if (leafA > 0f) {
                                for (l in m.leaves) {
                                    drawCircle(
                                        leafColors[l.tone].copy(alpha = l.a * leafA * 0.85f),
                                        l.r,
                                        Offset(l.x, l.y)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuietButton(
                        stringResource(R.string.tree_again),
                        {
                            strokes.clear()
                            phase = TreePhase.DRAW
                        },
                        Modifier.weight(1f)
                    )
                    QuietButton(stringResource(R.string.sess_done), onClose, Modifier.weight(1f), primary = true)
                }
            }
        }
    }
}
