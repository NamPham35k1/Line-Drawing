package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shape families used for levels 31+. Everything is built from straight segments and circles that
 * are cut wherever they cross, so every crossing has an even number of strokes. Shapes that are
 * connected and never end on an odd corner can always be drawn in one stroke.
 */
internal object LineShapes {

    private const val R = 270f

    /** Candidate shapes, easy first. [LineLevelFactory] maps level numbers onto this list. */
    val levels: List<() -> LineGraph> = listOf(
        { nested(4, 1) },
        { rosette(3, 150f, 190f) },
        { circleGrid(2, 2, 170f, 120f) },
        { nested(5, 1) },
        { polyWithCircle(3) },
        { nestedCircum(4, 1) },
        { ringChain(5) },
        { nested(6, 1) },
        { nestedCircum(3, 2) },
        { polyWithCircle(4) },
        { circleGrid(2, 3, 170f, 120f) },
        { nestedCircum(5, 1) },
        { starWithCircle(5, 2) },
        { ringChain(6) },
        { nested(3, 3) },
        { compound(4, 2) },
        { rosette(4, 140f, 170f) },
        { nested(8, 1) },
        { nestedCircum(4, 2) },
        { polyWithCircle(5) },
        { nested(5, 2) },
        { nested(3, 4) },
        { starWithCircle(7, 2) },
        { diamondLattice(3) },
        { polyWithCircle(6) },
        { nested(6, 2) },
        { compound(5, 2) },
        { nestedCircum(5, 2) },
        { compoundWithCircle(4, 2) },
        { star(11, 2) },
        { nested(5, 3) },
        { nested(4, 4) },
        { compound(6, 2) },
        { starWithCircle(9, 2) },
        { flower(1) },
        { star(13, 2) },
        { rosette(5, 130f, 160f) },
        { star(8, 3) },
        { nested(8, 2) },
        { compoundWithCircle(5, 2) },
        { nested(6, 3) },
        { starWithCircle(7, 3) },
        { compound(7, 2) },
        { nested(4, 5) },
        { compound(3, 3) },
        { nested(5, 4) },
        { compound(8, 2) },
        { star(10, 3) },
        { nested(4, 6) },
        { diamondLattice(4) },
        { nested(6, 4) },
        { star(11, 3) },
        { rosette(6, 120f, 150f) },
        { compound(4, 3) },
        { circleGrid(2, 4, 140f, 120f) },
        { star(13, 3) },
        { starWithCircle(9, 4) },
        { compound(5, 3) },
        { star(11, 4) },
        { circleGrid(3, 3, 140f, 120f) },
        { rosette(7, 130f, 170f) },
        { diamondLattice(5) },
        { compound(3, 4) },
        { compound(6, 3) },
        { star(13, 4) },
        { flower(2) },
        { rosette(8, 120f, 165f) },
        { circleGrid(3, 4, 140f, 120f) },
        { star(13, 5) },
        { diamondLattice(6) }

    )

    // ------------------------------------------------------------------ helpers

    private fun poly(n: Int, r: Float, rotDeg: Float = 0f): Array<FloatArray> = Array(n) { i ->
        val a = Math.toRadians((-90.0 + 360.0 * i / n) + rotDeg)
        floatArrayOf((r * cos(a)).toFloat(), (r * sin(a)).toFloat())
    }

    private fun sidesOf(p: Array<FloatArray>, out: MutableList<FloatArray>) {
        for (i in p.indices) {
            val a = p[i]
            val c = p[(i + 1) % p.size]
            out.add(floatArrayOf(a[0], a[1], c[0], c[1]))
        }
    }

    private fun mid(a: FloatArray, b: FloatArray) = floatArrayOf((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)

    private fun starSegs(n: Int, k: Int, r: Float, out: MutableList<FloatArray>) {
        val v = poly(n, r)
        for (i in 0 until n) {
            val a = v[i]
            val c = v[(i + k) % n]
            out.add(floatArrayOf(a[0], a[1], c[0], c[1]))
        }
    }

    // ------------------------------------------------------------------ shapes

    /** [n]-gon with its midpoint polygon drawn [depth] times inside it. */
    fun nested(n: Int, depth: Int): LineGraph = arrange(nestedSegs(n, depth), emptyList())

    private fun nestedSegs(n: Int, depth: Int): List<FloatArray> {
        var p = poly(n, R)
        val segs = ArrayList<FloatArray>()
        sidesOf(p, segs)
        repeat(depth) {
            val q = p
            p = Array(n) { i -> mid(q[i], q[(i + 1) % n]) }
            sidesOf(p, segs)
        }
        return segs
    }

    /** Same as [nested] with the circle through the outer corners. */
    private fun nestedCircum(n: Int, depth: Int): LineGraph =
        arrange(nestedSegs(n, depth), listOf(floatArrayOf(0f, 0f, R)))

    /** A polygon with a circle that cuts every side twice. */
    private fun polyWithCircle(n: Int): LineGraph {
        val segs = ArrayList<FloatArray>()
        sidesOf(poly(n, R), segs)
        val inr = R * cos(PI / n).toFloat()
        return arrange(segs, listOf(floatArrayOf(0f, 0f, (R + inr) / 2f)))
    }

    private fun compoundSegs(n: Int, m: Int): List<FloatArray> {
        val segs = ArrayList<FloatArray>()
        val step = 360f / (n * m)
        for (c in 0 until m) sidesOf(poly(n, R, step * c), segs)
        return segs
    }

    /** [m] copies of an [n]-gon, each turned a little more than the last. */
    fun compound(n: Int, m: Int): LineGraph = arrange(compoundSegs(n, m), emptyList())

    private fun compoundWithCircle(n: Int, m: Int): LineGraph =
        arrange(compoundSegs(n, m), listOf(floatArrayOf(0f, 0f, R)))

    /** {n/k} star polygon (single closed line). */
    fun star(n: Int, k: Int): LineGraph {
        val segs = ArrayList<FloatArray>()
        starSegs(n, k, R, segs)
        return arrange(segs, emptyList())
    }

    private fun starWithCircle(n: Int, k: Int): LineGraph {
        val segs = ArrayList<FloatArray>()
        starSegs(n, k, R, segs)
        return arrange(segs, listOf(floatArrayOf(0f, 0f, R)))
    }

    /** [m] equal circles whose centres sit on a ring of radius [a]. */
    private fun rosette(m: Int, a: Float, r: Float): LineGraph {
        val cs = ArrayList<FloatArray>()
        for (i in 0 until m) {
            val ang = 2.0 * PI * i / m
            cs.add(floatArrayOf((a * cos(ang)).toFloat(), (a * sin(ang)).toFloat(), r))
        }
        return arrange(emptyList(), cs)
    }

    /** rows x cols circles on a grid; neighbours overlap. */
    private fun circleGrid(rows: Int, cols: Int, gap: Float, r: Float): LineGraph {
        val cs = ArrayList<FloatArray>()
        for (i in 0 until rows) for (j in 0 until cols) {
            cs.add(floatArrayOf((j - (cols - 1) / 2f) * gap, (i - (rows - 1) / 2f) * gap, r))
        }
        return arrange(emptyList(), cs)
    }

    /** "Flower of life": a circle and [rings] rings of equal circles around it. */
    private fun flower(rings: Int): LineGraph {
        val r = if (rings == 1) 120f else 80f
        val cs = ArrayList<FloatArray>()
        for (q in -rings..rings) for (s in -rings..rings) {
            if (abs(q + s) > rings) continue
            val x = r * (q + s / 2f)
            val y = r * s * sqrt(3f) / 2f
            cs.add(floatArrayOf(x, y, r))
        }
        return arrange(emptyList(), cs)
    }

    /** Square split into [n] x [n] cells with the diagonal lines x+y=k and x-y=k (not the two long ones). */
    private fun diamondLattice(n: Int): LineGraph {
        val u = 2f * R / n
        fun p(x: Int, y: Int) = floatArrayOf(-R + x * u, -R + y * u)
        val segs = ArrayList<FloatArray>()
        sidesOf(arrayOf(p(0, 0), p(n, 0), p(n, n), p(0, n)), segs)
        fun add(a: FloatArray, c: FloatArray) = segs.add(floatArrayOf(a[0], a[1], c[0], c[1]))
        for (k in 1 until 2 * n) {
            if (k == n) continue
            if (k < n) add(p(0, k), p(k, 0)) else add(p(k - n, n), p(n, k - n))
        }
        for (m in -(n - 1)..(n - 1)) {
            if (m == 0) continue
            if (m > 0) add(p(m, 0), p(n, n - m)) else add(p(0, -m), p(n + m, n))
        }
        return arrange(segs, emptyList())
    }

    private fun ringChain(n: Int): LineGraph = LineLevelFactory.ringChainGraph(n)

    // ------------------------------------------------------------------ specs

    /** Two star polygons on the same corners (k = 1 is the plain polygon). */
    private fun starPair(n: Int, k1: Int, k2: Int, circle: Boolean): LineGraph {
        val segs = ArrayList<FloatArray>()
        starSegs(n, k1, R, segs)
        starSegs(n, k2, R, segs)
        return arrange(segs, if (circle) listOf(floatArrayOf(0f, 0f, R)) else emptyList())
    }

    /** Builds a shape from a compact text spec such as "N:6:3" (see [LineSpecs]). */
    fun fromSpec(spec: String): LineGraph {
        val p = spec.split(":")
        fun i(k: Int) = p[k].toInt()
        fun f(k: Int) = p[k].toFloat()
        return when (p[0]) {
            "N" -> nested(i(1), i(2))
            "NC" -> nestedCircum(i(1), i(2))
            "CP" -> compound(i(1), i(2))
            "CPC" -> compoundWithCircle(i(1), i(2))
            "S" -> star(i(1), i(2))
            "SC" -> starWithCircle(i(1), i(2))
            "SP" -> starPair(i(1), i(2), i(3), false)
            "SPC" -> starPair(i(1), i(2), i(3), true)
            "RO" -> rosette(i(1), f(2), f(3))
            "GR" -> circleGrid(i(1), i(2), f(3), f(4))
            "FL" -> flower(i(1))
            "DL" -> diamondLattice(i(1))
            "PC" -> polyWithCircle(i(1))
            else -> throw IllegalArgumentException(spec)
        }
    }

    // ------------------------------------------------------------------ arrangement

    /**
     * Cuts every segment ([x1,y1,x2,y2]) and circle ([cx,cy,r]) at all crossings and returns the
     * resulting graph. A circle that touches nothing is dropped.
     */
    fun arrange(segs: List<FloatArray>, circles: List<FloatArray>): LineGraph {
        val b = GraphBuilder()
        val pts = ArrayList<FloatArray>()
        val ids = ArrayList<Int>()
        fun nodeAt(x: Float, y: Float): Int {
            for (i in pts.indices) if (hypot(pts[i][0] - x, pts[i][1] - y) < 0.8f) return ids[i]
            val id = b.node(x, y)
            pts.add(floatArrayOf(x, y)); ids.add(id)
            return id
        }

        val segCuts = List(segs.size) { arrayListOf(0f, 1f) }
        val circAng = List(circles.size) { ArrayList<Double>() }
        val eps = 1e-4f

        // segment / segment
        for (i in segs.indices) for (j in segs.indices) {
            if (i == j) continue
            val s = segs[i]; val o = segs[j]
            val rx = s[2] - s[0]; val ry = s[3] - s[1]
            val qx = o[2] - o[0]; val qy = o[3] - o[1]
            val den = rx * qy - ry * qx
            if (abs(den) < 1e-6f) continue
            val t = ((o[0] - s[0]) * qy - (o[1] - s[1]) * qx) / den
            val u = ((o[0] - s[0]) * ry - (o[1] - s[1]) * rx) / den
            if (t > eps && t < 1 - eps && u > -eps && u < 1 + eps) segCuts[i].add(t)
        }
        // segment / circle
        for (i in segs.indices) for (c in circles.indices) {
            val s = segs[i]; val ci = circles[c]
            val dx = s[2] - s[0]; val dy = s[3] - s[1]
            val fx = s[0] - ci[0]; val fy = s[1] - ci[1]
            val a = dx * dx + dy * dy
            val bq = 2 * (dx * fx + dy * fy)
            val cq = fx * fx + fy * fy - ci[2] * ci[2]
            val disc = bq * bq - 4 * a * cq
            if (disc < 0f) continue
            val sq = sqrt(disc)
            for (t in floatArrayOf((-bq - sq) / (2 * a), (-bq + sq) / (2 * a))) {
                if (t < -eps || t > 1 + eps) continue
                if (t > eps && t < 1 - eps) segCuts[i].add(t)
                val x = s[0] + dx * t; val y = s[1] + dy * t
                circAng[c].add(atan2((y - ci[1]).toDouble(), (x - ci[0]).toDouble()))
            }
        }
        // circle / circle
        for (i in circles.indices) for (j in i + 1 until circles.size) {
            val c1 = circles[i]; val c2 = circles[j]
            val dx = c2[0] - c1[0]; val dy = c2[1] - c1[1]
            val d = hypot(dx, dy)
            if (d < 1e-3f || d >= c1[2] + c2[2] - 0.5f || d <= abs(c1[2] - c2[2]) + 0.5f) continue
            val a = (c1[2] * c1[2] - c2[2] * c2[2] + d * d) / (2 * d)
            val h = sqrt(maxOf(0f, c1[2] * c1[2] - a * a))
            val mx = c1[0] + dx * a / d; val my = c1[1] + dy * a / d
            for (sgn in intArrayOf(-1, 1)) {
                val x = mx + sgn * h * dy / d
                val y = my - sgn * h * dx / d
                circAng[i].add(atan2((y - c1[1]).toDouble(), (x - c1[0]).toDouble()))
                circAng[j].add(atan2((y - c2[1]).toDouble(), (x - c2[0]).toDouble()))
            }
        }

        for ((i, s) in segs.withIndex()) {
            val cuts = segCuts[i].sorted()
            for (k in 0 until cuts.size - 1) {
                if (cuts[k + 1] - cuts[k] < eps) continue
                val a = nodeAt(s[0] + (s[2] - s[0]) * cuts[k], s[1] + (s[3] - s[1]) * cuts[k])
                val c = nodeAt(s[0] + (s[2] - s[0]) * cuts[k + 1], s[1] + (s[3] - s[1]) * cuts[k + 1])
                if (a != c) b.line(a, c)
            }
        }
        for ((i, ci) in circles.withIndex()) {
            if (circAng[i].isEmpty()) continue
            val sorted = circAng[i].sorted()
            val ang = ArrayList<Double>()
            val nodes = ArrayList<Int>()
            for (th in sorted) {
                val id = nodeAt(ci[0] + ci[2] * cos(th).toFloat(), ci[1] + ci[2] * sin(th).toFloat())
                if (nodes.isEmpty() || nodes.last() != id) { ang.add(th); nodes.add(id) }
            }
            if (nodes.size > 1 && nodes.first() == nodes.last()) { nodes.removeAt(nodes.size - 1); ang.removeAt(ang.size - 1) }
            for (k in nodes.indices) {
                val nxt = (k + 1) % nodes.size
                var sweep = Math.toDegrees(ang[nxt] - ang[k]).toFloat()
                if (sweep <= 0f) sweep += 360f
                b.arc(nodes[k], nodes[nxt], ci[0], ci[1], ci[2], Math.toDegrees(ang[k]).toFloat(), sweep)
            }
        }
        return b.build()
    }
}
