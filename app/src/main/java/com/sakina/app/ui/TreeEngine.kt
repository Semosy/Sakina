package com.sakina.app.ui

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal class LeafPt(val x: Float, val y: Float, val r: Float, val tone: Int, val a: Float)

/** A stroke on the pad. [byEngine] tells who drew it. An empty [pts] with [leaves] is a leaf cluster. */
internal class TStroke(
    val pts: List<Offset>,
    val byEngine: Boolean,
    val width: Float = 1f,
    val gen: Int = 0,
    val root: Boolean = false,
    val leaves: List<LeafPt> = emptyList()
)

internal enum class MoveKind { EXTEND, FORK, SHOOT, LEAVES, ROOT }

internal class Move(val kind: MoveKind, val stroke: TStroke)

private object Geo {
    fun dist(a: Offset, b: Offset): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    /** Direction angle where 0 points up and positive turns clockwise. */
    fun ang(dx: Float, dy: Float): Float = atan2(dx, -dy)

    fun wrap(a: Float): Float {
        var r = a
        val twoPi = (2 * PI).toFloat()
        while (r > PI) r -= twoPi
        while (r < -PI) r += twoPi
        return r
    }

    fun pathLen(p: List<Offset>): Float {
        var s = 0f
        for (i in 1 until p.size) s += dist(p[i - 1], p[i])
        return s
    }

    fun resample(pts: List<Offset>, step: Float): List<Offset> {
        if (pts.size < 2) return pts
        val out = ArrayList<Offset>()
        out.add(pts[0])
        var prev = pts[0]
        var carry = 0f
        for (i in 1 until pts.size) {
            val cur = pts[i]
            var d = dist(prev, cur)
            while (carry + d >= step) {
                val t = (step - carry) / d
                val np = Offset(prev.x + (cur.x - prev.x) * t, prev.y + (cur.y - prev.y) * t)
                out.add(np)
                prev = np
                d = dist(prev, cur)
                carry = 0f
            }
            carry += d
            prev = cur
        }
        val last = pts.last()
        if (dist(out.last(), last) > step * 0.4f) out.add(last)
        return out
    }

    fun smooth(p: List<Offset>): List<Offset> {
        var cur = p
        repeat(2) {
            if (cur.size < 3) return cur
            val n = ArrayList<Offset>(cur.size)
            n.add(cur[0])
            for (i in 1 until cur.size - 1) {
                n.add(
                    Offset(
                        (cur[i - 1].x + 2f * cur[i].x + cur[i + 1].x) / 4f,
                        (cur[i - 1].y + 2f * cur[i].y + cur[i + 1].y) / 4f
                    )
                )
            }
            n.add(cur.last())
            cur = n
        }
        return cur
    }
}

private class Item(val src: TStroke, val pts: List<Offset>, val len: Float)
private class Tip(val item: Item, val at: Offset, val dir: Float, val weight: Float)
private class Style(val avgLen: Float, val wiggle: Float, val userAngle: Float)

private class Ctx(
    val unit: Float, val w: Float, val h: Float,
    val cell: Float, val cols: Int, val rows: Int, val occ: IntArray,
    val items: List<Item>, val base: Offset, val style: Style,
    val imb: Float, val heightFrac: Float, val margin: Float, val minLen: Float
) {
    val tips = ArrayList<Tip>()
    fun idx(x: Float, y: Float): Int {
        val gx = (x / cell).toInt().coerceIn(0, cols - 1)
        val gy = (y / cell).toInt().coerceIn(0, rows - 1)
        return gy * cols + gx
    }

    fun inside(x: Float, y: Float) = x >= margin && x <= w - margin && y >= margin && y <= h - margin
}

private fun prepare(all: List<TStroke>, w: Float, h: Float): Ctx? {
    if (w <= 0f || h <= 0f) return null
    val unit = min(w, h)
    val step = max(8f, unit * 0.02f)
    val raw = ArrayList<Item>()
    for (s in all) {
        if (s.root || s.pts.size < 2) continue
        val r = Geo.smooth(Geo.resample(s.pts, step))
        if (r.size >= 4) raw.add(Item(s, r, Geo.pathLen(r)))
    }
    if (raw.none { !it.src.byEngine }) return null
    val base = raw.flatMap { it.pts }.maxByOrNull { it.y } ?: return null
    val items = raw.map {
        if (Geo.dist(it.pts.first(), base) <= Geo.dist(it.pts.last(), base)) it
        else Item(it.src, it.pts.reversed(), it.len)
    }
    val userItems = items.filter { !it.src.byEngine }

    // The person's own drawing style: typical length, how much lines curve, at which angle they branch.
    val avgLen = userItems.map { it.len }.average().toFloat()
    var turnSum = 0f
    var turnN = 0
    for (it in userItems) {
        val s = it.pts
        for (i in 2 until s.size) {
            val a1 = Geo.ang(s[i - 1].x - s[i - 2].x, s[i - 1].y - s[i - 2].y)
            val a2 = Geo.ang(s[i].x - s[i - 1].x, s[i].y - s[i - 1].y)
            turnSum += abs(Geo.wrap(a2 - a1))
            turnN++
        }
    }
    val wiggle = if (turnN > 0) (turnSum / turnN).coerceIn(0.02f, 0.35f) else 0.1f
    val joinDist = unit * 0.05f
    val angles = ArrayList<Float>()
    for (i in userItems.indices) {
        val c = userItems[i]
        for (j in userItems.indices) {
            if (i == j || c.len > userItems[j].len * 1.2f) continue
            val p = userItems[j].pts
            var bi = -1
            var bd = Float.MAX_VALUE
            for (k in p.indices) {
                val d = Geo.dist(p[k], c.pts.first())
                if (d < bd) {
                    bd = d
                    bi = k
                }
            }
            if (bd <= joinDist && bi in 1 until p.size - 1) {
                val pd = Geo.ang(p[bi + 1].x - p[bi - 1].x, p[bi + 1].y - p[bi - 1].y)
                val ci = min(3, c.pts.size - 1)
                val cd = Geo.ang(c.pts[ci].x - c.pts[0].x, c.pts[ci].y - c.pts[0].y)
                angles.add(abs(Geo.wrap(cd - pd)))
            }
        }
    }
    val userAngle = if (angles.isNotEmpty()) angles.average().toFloat().coerceIn(0.3f, 1.2f) else 0.55f

    val cell = max(10f, unit * 0.035f)
    val cols = (w / cell).toInt() + 2
    val rows = (h / cell).toInt() + 2
    val occ = IntArray(cols * rows)
    val ctx = Ctx(
        unit, w, h, cell, cols, rows, occ, items, base, Style(avgLen, wiggle, userAngle),
        0f, 0f, unit * 0.03f, cell * 1.6f
    )
    for (it in items) for (pt in it.pts) occ[ctx.idx(pt.x, pt.y)]++
    for (s in all) if (s.root) for (pt in s.pts) occ[ctx.idx(pt.x, pt.y)]++

    // Balance: which side of the trunk carries more of the drawing, and how tall it already is.
    var left = 0
    var right = 0
    var minY = base.y
    for (it in items) for (pt in it.pts) {
        if (pt.x < base.x - cell) left++ else if (pt.x > base.x + cell) right++
        if (pt.y < minY) minY = pt.y
    }
    val imb = (right - left).toFloat() / (right + left + 1).toFloat()
    val full = Ctx(
        unit, w, h, cell, cols, rows, occ, items, base, ctx.style,
        imb, ((base.y - minY) / h).coerceIn(0f, 1f), ctx.margin, ctx.minLen
    )

    // Open tips: ends of strokes with nothing growing from them yet.
    val lastUser = all.lastOrNull { !it.byEngine && it.pts.size >= 2 }
    val lastAny = all.lastOrNull { it.pts.size >= 2 && !it.root }
    val pref = if (imb > 0f) -1f else 1f
    for (it in items) {
        val tip = it.pts.last()
        if (!full.inside(tip.x, tip.y)) continue
        if (items.any { o -> o !== it && Geo.dist(o.pts.first(), tip) < joinDist }) continue
        val from = it.pts[max(0, it.pts.size - 4)]
        val dir = Geo.ang(tip.x - from.x, tip.y - from.y)
        if (cos(dir) < -0.35f) continue
        var free = 0
        for (m in 1..3) {
            val px = tip.x + sin(dir) * cell * 2f * m
            val py = tip.y - cos(dir) * cell * 2f * m
            if (full.inside(px, py) && occ[full.idx(px, py)] == 0) free++
        }
        var wt = 0.3f + 0.5f * free
        if (it.src === lastUser) wt *= 3f else if (it.src === lastAny) wt *= 1.5f
        val side = if (tip.x > base.x) 1f else -1f
        wt *= if (side == pref) 1f + 0.6f * abs(imb) else 1f - 0.3f * abs(imb)
        full.tips.add(Tip(it, tip, dir, wt))
    }
    return full
}

/**
 * The on-device companion. It reads what the person has drawn so far (their own style, the balance of the
 * tree, where there is free room) and works out how likely each next move is. Then it draws one move.
 * Nothing leaves the device and there is no fixed template.
 */
internal class TreeMind {
    private val rnd = Random(System.nanoTime())
    private fun pick(weights: FloatArray): Int {
        val total = weights.sum()
        if (total <= 0f) return -1
        var r = rnd.nextFloat() * total
        for (i in weights.indices) {
            r -= weights[i]
            if (r <= 0f) return i
        }
        return weights.lastIndex
    }

    private fun curved(c: Ctx, start: Offset, a: Float, len: Float): List<Offset> {
        val end = Offset(start.x + sin(a) * len, start.y - cos(a) * len)
        val bend = (rnd.nextFloat() - 0.5f) * 2f * c.style.wiggle * len
        val cx = (start.x + end.x) / 2f + cos(a) * bend
        val cy = (start.y + end.y) / 2f + sin(a) * bend
        val n = 10
        return (0..n).map { i ->
            val t = i / n.toFloat()
            val u = 1f - t
            Offset(
                u * u * start.x + 2f * u * t * cx + t * t * end.x,
                u * u * start.y + 2f * u * t * cy + t * t * end.y
            )
        }
    }

    private fun valid(c: Ctx, pts: List<Offset>, allowLow: Boolean = false): Boolean {
        for (p in pts) {
            if (!c.inside(p.x, p.y) && !(allowLow && p.x >= c.margin && p.x <= c.w - c.margin && p.y <= c.h - c.margin)) return false
        }
        val a = pts[(pts.size * 0.4f).toInt().coerceIn(0, pts.lastIndex)]
        val b = pts.last()
        return c.occ[c.idx(a.x, a.y)] < 3 && c.occ[c.idx(b.x, b.y)] < 3
    }

    private fun lenFor(c: Ctx, gen: Int, factor: Float): Float {
        val g = 0.85f.pow(gen).coerceAtLeast(0.4f)
        return (c.style.avgLen * factor * g).coerceIn(c.minLen * 1.5f, c.style.avgLen * 1.1f)
    }

    private fun pickTip(c: Ctx): Tip? {
        if (c.tips.isEmpty()) return null
        val i = pick(FloatArray(c.tips.size) { c.tips[it].weight })
        return if (i < 0) null else c.tips[i]
    }

    private fun prefSide(c: Ctx): Float {
        val pref = if (c.imb > 0f) -1f else 1f
        return if (rnd.nextFloat() < 0.5f + 0.4f * abs(c.imb)) pref else -pref
    }

    private fun leafCluster(x: Float, y: Float, unit: Float): List<LeafPt> {
        val n = 4 + rnd.nextInt(3)
        return (0 until n).map {
            LeafPt(
                x + (rnd.nextFloat() - 0.5f) * unit * 0.07f,
                y + (rnd.nextFloat() - 0.5f) * unit * 0.07f,
                unit * (0.014f + rnd.nextFloat() * 0.018f),
                rnd.nextInt(3),
                0.5f + rnd.nextFloat() * 0.4f
            )
        }
    }

    /** Chooses and draws the next move, or returns null when there is nothing sensible left to add. */
    fun nextMove(all: List<TStroke>, w: Float, h: Float): Move? {
        if (all.count { it.byEngine } >= MAX_ENGINE) return null
        val c = prepare(all, w, h) ?: return null
        val roots = all.count { it.root }
        val nStrokes = c.items.size
        val clusters = all.count { it.leaves.isNotEmpty() }
        val hasTips = c.tips.isNotEmpty()
        val shootable = c.items.any { it.pts.size >= 6 }

        val weights = floatArrayOf(
            // EXTEND
            if (hasTips) 1.0f + (if (nStrokes < 3) 1.2f else 0f) + (if (c.heightFrac < 0.5f) 0.8f else 0f) else 0f,
            // FORK
            if (hasTips) 1.1f + (if (nStrokes >= 2) 0.5f else 0f) else 0f,
            // SHOOT
            if (shootable) 0.7f + 1.0f * abs(c.imb) else 0f,
            // LEAVES
            if (hasTips && nStrokes >= 5 && clusters < 20) 0.15f * min(nStrokes - 4, 6) else 0f,
            // ROOT
            if (roots < 2 && nStrokes >= 4) 0.6f else 0f
        )
        val kinds = MoveKind.values()

        for (attempt in 0 until 8) {
            val k = pick(weights)
            if (k < 0) return null
            when (kinds[k]) {
                MoveKind.EXTEND -> {
                    val tip = pickTip(c) ?: continue
                    val gen = tip.item.src.gen + 1
                    val a = tip.dir * 0.92f + prefSide(c) * 0.1f * abs(c.imb) + (rnd.nextFloat() - 0.5f) * c.style.wiggle * 2f
                    if (cos(a) < -0.35f) continue
                    val pts = curved(c, tip.at, a, lenFor(c, gen, 0.3f + 0.3f * rnd.nextFloat()))
                    if (!valid(c, pts)) continue
                    return Move(MoveKind.EXTEND, TStroke(pts, true, max(0.5f, tip.item.src.width * 0.9f), gen))
                }
                MoveKind.FORK -> {
                    val tip = pickTip(c) ?: continue
                    val gen = tip.item.src.gen + 1
                    val a = tip.dir + prefSide(c) * c.style.userAngle * (0.8f + rnd.nextFloat() * 0.4f)
                    if (cos(a) < -0.35f) continue
                    val pts = curved(c, tip.at, a, lenFor(c, gen, (0.3f + 0.3f * rnd.nextFloat()) * 0.85f))
                    if (!valid(c, pts)) continue
                    return Move(MoveKind.FORK, TStroke(pts, true, max(0.5f, tip.item.src.width * 0.85f), gen))
                }
                MoveKind.SHOOT -> {
                    val cands = c.items.filter { it.pts.size >= 6 }
                    if (cands.isEmpty()) continue
                    val item = cands[pick(FloatArray(cands.size) { cands[it].len * (if (cands[it].src.byEngine) 1f else 1.3f) }).coerceAtLeast(0)]
                    val f = 0.35f + 0.4f * rnd.nextFloat()
                    val idx = (f * (item.pts.size - 1)).toInt().coerceIn(1, item.pts.size - 2)
                    val a0 = Geo.ang(item.pts[idx + 1].x - item.pts[idx - 1].x, item.pts[idx + 1].y - item.pts[idx - 1].y)
                    val a = a0 + prefSide(c) * c.style.userAngle * (0.9f + rnd.nextFloat() * 0.2f)
                    if (cos(a) < -0.35f) continue
                    val gen = item.src.gen + 1
                    val len = (item.len * 0.33f).coerceAtLeast(c.minLen * 1.5f) * 0.85f.pow(item.src.gen).coerceAtLeast(0.4f)
                    val pts = curved(c, item.pts[idx], a, len)
                    if (!valid(c, pts)) continue
                    return Move(MoveKind.SHOOT, TStroke(pts, true, max(0.5f, item.src.width * 0.85f), gen))
                }
                MoveKind.LEAVES -> {
                    val tip = pickTip(c) ?: continue
                    return Move(MoveKind.LEAVES, TStroke(emptyList(), true, leaves = leafCluster(tip.at.x, tip.at.y, c.unit)))
                }
                MoveKind.ROOT -> {
                    val side = if (roots == 0) -1f else 1f
                    val a = PI.toFloat() + side * (0.45f + 0.2f * rnd.nextFloat())
                    val pts = curved(c, c.base, a, c.style.avgLen * 0.22f)
                    if (!valid(c, pts, allowLow = true)) continue
                    return Move(MoveKind.ROOT, TStroke(pts, true, 0.7f, 1, root = true))
                }
            }
        }
        return null
    }

    /** Leaves for every open tip, used when the person finishes. */
    fun tipLeaves(all: List<TStroke>, w: Float, h: Float): List<LeafPt> {
        val c = prepare(all, w, h) ?: return emptyList()
        val out = ArrayList<LeafPt>()
        for (t in c.tips) out.addAll(leafCluster(t.at.x, t.at.y, c.unit))
        for (it in c.items) {
            if (it.src.byEngine && it.src.gen >= 2 && rnd.nextFloat() < 0.5f) {
                val p = it.pts.last()
                out.addAll(leafCluster(p.x, p.y, c.unit))
            }
        }
        return out
    }

    companion object {
        const val MAX_ENGINE = 40
    }
}
