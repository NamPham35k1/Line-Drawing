package com.romanticstickers.love.stickers.wasticker.couple.ui.rope_game.logic

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** A rope joins two dots of the grid. Dot index = row * cols + col. [len] = natural length in cells. */
data class RopeSpec(val colorIdx: Int, val dotA: Int, val dotB: Int, val len: Float)

/**
 * A ring is where two ropes are hooked through each other. (x, y) = where it sits, in grid units
 * (column, row). Both ropes pass through that one point, so each of them bends there.
 */
data class RingSpec(val a: Int, val b: Int, val x: Float, val y: Float)

data class RopeLevel(val cols: Int, val rows: Int, val ropes: List<RopeSpec>, val rings: List<RingSpec>)

/**
 * Levels are made of independent clusters (3-row bands stacked vertically). Inside a cluster the
 * ropes are chained together with rings: rope 0 - rope 1 - rope 2 ... (and, later on, a closing
 * ring). A rope is free, and vanishes, once none of its rings are left.
 */
object RopeLevelFactory {
    private const val BAND_ROWS = 3
    private val CLUSTER_COLORS = intArrayOf(3, 1, 7, 0) // green, yellow, cyan, red

    fun clusters(level: Int) = (1 + level / 3).coerceIn(1, 3)
    fun cols(level: Int) = (4 + level / 9).coerceIn(4, 5)
    fun ropesPerCluster(level: Int) = (2 + (level + 1) / 3).coerceIn(2, 4)

    fun create(level: Int): RopeLevel {
        val clusters = clusters(level)
        val cols = cols(level)
        val per = min(ropesPerCluster(level), (cols * BAND_ROWS - 4) / 2)
        for (attempt in 0 until 200) {
            val rnd = Random(level * 7919L + attempt * 104729L + 13)
            val ropes = ArrayList<RopeSpec>()
            val rings = ArrayList<RingSpec>()
            var ok = true
            for (band in 0 until clusters) {
                if (!buildCluster(level, cols, per, band, rnd, ropes, rings)) { ok = false; break }
            }
            if (ok) return RopeLevel(cols, clusters * BAND_ROWS, ropes, rings)
        }
        // Practically unreachable: a tiny hand-made level keeps the game alive.
        return RopeLevel(
            4, 3,
            listOf(RopeSpec(3, 4, 7, 3.4f), RopeSpec(1, 5, 6, 3.4f)),
            listOf(RingSpec(0, 1, 1.5f, 1f))
        )
    }

    private fun buildCluster(
        level: Int, cols: Int, per: Int, band: Int, rnd: Random,
        ropes: MutableList<RopeSpec>, rings: MutableList<RingSpec>
    ): Boolean {
        val dots = cols * BAND_ROWS
        val used = BooleanArray(dots)
        val ends = ArrayList<IntArray>()
        repeat(per) {
            var placed = false
            for (t in 0 until 300) {
                val a = rnd.nextInt(dots); val b = rnd.nextInt(dots)
                if (a == b || used[a] || used[b]) continue
                val d = hypot(((a % cols) - (b % cols)).toDouble(), ((a / cols) - (b / cols)).toDouble())
                if (d < 1.8 || d > 3.4) continue
                used[a] = true; used[b] = true; ends.add(intArrayOf(a, b)); placed = true
                break
            }
            if (!placed) return false
        }
        // which pairs are hooked together
        val pairs = ArrayList<IntArray>()
        for (k in 0 until per - 1) pairs.add(intArrayOf(k, k + 1))
        if (per >= 3 && level >= 6) pairs.add(intArrayOf(0, per - 1))

        val ringPts = ArrayList<FloatArray>() // x, y, ropeA, ropeB
        for (p in pairs) {
            var ok = false
            for (t in 0 until 60) {
                val tA = 0.3f + rnd.nextFloat() * 0.4f
                val tB = 0.3f + rnd.nextFloat() * 0.4f
                val ax = lerp(ends[p[0]][0] % cols, ends[p[0]][1] % cols, tA)
                val ay = lerp(ends[p[0]][0] / cols, ends[p[0]][1] / cols, tA)
                val bx = lerp(ends[p[1]][0] % cols, ends[p[1]][1] % cols, tB)
                val by = lerp(ends[p[1]][0] / cols, ends[p[1]][1] / cols, tB)
                val x = (ax + bx) / 2f; val y = (ay + by) / 2f
                // keep rings apart from each other and away from the nodes
                if (ringPts.any { hypot((it[0] - x).toDouble(), (it[1] - y).toDouble()) < 0.55 }) continue
                if (ends.flatMap { it.toList() }.any {
                        hypot(((it % cols) - x).toDouble(), ((it / cols) - y).toDouble()) < 0.5
                    }) continue
                ringPts.add(floatArrayOf(x, y, p[0].toFloat(), p[1].toFloat())); ok = true
                break
            }
            if (!ok) return false
        }

        val base = ropes.size
        val offsetRows = band * BAND_ROWS
        for (k in 0 until per) {
            // natural length = taut path node -> rings (in order) -> node
            val ax = (ends[k][0] % cols).toFloat(); val ay = (ends[k][0] / cols).toFloat()
            val bx = (ends[k][1] % cols).toFloat(); val by = (ends[k][1] / cols).toFloat()
            val pts = ringPts.filter { it[2].toInt() == k || it[3].toInt() == k }
                .sortedBy { ((it[0] - ax) * (bx - ax) + (it[1] - ay) * (by - ay)) }
            var len = 0f; var px = ax; var py = ay
            for (r in pts) { len += hypot((r[0] - px).toDouble(), (r[1] - py).toDouble()).toFloat(); px = r[0]; py = r[1] }
            len += hypot((bx - px).toDouble(), (by - py).toDouble()).toFloat()
            ropes.add(RopeSpec(
                CLUSTER_COLORS[k % CLUSTER_COLORS.size],
                ends[k][0] + offsetRows * cols, ends[k][1] + offsetRows * cols,
                max(1.4f, len * 1.02f)
            ))
        }
        for (r in ringPts) rings.add(RingSpec(base + r[2].toInt(), base + r[3].toInt(), r[0], r[1] + offsetRows))
        return true
    }

    private fun lerp(a: Int, b: Int, t: Float) = a + (b - a) * t
}
