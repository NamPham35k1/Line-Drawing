package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Puzzle shapes. Every shape is a graph that can be drawn in one stroke (0 or 2 odd nodes).
 * Coordinates are free units - the view scales the graph to fit the screen.
 */
object LineLevelFactory {

    const val LEVEL_COUNT = 500

    /** Simple, well known shape used in the how-to-play picture. */
    fun tutorial(): LineGraph = legacy(7)

    fun create(level: Int): LineGraph {
        val id = LineSpecs.ALL[(level - 1).mod(LEVEL_COUNT)]
        val g = graphOf(id)
        return if (g != null && isSolvable(g)) g else legacy(3)
    }

    /** Builds the shape named by a level id ("L:n", "H:n" or a [LineShapes.fromSpec] text); null if it is invalid. */
    fun graphOf(id: String): LineGraph? = try {
        when {
            id.startsWith("L:") -> legacy(id.substring(2).toInt())
            id.startsWith("H:") -> LineShapes.levels[id.substring(2).toInt()]()
            else -> LineShapes.fromSpec(id)
        }
    } catch (e: Exception) {
        null
    }

    /** Connected, and at most two corners with an odd number of strokes. */
    fun isSolvable(g: LineGraph): Boolean {
        if (g.edges.isEmpty()) return false
        val parent = IntArray(g.nodes.size) { it }
        fun find(x: Int): Int {
            var r = x
            while (parent[r] != r) { parent[r] = parent[parent[r]]; r = parent[r] }
            return r
        }
        val deg = IntArray(g.nodes.size)
        for (e in g.edges) { deg[e.a]++; deg[e.b]++; parent[find(e.a)] = find(e.b) }
        val roots = HashSet<Int>()
        var odd = 0
        for (n in g.nodes) {
            if (deg[n.id] > 0) roots.add(find(n.id))
            if (deg[n.id] % 2 == 1) odd++
        }
        return roots.size == 1 && (odd == 0 || odd == 2)
    }

    private fun legacy(index: Int): LineGraph = when (index) {
        16 -> rose(2)
        17 -> nestedSquares(2)
        18 -> sierpinski(1)
        19 -> starPolygon(7, 2)
        20 -> rose(3)
        21 -> ringChain(4)
        22 -> starPolygon(7, 3)
        23 -> sierpinski(2)
        24 -> rose(4)
        25 -> starPolygon(9, 2)
        26 -> nestedSquares(3)
        27 -> rose(5)
        28 -> starPolygon(9, 4)
        29 -> completePolygon(7)
        else -> createBasic(index + 1) // 1..16
    }


    private fun createBasic(level: Int): LineGraph = when ((level - 1).mod(16)) {
        0 -> boat()
        1 -> heart()
        2 -> squareAndCircle()
        3 -> house()
        4 -> pentagram()
        5 -> venn()
        6 -> diamond()
        7 -> envelope()
        8 -> crescent()
        9 -> bowTie()
        10 -> fish()
        11 -> infinity()
        12 -> circleTriangle()
        13 -> starOfDavid()
        14 -> pentagonStar()
        else -> threeRings()
    }

    // ------------------------------------------------------------------ levels 17-30

    private fun polygonPoints(n: Int, r: Float): Array<FloatArray> = Array(n) { i ->
        val ang = Math.toRadians(-90.0 + 360.0 * i / n)
        floatArrayOf((r * cos(ang)).toFloat(), (r * sin(ang)).toFloat())
    }

    /** {n/k} star polygon: one closed line through every k-th vertex (n odd or coprime with k). */
    private fun starPolygon(n: Int, k: Int): LineGraph {
        val v = polygonPoints(n, 270f)
        return fromSegments((0 until n).map { i ->
            val a = v[i]
            val c = v[(i + k) % n]
            floatArrayOf(a[0], a[1], c[0], c[1])
        })
    }

    /** Regular polygon with every diagonal; odd [n] keeps all corners even. */
    private fun completePolygon(n: Int): LineGraph {
        val v = polygonPoints(n, 270f)
        val segs = ArrayList<FloatArray>()
        for (i in 0 until n) for (j in i + 1 until n) {
            segs.add(floatArrayOf(v[i][0], v[i][1], v[j][0], v[j][1]))
        }
        return fromSegments(segs)
    }

    /** Rose curve r = cos(k*theta): every petal is a loop that starts and ends at the centre. */
    private fun rose(k: Int): LineGraph {
        val b = GraphBuilder()
        val center = b.node(0f, 0f)
        val petals = if (k % 2 == 1) k else 2 * k
        val pi = Math.PI.toFloat()
        val radius = 270f
        for (j in 0 until petals) {
            val c = 2f * pi * j / petals
            b.param(center, center, -pi / (2 * k), pi / (2 * k), 44) { phi ->
                val r = radius * cos(k * phi)
                floatArrayOf(r * cos(c + phi), r * sin(c + phi))
            }
        }
        return b.build()
    }

    /** A square with a smaller square inscribed in its side midpoints, [inner] times over. */
    private fun nestedSquares(inner: Int): LineGraph {
        var p = arrayOf(
            floatArrayOf(-250f, -250f), floatArrayOf(250f, -250f),
            floatArrayOf(250f, 250f), floatArrayOf(-250f, 250f)
        )
        val segs = ArrayList<FloatArray>()
        fun addSides(q: Array<FloatArray>) {
            for (i in q.indices) {
                val a = q[i]
                val c = q[(i + 1) % q.size]
                segs.add(floatArrayOf(a[0], a[1], c[0], c[1]))
            }
        }
        addSides(p)
        repeat(inner) {
            p = Array(4) { i ->
                val a = p[i]
                val c = p[(i + 1) % 4]
                floatArrayOf((a[0] + c[0]) / 2, (a[1] + c[1]) / 2)
            }
            addSides(p)
        }
        return fromSegments(segs)
    }

    /** Triangle with its medial triangle, recursively inside the three corner triangles. */
    private fun sierpinski(depth: Int): LineGraph {
        val segs = ArrayList<FloatArray>()
        fun side(a: FloatArray, b: FloatArray) = segs.add(floatArrayOf(a[0], a[1], b[0], b[1]))
        fun mid(a: FloatArray, b: FloatArray) = floatArrayOf((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
        fun medials(a: FloatArray, b: FloatArray, c: FloatArray, d: Int) {
            if (d == 0) return
            val ab = mid(a, b)
            val bc = mid(b, c)
            val ca = mid(c, a)
            side(ab, bc); side(bc, ca); side(ca, ab)
            medials(a, ab, ca, d - 1)
            medials(ab, b, bc, d - 1)
            medials(ca, bc, c, d - 1)
        }
        val a = floatArrayOf(0f, -277f)
        val b = floatArrayOf(-240f, 139f)
        val c = floatArrayOf(240f, 139f)
        side(a, b); side(b, c); side(c, a)
        medials(a, b, c, depth)
        return fromSegments(segs)
    }

    /** [n] circles in a row; neighbours overlap, circles two apart do not touch. */
    internal fun ringChainGraph(n: Int): LineGraph = ringChain(n)

    private fun ringChain(n: Int): LineGraph {
        val b = GraphBuilder()
        val r = 150f
        val d = 160f
        val half = d / 2f
        val iy = sqrt(r * r - half * half)
        val ang = Math.toDegrees(atan2(iy.toDouble(), half.toDouble())).toFloat()
        val top = IntArray(n - 1) { b.node(d * it + half, -iy) }
        val bottom = IntArray(n - 1) { b.node(d * it + half, iy) }
        for (c in 0 until n) {
            // (angle on this circle, node) for the crossings with the left and right neighbour
            val pts = ArrayList<Pair<Float, Int>>()
            if (c > 0) { pts.add((180f - ang) to bottom[c - 1]); pts.add((180f + ang) to top[c - 1]) }
            if (c < n - 1) { pts.add(ang to bottom[c]); pts.add((360f - ang) to top[c]) }
            pts.sortBy { it.first }
            for (i in pts.indices) {
                val cur = pts[i]
                val next = pts[(i + 1) % pts.size]
                var sweep = next.first - cur.first
                if (sweep <= 0f) sweep += 360f
                b.arc(cur.second, next.second, d * c, 0f, r, cur.first, sweep)
            }
        }
        return b.build()
    }

    /** Rhombus with one diagonal (2 odd corners: start at one, finish at the other). */
    private fun diamond(): LineGraph = fromSegments(
        listOf(
            floatArrayOf(0f, -250f, 170f, 0f), floatArrayOf(170f, 0f, 0f, 250f),
            floatArrayOf(0f, 250f, -170f, 0f), floatArrayOf(-170f, 0f, 0f, -250f),
            floatArrayOf(0f, -250f, 0f, 250f)
        )
    )

    /** Closed envelope: rectangle plus the flap. */
    private fun envelope(): LineGraph {
        val w = 520f
        val h = 340f
        return fromSegments(
            listOf(
                floatArrayOf(0f, 0f, w, 0f), floatArrayOf(w, 0f, w, h),
                floatArrayOf(w, h, 0f, h), floatArrayOf(0f, h, 0f, 0f),
                floatArrayOf(0f, 0f, w / 2, h / 2), floatArrayOf(w, 0f, w / 2, h / 2)
            )
        )
    }

    private fun crescent(): LineGraph {
        val b = GraphBuilder()
        val top = b.node(0f, -200f)
        val bottom = b.node(0f, 200f)
        // outer edge: big circle through the left
        b.arc(top, bottom, 0f, 0f, 200f, -90f, -180f)
        // inner edge: circle centred at (120,0) through both tips
        val c = 120f
        val r = sqrt(c * c + 200f * 200f)
        val a = Math.toDegrees(atan2(200.0, -c.toDouble())).toFloat() // ~121
        b.arc(bottom, top, c, 0f, r, a, 360f - 2 * a)
        return b.build()
    }

    /** X shape with a top and bottom bar. */
    private fun bowTie(): LineGraph {
        val w = 440f
        val h = 360f
        return fromSegments(
            listOf(
                floatArrayOf(0f, 0f, w, 0f), floatArrayOf(0f, h, w, h),
                floatArrayOf(0f, 0f, w, h), floatArrayOf(w, 0f, 0f, h)
            )
        )
    }

    private fun fish(): LineGraph {
        val b = GraphBuilder()
        val nose = b.node(0f, 0f)
        val joint = b.node(300f, 0f)
        val tailTop = b.node(420f, -100f)
        val tailBottom = b.node(420f, 100f)
        val pi = Math.PI.toFloat()
        b.param(nose, joint, 0f, 1f, 40) { t -> floatArrayOf(300f * t, -115f * sin(pi * t)) }
        b.param(nose, joint, 0f, 1f, 40) { t -> floatArrayOf(300f * t, 115f * sin(pi * t)) }
        b.line(joint, tailTop)
        b.line(tailTop, tailBottom)
        b.line(tailBottom, joint)
        return b.build()
    }

    /** Lemniscate: two loops that start and end on the crossing point. */
    private fun infinity(): LineGraph {
        val b = GraphBuilder()
        val k = 260f
        val pi = Math.PI.toFloat()
        val center = b.node(0f, 0f)
        fun px(t: Float) = k * cos(t) / (1f + sin(t) * sin(t))
        fun py(t: Float) = k * sin(t) * cos(t) / (1f + sin(t) * sin(t))
        b.param(center, center, pi / 2, 3 * pi / 2, 90) { t -> floatArrayOf(px(t), py(t)) }
        b.param(center, center, 3 * pi / 2, 5 * pi / 2, 90) { t -> floatArrayOf(px(t), py(t)) }
        return b.build()
    }

    private fun circleTriangle(): LineGraph {
        val b = GraphBuilder()
        val r = 220f
        val ids = IntArray(3) { i ->
            val ang = Math.toRadians(-90.0 + 120.0 * i)
            b.node((r * cos(ang)).toFloat(), (r * sin(ang)).toFloat())
        }
        for (i in 0 until 3) {
            val next = ids[(i + 1) % 3]
            b.line(ids[i], next)
            b.arc(ids[i], next, 0f, 0f, r, -90f + 120f * i, 120f)
        }
        return b.build()
    }

    private fun starOfDavid(): LineGraph {
        val r = 270f
        val segs = ArrayList<FloatArray>()
        for (offset in intArrayOf(-90, 90)) {
            val p = Array(3) { i ->
                val ang = Math.toRadians(offset + 120.0 * i)
                floatArrayOf((r * cos(ang)).toFloat(), (r * sin(ang)).toFloat())
            }
            for (i in 0 until 3) {
                val a = p[i]
                val c = p[(i + 1) % 3]
                segs.add(floatArrayOf(a[0], a[1], c[0], c[1]))
            }
        }
        return fromSegments(segs)
    }

    private fun pentagonStar(): LineGraph {
        val r = 270f
        val v = Array(5) { i ->
            val ang = Math.toRadians(-90.0 + 72.0 * i)
            floatArrayOf((r * cos(ang)).toFloat(), (r * sin(ang)).toFloat())
        }
        val segs = ArrayList<FloatArray>()
        for (i in 0 until 5) {
            val a = v[i]
            val side = v[(i + 1) % 5]
            val diag = v[(i + 2) % 5]
            segs.add(floatArrayOf(a[0], a[1], side[0], side[1]))
            segs.add(floatArrayOf(a[0], a[1], diag[0], diag[1]))
        }
        return fromSegments(segs)
    }

    /** Three circles in a row; neighbours overlap, the outer two do not touch. */
    private fun threeRings(): LineGraph {
        val b = GraphBuilder()
        val r = 150f
        val d = 160f
        val half = d / 2f
        val iy = sqrt(r * r - half * half)
        val ang = Math.toDegrees(atan2(iy.toDouble(), half.toDouble())).toFloat() // ~57.8
        val pt = b.node(half, -iy)
        val pb = b.node(half, iy)
        val qt = b.node(d + half, -iy)
        val qb = b.node(d + half, iy)
        // left circle (centre 0)
        b.arc(pt, pb, 0f, 0f, r, -ang, 2 * ang)
        b.arc(pb, pt, 0f, 0f, r, ang, 360f - 2 * ang)
        // middle circle (centre d): four arcs
        b.arc(pt, qt, d, 0f, r, -(180f - ang), 180f - 2 * ang)
        b.arc(qt, qb, d, 0f, r, -ang, 2 * ang)
        b.arc(qb, pb, d, 0f, r, ang, 180f - 2 * ang)
        b.arc(pb, pt, d, 0f, r, 180f - ang, 2 * ang)
        // right circle (centre 2d)
        b.arc(qt, qb, 2 * d, 0f, r, 180f + ang, -2 * ang)
        b.arc(qb, qt, 2 * d, 0f, r, 180f - ang, -(360f - 2 * ang))
        return b.build()
    }

    private fun boat(): LineGraph {
        val b = GraphBuilder()
        val top = b.node(270f, 0f)
        val left = b.node(14f, 190f)
        val joint = b.node(270f, 190f)
        val base = b.node(270f, 386f)
        val hullL = b.node(0f, 386f)
        val hullR = b.node(540f, 386f)
        b.line(top, left)
        b.line(left, joint)
        b.line(top, joint)
        b.line(joint, base)
        b.line(hullL, base)
        b.line(base, hullR)
        b.param(hullL, hullR, 0f, Math.PI.toFloat(), 48) { t ->
            floatArrayOf(270f - 270f * cos(t), 386f + 200f * sin(t))
        }
        return b.build()
    }

    private fun heart(): LineGraph {
        val b = GraphBuilder()
        val k = 20f
        fun hx(t: Float) = 16f * sin(t) * sin(t) * sin(t) * k
        fun hy(t: Float) = -(13f * cos(t) - 5f * cos(2 * t) - 2f * cos(3 * t) - cos(4 * t)) * k
        val cusp = b.node(0f, hy(0f))
        val tip = b.node(0f, hy(Math.PI.toFloat()))
        val pi = Math.PI.toFloat()
        b.param(cusp, tip, 0f, pi, 70) { t -> floatArrayOf(hx(t), hy(t)) }
        b.param(tip, cusp, pi, 2 * pi, 70) { t -> floatArrayOf(hx(t), hy(t)) }
        return b.build()
    }

    private fun squareAndCircle(): LineGraph {
        val b = GraphBuilder()
        val cx = 388f
        val cy = 703f
        val r = 190f
        val tl = b.node(46f, 362f)
        val tr = b.node(360f, 362f)
        val bl = b.node(46f, 675f)
        val p1y = cy - sqrt(r * r - (360f - cx) * (360f - cx))
        val p2x = cx - sqrt(r * r - (675f - cy) * (675f - cy))
        val p1 = b.node(360f, p1y)
        val p2 = b.node(p2x, 675f)
        b.line(tl, tr)
        b.line(tr, p1)
        b.line(tl, bl)
        b.line(bl, p2)
        val a1 = Math.toDegrees(atan2((p1y - cy).toDouble(), (360f - cx).toDouble())).toFloat()
        val a2 = Math.toDegrees(atan2((675f - cy).toDouble(), (p2x - cx).toDouble())).toFloat()
        // a1 ~ -98deg (top), a2 ~ -171deg (left): the short arc sits inside the square
        val shortSweep = a2 - a1
        b.arc(p1, p2, cx, cy, r, a1, shortSweep)
        b.arc(p1, p2, cx, cy, r, a1, shortSweep + 360f)
        return b.build()
    }

    private fun house(): LineGraph {
        val s = 360f
        return fromSegments(
            listOf(
                floatArrayOf(0f, s, s, s), floatArrayOf(s, s, s, 0f),
                floatArrayOf(s, 0f, 0f, 0f), floatArrayOf(0f, 0f, 0f, s),
                floatArrayOf(0f, s, s, 0f), floatArrayOf(0f, 0f, s, s),
                floatArrayOf(0f, 0f, s / 2, -s * 0.55f), floatArrayOf(s / 2, -s * 0.55f, s, 0f)
            )
        )
    }

    private fun pentagram(): LineGraph {
        val r = 270f
        val v = Array(5) { i ->
            val ang = Math.toRadians(-90.0 + 72.0 * i)
            floatArrayOf((r * cos(ang)).toFloat(), (r * sin(ang)).toFloat())
        }
        val segs = ArrayList<FloatArray>()
        for (i in 0 until 5) {
            val a = v[i]
            val c = v[(i + 2) % 5]
            segs.add(floatArrayOf(a[0], a[1], c[0], c[1]))
        }
        return fromSegments(segs)
    }

    private fun venn(): LineGraph {
        val b = GraphBuilder()
        val r = 150f
        val d = 160f
        val half = d / 2f
        val iy = sqrt(r * r - half * half)
        val top = b.node(half, -iy)
        val bottom = b.node(half, iy)
        val ang = Math.toDegrees(atan2(iy.toDouble(), half.toDouble())).toFloat() // ~57.8
        // circle 1 centred at (0,0): right arc (inside circle 2) and the big left arc
        b.arc(top, bottom, 0f, 0f, r, -ang, 2 * ang)
        b.arc(bottom, top, 0f, 0f, r, ang, 360f - 2 * ang)
        // circle 2 centred at (d,0): angles of the intersections are 180 -/+ ang
        b.arc(top, bottom, d, 0f, r, 180f + ang, -2 * ang)
        b.arc(bottom, top, d, 0f, r, 180f - ang, -(360f - 2 * ang))
        return b.build()
    }

    /** Builds a graph from straight segments, cutting each one wherever it crosses another. */
    private fun fromSegments(segs: List<FloatArray>): LineGraph {
        val b = GraphBuilder()
        val ids = ArrayList<Pair<FloatArray, Int>>()
        fun nodeAt(x: Float, y: Float): Int {
            for ((p, id) in ids) if (hypot(p[0] - x, p[1] - y) < 0.5f) return id
            val id = b.node(x, y)
            ids.add(floatArrayOf(x, y) to id)
            return id
        }
        for ((i, s) in segs.withIndex()) {
            val cuts = ArrayList<Float>()
            cuts.add(0f); cuts.add(1f)
            for ((j, o) in segs.withIndex()) {
                if (i == j) continue
                val rx = s[2] - s[0]; val ry = s[3] - s[1]
                val qx = o[2] - o[0]; val qy = o[3] - o[1]
                val den = rx * qy - ry * qx
                if (abs(den) < 1e-6f) continue
                val t = ((o[0] - s[0]) * qy - (o[1] - s[1]) * qx) / den
                val u = ((o[0] - s[0]) * ry - (o[1] - s[1]) * rx) / den
                if (t > 1e-4f && t < 1 - 1e-4f && u > -1e-4f && u < 1 + 1e-4f) cuts.add(t)
            }
            cuts.sort()
            for (k in 0 until cuts.size - 1) {
                if (cuts[k + 1] - cuts[k] < 1e-4f) continue
                val a = nodeAt(s[0] + (s[2] - s[0]) * cuts[k], s[1] + (s[3] - s[1]) * cuts[k])
                val c = nodeAt(s[0] + (s[2] - s[0]) * cuts[k + 1], s[1] + (s[3] - s[1]) * cuts[k + 1])
                b.line(a, c)
            }
        }
        return b.build()
    }
}
