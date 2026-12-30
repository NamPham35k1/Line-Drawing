package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class GNode(val id: Int, val x: Float, val y: Float)

/** One stroke of the puzzle: a polyline that runs from node [a] to node [b]. */
class GEdge(val id: Int, val a: Int, val b: Int, val pts: FloatArray) {
    val count = pts.size / 2
    val cum = FloatArray(count)
    val length: Float

    init {
        for (i in 1 until count) {
            cum[i] = cum[i - 1] + hypot(pts[2 * i] - pts[2 * i - 2], pts[2 * i + 1] - pts[2 * i - 1])
        }
        length = cum[count - 1]
    }

    /** Point at distance [d] measured from node [a]. */
    fun pointAt(d: Float, out: FloatArray) {
        val dd = d.coerceIn(0f, length)
        var i = 1
        while (i < count - 1 && cum[i] < dd) i++
        val s0 = cum[i - 1]
        val seg = cum[i] - s0
        val t = if (seg <= 1e-6f) 0f else (dd - s0) / seg
        out[0] = pts[2 * i - 2] + (pts[2 * i] - pts[2 * i - 2]) * t
        out[1] = pts[2 * i - 1] + (pts[2 * i + 1] - pts[2 * i - 1]) * t
    }

    /**
     * Walks the stretch [d0]..[d1] (distance from node a) in pieces of at most [piece] length and
     * reports every piece as (x0, y0, x1, y1, distanceAtPieceEnd).
     */
    inline fun walk(
        d0: Float, d1: Float, piece: Float,
        cb: (x0: Float, y0: Float, x1: Float, y1: Float, d: Float) -> Unit
    ) {
        if (d1 <= d0) return
        for (i in 1 until count) {
            val s0 = cum[i - 1]
            val s1 = cum[i]
            if (s1 <= d0) continue
            if (s0 >= d1) break
            val segLen = s1 - s0
            if (segLen <= 1e-4f) continue
            val ax = pts[2 * i - 2]
            val ay = pts[2 * i - 1]
            val bx = pts[2 * i]
            val by = pts[2 * i + 1]
            val lo = max(d0, s0)
            val hi = min(d1, s1)
            val n = max(1, ceil((hi - lo) / piece).toInt())
            var px = ax + (bx - ax) * ((lo - s0) / segLen)
            var py = ay + (by - ay) * ((lo - s0) / segLen)
            for (k in 1..n) {
                val dd = lo + (hi - lo) * k / n
                val t = (dd - s0) / segLen
                val qx = ax + (bx - ax) * t
                val qy = ay + (by - ay) * t
                cb(px, py, qx, qy, dd)
                px = qx
                py = qy
            }
        }
    }
}

class LineGraph(val nodes: List<GNode>, val edges: List<GEdge>) {
    val incident: Array<IntArray> = Array(nodes.size) { n ->
        edges.filter { it.a == n || it.b == n }.map { it.id }.toIntArray()
    }
    val totalLength: Float = edges.sumOf { it.length.toDouble() }.toFloat()

    fun bounds(): FloatArray {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (e in edges) {
            for (i in 0 until e.count) {
                minX = min(minX, e.pts[2 * i]); maxX = max(maxX, e.pts[2 * i])
                minY = min(minY, e.pts[2 * i + 1]); maxY = max(maxY, e.pts[2 * i + 1])
            }
        }
        return floatArrayOf(minX, minY, maxX, maxY)
    }

    fun transformed(scale: Float, dx: Float, dy: Float): LineGraph {
        val ns = nodes.map { GNode(it.id, it.x * scale + dx, it.y * scale + dy) }
        val es = edges.map { e ->
            val p = FloatArray(e.pts.size)
            for (i in 0 until e.count) {
                p[2 * i] = e.pts[2 * i] * scale + dx
                p[2 * i + 1] = e.pts[2 * i + 1] * scale + dy
            }
            GEdge(e.id, e.a, e.b, p)
        }
        return LineGraph(ns, es)
    }
}

class GraphBuilder {
    private val nodes = ArrayList<GNode>()
    private val edges = ArrayList<GEdge>()

    fun node(x: Float, y: Float): Int {
        nodes.add(GNode(nodes.size, x, y))
        return nodes.size - 1
    }

    fun line(a: Int, b: Int) {
        edges.add(GEdge(edges.size, a, b, floatArrayOf(nodes[a].x, nodes[a].y, nodes[b].x, nodes[b].y)))
    }

    /** Circular arc from node [a] to node [b]; angles in degrees, screen coordinates (y down). */
    fun arc(a: Int, b: Int, cx: Float, cy: Float, r: Float, startDeg: Float, sweepDeg: Float) {
        val n = max(8, ceil(abs(sweepDeg) / 3f).toInt())
        param(a, b, 0f, 1f, n) { t ->
            val ang = Math.toRadians((startDeg + sweepDeg * t).toDouble())
            floatArrayOf(cx + r * Math.cos(ang).toFloat(), cy + r * Math.sin(ang).toFloat())
        }
    }

    /** Any curve p(t), t in [t0, t1], sampled in [steps] pieces; ends are snapped onto the nodes. */
    fun param(a: Int, b: Int, t0: Float, t1: Float, steps: Int, f: (Float) -> FloatArray) {
        val p = FloatArray((steps + 1) * 2)
        for (i in 0..steps) {
            val xy = f(t0 + (t1 - t0) * i / steps)
            p[2 * i] = xy[0]
            p[2 * i + 1] = xy[1]
        }
        p[0] = nodes[a].x; p[1] = nodes[a].y
        p[2 * steps] = nodes[b].x; p[2 * steps + 1] = nodes[b].y
        edges.add(GEdge(edges.size, a, b, p))
    }

    fun build() = LineGraph(nodes.toList(), edges.toList())
}
