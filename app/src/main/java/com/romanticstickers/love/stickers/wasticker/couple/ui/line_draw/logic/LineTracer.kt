package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * State of the player's single stroke over a [LineGraph].
 *
 * The stroke is a stack of [Run]s (one per edge, in drawing order). The "head" is the end of the
 * last run. [move] drags the head greedily towards a finger position, so the lit line can only
 * follow the drawn shape; dragging backwards over the lit line undoes it.
 */
class LineTracer(val graph: LineGraph, private val step: Float) {

    class Run(val edge: Int, val forward: Boolean, var progress: Float)

    sealed class Hint {
        data class StartAt(val node: Int) : Hint()
        /** Highlight edge [edge] from the head onwards. */
        data class Follow(val edge: Int, val forward: Boolean, val fromProgress: Float) : Hint()
    }

    val runs = ArrayList<Run>()
    private val used = BooleanArray(graph.edges.size)
    var startNode = -1
        private set

    val totalLength = graph.totalLength

    fun drawnLength(): Float {
        var s = 0f
        for (r in runs) s += r.progress
        return s
    }

    fun fraction(): Float = if (totalLength <= 0f) 0f else (drawnLength() / totalLength).coerceIn(0f, 1f)

    fun isComplete(): Boolean {
        if (runs.isEmpty() || !used.all { it }) return false
        val top = runs.last()
        return top.progress >= graph.edges[top.edge].length - max(EPS, step * 3f)
    }

    fun reset() {
        runs.clear()
        used.fill(false)
        startNode = -1
    }

    fun begin(node: Int) {
        if (runs.isEmpty()) startNode = node
    }

    fun nearestNode(x: Float, y: Float, radius: Float): Int {
        var best = -1
        var bd = radius
        for (n in graph.nodes) {
            val d = hypot(n.x - x, n.y - y)
            if (d <= bd) { bd = d; best = n.id }
        }
        return best
    }

    /** Node the head is sitting on, or -1 while it is inside an edge. */
    fun locationNode(): Int {
        val top = runs.lastOrNull() ?: return startNode
        val e = graph.edges[top.edge]
        return if (top.progress >= e.length - EPS) (if (top.forward) e.b else e.a) else -1
    }

    fun headPos(out: FloatArray): Boolean {
        val top = runs.lastOrNull()
        if (top == null) {
            if (startNode < 0) return false
            out[0] = graph.nodes[startNode].x
            out[1] = graph.nodes[startNode].y
            return true
        }
        graph.edges[top.edge].pointAt(distA(top), out)
        return true
    }

    private fun distA(r: Run): Float {
        val e = graph.edges[r.edge]
        return if (r.forward) r.progress else e.length - r.progress
    }

    /** Distance from node a of the point that lies [p] along run [r]'s direction of travel. */
    private fun distAt(r: Run, p: Float): Float {
        val e = graph.edges[r.edge]
        return if (r.forward) p else e.length - p
    }

    /** Moves the head towards (tx, ty). Returns how far it travelled (px). */
    fun move(tx: Float, ty: Float): Float {
        if (startNode < 0 && runs.isEmpty()) return 0f
        var travelled = 0f
        val pos = FloatArray(2)
        val cand = FloatArray(2)
        val look = step * LOOKAHEAD_STEPS
        var iter = 0
        var justEntered = false
        while (iter++ < MAX_ITER) {
            headPos(pos)
            val top = runs.lastOrNull()
            val node = locationNode()
            var best = sq(pos[0] - tx, pos[1] - ty) - MIN_GAIN
            var action = NONE
            var aEdge = -1
            var aForward = true

            // A head that is a hair short of a corner counts as standing on it. Otherwise a sharp
            // turn made right at the corner could never be taken (moving on would look "farther").
            var corner = node
            var virtual = false
            var holdBack = false
            if (corner < 0 && top != null && !justEntered) {
                val e = graph.edges[top.edge]
                if (e.length - top.progress <= step * SNAP_STEPS) {
                    corner = if (top.forward) e.b else e.a
                    virtual = true
                }
            }

            // just left a corner and the finger is really pointing at another stroke: switch
            if (node < 0 && !virtual && !justEntered && trySwitch(tx, ty)) {
                justEntered = true
                continue
            }

            if (corner >= 0) {
                // On a corner: choose the stroke the finger is pointing along. Comparing directions
                // (not distances) keeps 3-4 strokes leaving one corner from being mixed up.
                val cn = graph.nodes[corner]
                val vx = tx - cn.x
                val vy = ty - cn.y
                val vl = hypot(vx, vy)
                if (vl >= step * COMMIT_STEPS) {
                    var bestCos = MIN_COS
                    for (id in graph.incident[corner]) {
                        if (used[id]) continue
                        val e = graph.edges[id]
                        val p = min(look, e.length)
                        for (fwd in booleanArrayOf(true, false)) {
                            if (fwd && e.a != corner) continue
                            if (!fwd && e.b != corner) continue
                            e.pointAt(if (fwd) p else e.length - p, cand)
                            val c = cosine(cand[0] - cn.x, cand[1] - cn.y, vx, vy, vl)
                            if (c > bestCos) { bestCos = c; action = ENTER; aEdge = id; aForward = fwd }
                        }
                    }
                    if (top != null) {
                        val e = graph.edges[top.edge]
                        e.pointAt(distAt(top, max(0f, e.length - look)), cand)
                        val c = cosine(cand[0] - cn.x, cand[1] - cn.y, vx, vy, vl)
                        if (c > bestCos + RETRACT_MARGIN) { bestCos = c; action = RETRACT }
                    }
                } else if (!virtual) {
                    break
                } else {
                    holdBack = true // finger still close to the corner we are about to reach: do not slide back
                }
            }
            if (action == NONE && node < 0 && top != null) {
                // inside a stroke: just slide along it towards the finger
                val e = graph.edges[top.edge]
                if (top.progress < e.length - EPS) {
                    e.pointAt(distAt(top, min(e.length, top.progress + step)), cand)
                    val d = sq(cand[0] - tx, cand[1] - ty)
                    if (d < best) { best = d; action = ADVANCE }
                }
                if (!justEntered && !holdBack) {
                    val back = top.progress - step
                    e.pointAt(distAt(top, if (back <= EPS) 0f else back), cand)
                    val d = sq(cand[0] - tx, cand[1] - ty)
                    if (d < best) { best = d; action = RETRACT }
                }
            }
            justEntered = false
            when (action) {
                NONE -> break
                ADVANCE -> {
                    val e = graph.edges[top!!.edge]
                    val np = min(e.length, top.progress + step)
                    travelled += np - top.progress
                    top.progress = np
                }
                RETRACT -> {
                    val back = top!!.progress - step
                    if (back <= EPS) {
                        travelled += top.progress
                        used[top.edge] = false
                        runs.removeAt(runs.size - 1)
                    } else {
                        travelled += step
                        top.progress = back
                    }
                }
                ENTER -> {
                    if (virtual) {
                        // finish the stroke we were on, then turn onto the new one
                        val e0 = graph.edges[top!!.edge]
                        travelled += e0.length - top.progress
                        top.progress = e0.length
                    }
                    val e = graph.edges[aEdge]
                    val p = min(step, e.length)
                    used[aEdge] = true
                    runs.add(Run(aEdge, aForward, p))
                    travelled += p
                    justEntered = true
                }
            }
        }
        if (!rerouting && tryReroute(tx, ty)) {
            rerouting = true
            travelled += move(tx, ty)
            rerouting = false
        }
        return travelled
    }

    private var rerouting = false

    /** Nearest point of edge [e] to (fx, fy): distance and how far along the edge (from node a) it is. */
    private fun nearestOn(e: GEdge, fx: Float, fy: Float, out: FloatArray) {
        var bestD = Float.MAX_VALUE
        var bestAlong = 0f
        for (i in 0 until e.count - 1) {
            val x0 = e.pts[2 * i]; val y0 = e.pts[2 * i + 1]
            val dx = e.pts[2 * i + 2] - x0; val dy = e.pts[2 * i + 3] - y0
            val l2 = dx * dx + dy * dy
            val t = if (l2 <= 1e-6f) 0f else (((fx - x0) * dx + (fy - y0) * dy) / l2).coerceIn(0f, 1f)
            val d = hypot(x0 + dx * t - fx, y0 + dy * t - fy)
            if (d < bestD) { bestD = d; bestAlong = e.cum[i] + (e.cum[i + 1] - e.cum[i]) * t }
        }
        out[0] = bestD
        out[1] = bestAlong
    }

    /**
     * The head can end up on the wrong stroke where several leave one corner at nearly the same
     * angle (petals of a rose, a crowded star). Then it sits far from the finger and greedy
     * movement cannot get out. Look at the last few corners: if another stroke leaving one of them
     * runs much closer to the finger, take the lit line back to that corner and go that way.
     */
    private fun tryReroute(tx: Float, ty: Float): Boolean {
        if (runs.isEmpty()) return false
        val pos = FloatArray(2)
        headPos(pos)
        val cur = hypot(pos[0] - tx, pos[1] - ty)
        if (cur < step * REROUTE_STEPS) return false
        val res = FloatArray(2)
        var bestD = Float.MAX_VALUE
        var bestRun = -1
        var bestEdge = -1
        var bestFwd = true
        var back = 0f
        var i = runs.size - 1
        while (i >= 0 && i >= runs.size - REROUTE_RUNS) {
            back += runs[i].progress
            if (back > step * REROUTE_BACK_STEPS) break
            val r = runs[i]
            val re = graph.edges[r.edge]
            val node = if (r.forward) re.a else re.b
            for (id in graph.incident[node]) {
                val e = graph.edges[id]
                var free = !used[id]
                if (!free) for (k in i until runs.size) if (runs[k].edge == id) { free = true; break }
                if (!free) continue
                for (fwd in booleanArrayOf(true, false)) {
                    if (fwd && e.a != node) continue
                    if (!fwd && e.b != node) continue
                    if (id == r.edge && fwd == r.forward) continue
                    nearestOn(e, tx, ty, res)
                    if (res[0] < bestD) { bestD = res[0]; bestRun = i; bestEdge = id; bestFwd = fwd }
                }
            }
            i--
        }
        if (bestRun < 0) return false
        if (bestD > step * REROUTE_NEAR_STEPS || bestD > cur * 0.5f) return false
        while (runs.size > bestRun) {
            used[runs.last().edge] = false
            runs.removeAt(runs.size - 1)
        }
        val e = graph.edges[bestEdge]
        used[bestEdge] = true
        runs.add(Run(bestEdge, bestFwd, min(step, e.length)))
        return true
    }

    // ------------------------------------------------------------------ hint

    fun hint(): Hint? {
        val unused = used.map { !it }.toBooleanArray()
        if (runs.isEmpty() && startNode < 0) {
            for (n in graph.nodes) if (feasibleFrom(n.id, unused)) return Hint.StartAt(n.id)
            return null
        }
        val top = runs.lastOrNull()
        val node = locationNode()
        if (top != null && node < 0) return Hint.Follow(top.edge, top.forward, top.progress)
        if (node < 0) return null
        for (id in graph.incident[node]) {
            if (used[id]) continue
            val e = graph.edges[id]
            val options = ArrayList<Pair<Boolean, Int>>(2)
            if (e.a == node) options.add(true to e.b)
            if (e.b == node) options.add(false to e.a)
            for ((fwd, other) in options) {
                unused[id] = false
                val ok = feasibleFrom(other, unused)
                unused[id] = true
                if (ok) return Hint.Follow(id, fwd, 0f)
            }
        }
        return null
    }

    class HintStep(val edge: Int, val forward: Boolean, val from: Float)

    /** The whole route from the head to the end of the shape (Fleury), or null when the stroke is stuck. */
    fun hintRoute(): List<HintStep>? {
        val unused = BooleanArray(used.size) { !used[it] }
        val out = ArrayList<HintStep>()
        var cur: Int
        val top = runs.lastOrNull()
        if (runs.isEmpty() && startNode < 0) {
            cur = graph.nodes.firstOrNull { feasibleFrom(it.id, unused) }?.id ?: return null
        } else {
            val loc = locationNode()
            if (top != null && loc < 0) {
                val e = graph.edges[top.edge]
                out.add(HintStep(top.edge, top.forward, top.progress))
                cur = if (top.forward) e.b else e.a
            } else if (loc < 0) {
                return null
            } else {
                cur = loc
            }
        }
        while (unused.any { it }) {
            var moved = false
            for (id in graph.incident[cur]) {
                if (!unused[id]) continue
                val e = graph.edges[id]
                val fwd = e.a == cur
                val other = if (fwd) e.b else e.a
                unused[id] = false
                if (feasibleFrom(other, unused)) {
                    out.add(HintStep(id, fwd, 0f))
                    cur = other
                    moved = true
                    break
                }
                unused[id] = true
            }
            if (!moved) return null
        }
        return out
    }

    /** Can every edge still flagged in [free] be drawn in one stroke that starts at [node]? */
    private fun feasibleFrom(node: Int, free: BooleanArray): Boolean {
        val deg = IntArray(graph.nodes.size)
        val parent = IntArray(graph.nodes.size) { it }
        fun find(x: Int): Int {
            var r = x
            while (parent[r] != r) { parent[r] = parent[parent[r]]; r = parent[r] }
            return r
        }
        var any = false
        for (e in graph.edges) {
            if (!free[e.id]) continue
            any = true
            deg[e.a]++; deg[e.b]++
            parent[find(e.a)] = find(e.b)
        }
        if (!any) return true
        var root = -1
        var odd = 0
        for (n in graph.nodes) {
            if (deg[n.id] == 0) continue
            if (root < 0) root = find(n.id) else if (find(n.id) != root) return false
            if (deg[n.id] % 2 == 1) odd++
        }
        return when (odd) {
            0 -> deg[node] > 0
            2 -> deg[node] % 2 == 1
            else -> false
        }
    }

    /**
     * While the head is still close to the corner it just left, the first few pixels of a swipe may
     * have been read wrongly. Re-check the direction from the corner to the finger and, if another
     * stroke fits clearly better, undo the entered stroke and take that one instead.
     */
    private fun trySwitch(tx: Float, ty: Float): Boolean {
        val top = runs.lastOrNull() ?: return false
        val e = graph.edges[top.edge]
        if (top.progress >= step * SWITCH_STEPS || top.progress >= e.length - EPS) return false
        val entry = if (top.forward) e.a else e.b
        val n = graph.nodes[entry]
        val vx = tx - n.x
        val vy = ty - n.y
        val vl = hypot(vx, vy)
        if (vl < step * COMMIT_STEPS) return false
        val look = step * LOOKAHEAD_STEPS
        val p = FloatArray(2)
        fun score(edge: GEdge, fwd: Boolean): Float {
            val l = min(look, edge.length)
            edge.pointAt(if (fwd) l else edge.length - l, p)
            return cosine(p[0] - n.x, p[1] - n.y, vx, vy, vl)
        }
        var best = score(e, top.forward) + SWITCH_MARGIN
        var bestId = -1
        var bestFwd = true
        for (id in graph.incident[entry]) {
            if (used[id]) continue
            val o = graph.edges[id]
            for (fwd in booleanArrayOf(true, false)) {
                if (fwd && o.a != entry) continue
                if (!fwd && o.b != entry) continue
                val c = score(o, fwd)
                if (c > best) { best = c; bestId = id; bestFwd = fwd }
            }
        }
        if (bestId < 0) return false
        used[top.edge] = false
        runs.removeAt(runs.size - 1)
        used[bestId] = true
        runs.add(Run(bestId, bestFwd, min(step, graph.edges[bestId].length)))
        return true
    }

    private fun sq(dx: Float, dy: Float) = dx * dx + dy * dy

    private fun cosine(ax: Float, ay: Float, bx: Float, by: Float, bl: Float): Float {
        val al = hypot(ax, ay)
        return if (al < 1e-4f || bl < 1e-4f) -1f else (ax * bx + ay * by) / (al * bl)
    }

    companion object {
        /** finger must be this many steps away from a corner before a stroke is picked */
        private const val COMMIT_STEPS = 3f
        /** going back over the stroke must fit the finger this much better than a new stroke (cosine) */
        private const val RETRACT_MARGIN = 0.12f
        /** within this many steps of a corner the head counts as being on it */
        private const val SNAP_STEPS = 3f
        /** head farther than this from the finger may be on the wrong stroke */
        private const val REROUTE_STEPS = 16f
        private const val REROUTE_RUNS = 4
        private const val REROUTE_BACK_STEPS = 110f
        /** the other stroke must pass this close to the finger */
        private const val REROUTE_NEAR_STEPS = 12f
        /** a stroke can still be swapped for a better-fitting one within this many steps of its corner */
        private const val SWITCH_STEPS = 15f
        /** the other stroke must fit this much better (cosine) before we swap */
        private const val SWITCH_MARGIN = 0.12f
        /** strokes leaving a corner are compared by where they are this many steps further on */
        private const val LOOKAHEAD_STEPS = 8f
        /** a stroke must be within ~73 degrees of the finger direction to be taken */
        private const val MIN_COS = 0.3f
        private const val EPS = 0.01f
        private const val MIN_GAIN = 0.05f
        private const val MAX_ITER = 900
        private const val NONE = 0
        private const val ADVANCE = 1
        private const val RETRACT = 2
        private const val ENTER = 3
    }
}
