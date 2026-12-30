package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathDashPathEffect
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import androidx.core.graphics.ColorUtils
import com.romanticstickers.love.stickers.wasticker.couple.ui.rope_game.logic.RopeLevel
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Whole board is drawn on one Canvas (no child Views).
 *
 * Model (same idea as the reference game):
 *  - every rope is a soft, elastic chain of [N] points pinned to two nodes (position-based dynamics);
 *  - two ropes are tangled when they are hooked through each other by a RING. A ring is a single
 *    point that BOTH ropes pass through: each rope bends there, and dragging one rope drags the
 *    other along. The ring slides along both ropes as they move;
 *  - a ring comes off when it slides to the end of a rope, or when a rope is stretched too far;
 *  - a rope with no rings left is free and vanishes. All ropes gone = level complete.
 */
class RopeGameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private companion object {
        const val N = 14                    // points per rope
        const val VANISH_TIME = 0.62f
        const val SEG_STIFFNESS = 0.12f     // lower = more elastic (stretches / contracts more)
        const val BEND_STIFFNESS = 0.25f    // lower = sharper kinks
        const val RING_STIFFNESS = 0.55f    // how hard a ring holds both ropes on one point
        const val SLIP_STRETCH = 1.5f       // a rope stretched beyond this slips out of its rings
        const val RING_END_MARGIN = 1.0f    // ring this close (in points) to a rope end falls off
    }

    interface Listener {
        fun onMovesChanged(moves: Int, canUndo: Boolean)
        fun onSolved()
    }

    var listener: Listener? = null

    val moves: Int get() = history.size
    val canUndo: Boolean get() = history.isNotEmpty() && !winning

    // ---------------------------------------------------------------- model
    private class Node(var dot: Int) {
        var x = 0f; var y = 0f
        var tx = 0f; var ty = 0f
        var scale = 0f; var scaleVel = 0f
        var targetScale = 1f
        var delay = 0f
        /** false once its rope is freed: the dot becomes available and it can't be grabbed. */
        var active = true
    }

    private class Ring(val a: Rope, val b: Rope, val gx: Float, val gy: Float) {
        var ia = 0f // position along rope a, in point units (0..N-1)
        var ib = 0f
    }

    private class Rope(val color: Int, val a: Node, val b: Node, val len: Float) {
        val dark = ColorUtils.blendARGB(color, Color.BLACK, 0.55f)
        val light = ColorUtils.blendARGB(color, Color.WHITE, 0.45f)
        var popped = false
        var vanishing = false
        var vanishT = 0f // seconds; negative = waiting for its turn
        var gone = false
        var freeT = 0f
        // Position-based-dynamics rope: px/py = now, qx/qy = previous step.
        // dx/dy = points actually drawn this frame (after the vanish transform)
        val px = FloatArray(N); val py = FloatArray(N)
        val qx = FloatArray(N); val qy = FloatArray(N)
        val dx = FloatArray(N); val dy = FloatArray(N)
        val myRings = ArrayList<Ring>()
        var ready = false
        var alpha = 1f
        var widthScale = 1f
        var thick = 1f      // squash & stretch: thinner when stretched, fatter when squeezed
        var stretch = 1f    // current length / natural length
        var vanish = 0f
    }

    private class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var life: Float, val maxLife: Float, val color: Int, val size: Float
    )

    private var level: RopeLevel? = null
    private var cols = 0
    private var rows = 0
    private var ropes: List<Rope> = emptyList()
    private var nodes: List<Node> = emptyList()
    private val rings = ArrayList<Ring>()
    private val history = ArrayList<IntArray>() // [nodeIndex, fromDot]
    private val particles = ArrayList<Particle>()
    private val order = ArrayList<Rope>()

    // ------------------------------------------------------------- geometry
    private var cell = 0f
    private var originX = 0f
    private var originY = 0f

    // ---------------------------------------------------------------- state
    private var dragNode: Node? = null
    private var hoverDot = -1
    private var winning = false
    private var solvedNotified = false
    private var lastFrame = 0L
    private var clock = 0f
    private val rnd = Random(7)

    // ---------------------------------------------------------------- paints
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD2D2F0.toInt() }
    private val originPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF858585.toInt() }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val twistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val nodeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF2BE04F.toInt(); style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val stamp = Path()

    private val palette = intArrayOf(
        0xFFE53935.toInt(), // red
        0xFFF7C81E.toInt(), // yellow
        0xFF1E88E5.toInt(), // blue
        0xFF2EB85C.toInt(), // green
        0xFFFF8A1F.toInt(), // orange
        0xFF9B51E0.toInt(), // purple
        0xFFFF5FA2.toInt(), // pink
        0xFF16BFD0.toInt(), // cyan
        0xFFA86A3D.toInt()  // brown
    )

    // ----------------------------------------------------------- public API
    fun loadLevel(l: RopeLevel, animate: Boolean = true) {
        level = l
        cols = l.cols; rows = l.rows
        winning = false; solvedNotified = false
        dragNode = null; hoverDot = -1
        history.clear(); particles.clear(); rings.clear()

        val n = ArrayList<Node>()
        val r = ArrayList<Rope>()
        l.ropes.forEach { spec ->
            val a = Node(spec.dotA); val b = Node(spec.dotB)
            n.add(a); n.add(b)
            r.add(Rope(palette[spec.colorIdx % palette.size], a, b, spec.len))
        }
        l.rings.forEach { spec ->
            val ring = Ring(r[spec.a], r[spec.b], spec.x, spec.y)
            rings.add(ring)
            r[spec.a].myRings.add(ring); r[spec.b].myRings.add(ring)
        }
        nodes = n; ropes = r
        layoutBoard()
        nodes.forEachIndexed { i, node ->
            node.x = dotX(node.dot); node.y = dotY(node.dot)
            node.tx = node.x; node.ty = node.y
            node.scale = if (animate) 0f else 1f
            node.scaleVel = 0f
            node.delay = if (animate) (i / 2) * 0.09f + (i % 2) * 0.04f else 0f
        }
        listener?.onMovesChanged(0, false)
        invalidate()
    }

    fun restart() { level?.let { loadLevel(it, animate = true) } }

    fun undo(): Boolean {
        if (!canUndo) return false
        val h = history.removeAt(history.size - 1)
        val node = nodes[h[0]]
        node.dot = h[1]
        node.tx = dotX(h[1]); node.ty = dotY(h[1])
        listener?.onMovesChanged(history.size, canUndo)
        invalidate()
        return true
    }

    // --------------------------------------------------------------- layout
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (level != null) {
            layoutBoard()
            nodes.forEach { if (it !== dragNode) { it.x = it.tx; it.y = it.ty } }
            ropes.forEach { it.ready = false }
        }
    }

    private fun layoutBoard() {
        if (width == 0 || height == 0 || cols == 0) return
        val pad = width * 0.06f
        cell = min((width - 2 * pad) / cols, (height - 2 * pad) / rows)
        originX = (width - cell * cols) / 2f
        originY = (height - cell * rows) / 2f

        val w = cell * 0.2f
        // slanted stamp = the diagonal strands of a twisted rope
        val s = cell * 0.075f
        val k = w * 0.55f
        val hh = w * 0.5f
        stamp.reset()
        stamp.moveTo(0f, -hh); stamp.lineTo(s, -hh); stamp.lineTo(s + k, hh); stamp.lineTo(k, hh); stamp.close()
        twistPaint.pathEffect = PathDashPathEffect(stamp, cell * 0.17f, 0f, PathDashPathEffect.Style.ROTATE)

        nodes.forEach { it.tx = dotX(it.dot); it.ty = dotY(it.dot) }
    }

    private fun dotX(dot: Int) = originX + ((dot % cols) + 0.5f) * cell
    private fun dotY(dot: Int) = originY + ((dot / cols) + 0.5f) * cell
    private val nodeRadius get() = cell * 0.33f

    private fun isFree(dot: Int, except: Node?) = nodes.none { it.active && it !== except && it.dot == dot }

    private fun nearestFreeDot(x: Float, y: Float, except: Node): Int {
        var best = -1
        var bestD = cell * 0.7f
        for (d in 0 until cols * rows) {
            if (!isFree(d, except)) continue
            val dist = hypot(x - dotX(d), y - dotY(d))
            if (dist < bestD) { bestD = dist; best = d }
        }
        return best
    }

    // ---------------------------------------------------------------- touch
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (winning || level == null) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                var best: Node? = null
                var bestD = cell * 0.6f
                for (n in nodes) {
                    if (!n.active) continue
                    val d = hypot(e.x - n.x, e.y - n.y)
                    if (d <= bestD) { bestD = d; best = n }
                }
                best ?: return true
                dragNode = best
                best.targetScale = 1.28f
                best.x = e.x; best.y = e.y
                hoverDot = nearestFreeDot(e.x, e.y, best)
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> dragNode?.let {
                it.x = e.x; it.y = e.y
                val h = nearestFreeDot(e.x, e.y, it)
                if (h != hoverDot) {
                    hoverDot = h
                    if (h >= 0) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragNode?.let { n ->
                n.targetScale = 1f
                val target = if (e.actionMasked == MotionEvent.ACTION_UP) hoverDot else -1
                if (target >= 0 && target != n.dot) {
                    history.add(intArrayOf(nodes.indexOf(n), n.dot))
                    n.dot = target
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    n.scaleVel = 3f // little squash-pop on landing
                    listener?.onMovesChanged(history.size, canUndo)
                }
                n.tx = dotX(n.dot); n.ty = dotY(n.dot)
                dragNode = null; hoverDot = -1
                invalidate()
            }
        }
        return true
    }

    // ----------------------------------------------------------------- draw
    override fun onDraw(canvas: Canvas) {
        if (level == null || cell == 0f) return
        val now = System.nanoTime()
        val dt = if (lastFrame == 0L) 0.016f else ((now - lastFrame) / 1e9f).coerceIn(0f, 0.05f)
        lastFrame = now
        clock += dt
        var busy = step(dt)

        // empty dots
        val dr = cell * 0.4f
        for (d in 0 until cols * rows) canvas.drawCircle(dotX(d), dotY(d), dr, dotPaint)
        // where the held node came from
        dragNode?.let { canvas.drawCircle(dotX(it.dot), dotY(it.dot), dr, originPaint) }
        if (hoverDot >= 0) drawTargetRing(canvas, hoverDot)

        // draw order: the rope being dragged is last (lifted above everything)
        val dragRope = ropes.firstOrNull { it.a === dragNode || it.b === dragNode }
        order.clear()
        ropes.forEach { if (it !== dragRope) order.add(it) }
        dragRope?.let { order.add(it) }
        order.forEach { prepareRope(it) }
        order.forEach { drawBody(canvas, it) }
        drawRingWeave(canvas)
        order.forEach { r ->
            drawNode(canvas, r, r.dx[0], r.dy[0], r.a.scale * r.widthScale, r.alpha, r.a === dragNode)
            drawNode(canvas, r, r.dx[N - 1], r.dy[N - 1], r.b.scale * r.widthScale, r.alpha, r.b === dragNode)
        }

        drawParticles(canvas)

        busy = busy || dragNode != null || winning || particles.isNotEmpty()
        if (busy) postInvalidateOnAnimation() else lastFrame = 0L
    }

    private fun step(dt: Float): Boolean {
        var busy = false
        val follow = 1f - exp(-dt * 24f)
        for (n in nodes) {
            if (n.delay > 0f) { n.delay -= dt; busy = true; continue }
            if (n !== dragNode) {
                n.x += (n.tx - n.x) * follow
                n.y += (n.ty - n.y) * follow
                if (abs(n.tx - n.x) > 0.5f || abs(n.ty - n.y) > 0.5f) busy = true else { n.x = n.tx; n.y = n.ty }
            }
            // spring for scale: gives the soft bounce when ropes spawn / nodes land
            n.scaleVel += (n.targetScale - n.scale) * 420f * dt
            n.scaleVel -= n.scaleVel * 15f * dt
            n.scale += n.scaleVel * dt
            if (abs(n.targetScale - n.scale) > 0.003f || abs(n.scaleVel) > 0.02f) busy = true
            else { n.scale = n.targetScale; n.scaleVel = 0f }
        }
        if (simulate(dt)) busy = true
        checkFree(dt)

        var allGone = true
        for (r in ropes) {
            if (r.gone) continue
            allGone = false
            if (!r.vanishing) continue
            r.vanishT += dt
            busy = true
            if (!r.popped && r.vanishT / VANISH_TIME >= 0.72f) { r.popped = true; burst(r) }
            if (r.vanishT >= VANISH_TIME) r.gone = true
        }
        if (allGone && ropes.isNotEmpty() && !solvedNotified) {
            solvedNotified = true
            winning = true
            postDelayed({ listener?.onSolved() }, 250)
        }
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            p.vy += cell * 5f * dt
            p.x += p.vx * dt; p.y += p.vy * dt
        }
        return busy
    }

    private fun abs(v: Float) = if (v < 0) -v else v

    /** A rope without any ring is untangled: after a brief moment it vanishes (the others stay). */
    private fun checkFree(dt: Float) {
        var k = 0
        for (r in ropes) {
            if (r.vanishing) continue
            if (r.myRings.any { it in rings }) { r.freeT = 0f; continue }
            r.freeT += dt
            if (r.freeT >= 0.25f) {
                r.vanishing = true
                r.vanishT = -k * 0.12f
                r.a.active = false; r.b.active = false
                k++
            }
        }
        if (k > 0) {
            history.clear() // vanished ropes can't be restored by undo
            if (ropes.all { it.vanishing }) winning = true
            listener?.onMovesChanged(0, false)
        }
    }

    private fun burst(r: Rope) {
        val mx = (r.a.x + r.b.x) / 2f
        val my = (r.a.y + r.b.y) / 2f
        repeat(16) {
            val ang = rnd.nextFloat() * 2f * PI.toFloat()
            val sp = cell * (1.2f + rnd.nextFloat() * 2.4f)
            val c = if (it % 3 == 0) Color.WHITE else if (it % 2 == 0) r.light else r.color
            particles.add(Particle(mx, my, cos(ang) * sp, sin(ang) * sp - cell,
                0.55f + rnd.nextFloat() * 0.3f, 0.85f, c, cell * (0.035f + rnd.nextFloat() * 0.045f)))
        }
    }

    private fun drawParticles(canvas: Canvas) {
        for (p in particles) {
            val a = (p.life / p.maxLife).coerceIn(0f, 1f)
            sparkPaint.color = ColorUtils.setAlphaComponent(p.color, (a * 255).toInt())
            canvas.drawCircle(p.x, p.y, p.size * (0.4f + a), sparkPaint)
        }
    }

    private fun drawTargetRing(canvas: Canvas, dot: Int) {
        val cx = dotX(dot); val cy = dotY(dot)
        val pulse = 1f + 0.06f * sin(clock * 10f)
        val r = cell * 0.46f * pulse
        ringPaint.strokeWidth = cell * 0.055f
        canvas.drawCircle(cx, cy, r, ringPaint)
        // 4 ticks like the reference game's targeting reticle
        val t0 = r - cell * 0.05f; val t1 = r + cell * 0.1f
        for (k in 0 until 4) {
            val a = k * (PI / 2).toFloat()
            canvas.drawLine(cx + cos(a) * t0, cy + sin(a) * t0, cx + cos(a) * t1, cy + sin(a) * t1, ringPaint)
        }
    }

    // ------------------------------------------------------------ rope body
    private fun restOf(r: Rope) = r.len * cell / (N - 1)

    /** Lays the rope along node -> its rings (in order) -> node, and records where each ring sits. */
    private fun initChain(r: Rope) {
        val xs = ArrayList<Float>(); val ys = ArrayList<Float>()
        xs.add(r.a.x); ys.add(r.a.y)
        val ax = r.a.x; val ay = r.a.y
        val cx = r.b.x - ax; val cy = r.b.y - ay
        val sorted = r.myRings.filter { it in rings }.sortedBy {
            (originX + (it.gx + 0.5f) * cell - ax) * cx + (originY + (it.gy + 0.5f) * cell - ay) * cy
        }
        sorted.forEach { xs.add(originX + (it.gx + 0.5f) * cell); ys.add(originY + (it.gy + 0.5f) * cell) }
        xs.add(r.b.x); ys.add(r.b.y)
        val cum = FloatArray(xs.size)
        for (i in 1 until xs.size) cum[i] = cum[i - 1] + hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1])
        val total = max(cum.last(), 1f)
        var seg = 0
        for (i in 0 until N) {
            val s = total * i / (N - 1f)
            while (seg < xs.size - 2 && cum[seg + 1] < s) seg++
            val span = max(cum[seg + 1] - cum[seg], 1e-3f)
            val t = ((s - cum[seg]) / span).coerceIn(0f, 1f)
            r.px[i] = xs[seg] + (xs[seg + 1] - xs[seg]) * t
            r.py[i] = ys[seg] + (ys[seg + 1] - ys[seg]) * t
            r.qx[i] = r.px[i]; r.qy[i] = r.py[i]
        }
        sorted.forEachIndexed { k, ring ->
            val idx = cum[k + 1] / total * (N - 1)
            if (ring.a === r) ring.ia = idx else ring.ib = idx
        }
        r.ready = true
    }

    /**
     * Soft elastic ropes (position-based dynamics). Ends are pinned to the nodes; the rope keeps
     * its momentum, so dragging an end makes it trail and curl. Rings hold two ropes on one point.
     * Returns true while anything is still moving.
     */
    private fun simulate(dt: Float): Boolean {
        for (r in ropes) if (!r.gone && !r.ready) initChain(r)
        val steps = ceil(dt / (1f / 120f)).toInt().coerceIn(1, 6)
        val h = dt / steps
        val keep = exp(-h * 3.5f) // velocity damping (low = bouncier elastic)
        repeat(steps) {
            for (r in ropes) {
                if (r.gone) continue
                for (i in 1 until N - 1) {
                    val vx = (r.px[i] - r.qx[i]) * keep
                    val vy = (r.py[i] - r.qy[i]) * keep
                    r.qx[i] = r.px[i]; r.qy[i] = r.py[i]
                    r.px[i] += vx; r.py[i] += vy
                }
                pinEnds(r)
            }
            repeat(8) {
                for (r in ropes) {
                    if (r.gone) continue
                    val rest = restOf(r)
                    for (i in 0 until N - 1) constrain(r, i, i + 1, rest, SEG_STIFFNESS)
                    // bending resistance: stops the rope folding into a sharp kink
                    for (i in 0 until N - 2) constrain(r, i, i + 2, rest * 2f * 0.6f, BEND_STIFFNESS, onlyIfShorter = true)
                }
                for (ring in rings) holdRing(ring)
                for (r in ropes) if (!r.gone) pinEnds(r)
            }
        }
        updateRings()
        for (r in ropes) {
            if (r.gone) continue
            for (i in 1 until N - 1) {
                if (abs(r.px[i] - r.qx[i]) > 0.04f || abs(r.py[i] - r.qy[i]) > 0.04f) return true
            }
        }
        return false
    }

    private fun pinEnds(r: Rope) {
        r.px[0] = r.a.x; r.py[0] = r.a.y; r.qx[0] = r.a.x; r.qy[0] = r.a.y
        r.px[N - 1] = r.b.x; r.py[N - 1] = r.b.y; r.qx[N - 1] = r.b.x; r.qy[N - 1] = r.b.y
    }

    private fun constrain(r: Rope, i: Int, j: Int, rest: Float, stiff: Float, onlyIfShorter: Boolean = false) {
        val dx = r.px[j] - r.px[i]; val dy = r.py[j] - r.py[i]
        val d = hypot(dx, dy)
        if (d < 1e-4f) return
        if (onlyIfShorter && d >= rest) return
        val wi = if (i == 0) 0f else 1f
        val wj = if (j == N - 1) 0f else 1f
        val w = wi + wj
        if (w == 0f) return
        val k = (d - rest) / d * stiff / w
        r.px[i] += dx * k * wi; r.py[i] += dy * k * wi
        r.px[j] -= dx * k * wj; r.py[j] -= dy * k * wj
    }

    /** Pulls the ring's spot on rope A and its spot on rope B onto one common point. */
    private fun holdRing(ring: Ring) {
        val a = ring.a; val b = ring.b
        val ia = floor(ring.ia).toInt().coerceIn(0, N - 2); val fa = ring.ia - ia
        val ib = floor(ring.ib).toInt().coerceIn(0, N - 2); val fb = ring.ib - ib
        val ax = a.px[ia] * (1 - fa) + a.px[ia + 1] * fa; val ay = a.py[ia] * (1 - fa) + a.py[ia + 1] * fa
        val bx = b.px[ib] * (1 - fb) + b.px[ib + 1] * fb; val by = b.py[ib] * (1 - fb) + b.py[ib + 1] * fb
        val cx = (bx - ax) * 0.5f * RING_STIFFNESS; val cy = (by - ay) * 0.5f * RING_STIFFNESS
        movePointOnRope(a, ia, fa, cx, cy)
        movePointOnRope(b, ib, fb, -cx, -cy)
    }

    /** Moves the interpolated point (segment i, fraction f) by (cx, cy), spreading it over its 2 particles. */
    private fun movePointOnRope(r: Rope, i: Int, f: Float, cx: Float, cy: Float) {
        val mi = if (i == 0) 0f else 1f
        val mj = if (i + 1 == N - 1) 0f else 1f
        val denom = (1 - f) * (1 - f) * mi + f * f * mj
        if (denom < 1e-4f) return
        r.px[i] += cx * (1 - f) * mi / denom; r.py[i] += cy * (1 - f) * mi / denom
        r.px[i + 1] += cx * f * mj / denom; r.py[i + 1] += cy * f * mj / denom
    }

    /** Lets every ring slide along both ropes, and drops rings that fall off an end or are yanked out. */
    private fun updateRings() {
        for (r in ropes) {
            if (r.gone) continue
            var chain = 0f
            for (k in 0 until N - 1) chain += hypot(r.px[k + 1] - r.px[k], r.py[k + 1] - r.py[k])
            r.stretch = chain / (r.len * cell)
        }
        val it = rings.iterator()
        while (it.hasNext()) {
            val ring = it.next()
            val a = ring.a; val b = ring.b
            val ia = floor(ring.ia).toInt().coerceIn(0, N - 2); val fa = ring.ia - ia
            val ib = floor(ring.ib).toInt().coerceIn(0, N - 2); val fb = ring.ib - ib
            val mx = ((a.px[ia] * (1 - fa) + a.px[ia + 1] * fa) + (b.px[ib] * (1 - fb) + b.px[ib + 1] * fb)) / 2f
            val my = ((a.py[ia] * (1 - fa) + a.py[ia + 1] * fa) + (b.py[ib] * (1 - fb) + b.py[ib + 1] * fb)) / 2f
            ring.ia = project(a, ring.ia, mx, my)
            ring.ib = project(b, ring.ib, mx, my)
            val fellOff = ring.ia < RING_END_MARGIN || ring.ia > N - 1 - RING_END_MARGIN ||
                ring.ib < RING_END_MARGIN || ring.ib > N - 1 - RING_END_MARGIN
            val yanked = a.stretch > SLIP_STRETCH || b.stretch > SLIP_STRETCH
            if (fellOff || yanked) it.remove()
        }
    }

    /** Position along the rope (point units) of the spot nearest to (x, y), searched around [near]. */
    private fun project(r: Rope, near: Float, x: Float, y: Float): Float {
        val c = floor(near).toInt()
        var best = near; var bestD = Float.MAX_VALUE
        for (k in max(c - 3, 0)..min(c + 3, N - 2)) {
            val ex = r.px[k + 1] - r.px[k]; val ey = r.py[k + 1] - r.py[k]
            val len2 = ex * ex + ey * ey
            val u = if (len2 < 1e-6f) 0f else (((x - r.px[k]) * ex + (y - r.py[k]) * ey) / len2).coerceIn(0f, 1f)
            val d = hypot(x - (r.px[k] + ex * u), y - (r.py[k] + ey * u))
            if (d < bestD) { bestD = d; best = k + u }
        }
        return best
    }

    /** Fills the points to draw this frame (applies the vanish transform). */
    private fun prepareRope(r: Rope) {
        if (r.gone) { r.widthScale = 0f; r.alpha = 0f; return }
        val v = if (r.vanishing) (max(0f, r.vanishT) / VANISH_TIME).coerceIn(0f, 1f) else 0f
        r.vanish = v
        val pull = v * v
        val mx = (r.px[0] + r.px[N - 1]) / 2f
        val my = (r.py[0] + r.py[N - 1]) / 2f
        for (i in 0 until N) {
            r.dx[i] = r.px[i] + (mx - r.px[i]) * pull
            r.dy[i] = r.py[i] + (my - r.py[i]) * pull
        }
        val pop = if (v <= 0f) 1f else if (v < 0.25f) 1f + 0.3f * (v / 0.25f)
        else 1.3f * (1f - (v - 0.25f) / 0.75f).let { it * it }
        r.alpha = (1f - v * v).coerceIn(0f, 1f)
        // ropes also "grow" thin while their nodes are still popping in
        r.widthScale = (pop * min(1f, min(r.a.scale, r.b.scale))).coerceAtLeast(0f)
        val target = (1f / sqrt(r.stretch.coerceAtLeast(0.2f))).coerceIn(0.72f, 1.22f)
        r.thick += (target - r.thick) * 0.25f
    }

    /** Catmull-Rom spline through points [from]..[to] -> smooth cubic path. */
    private fun buildPath(xs: FloatArray, ys: FloatArray, from: Int, to: Int) {
        path.reset()
        path.moveTo(xs[from], ys[from])
        for (i in from until to) {
            val i0 = max(i - 1, 0); val i3 = min(i + 2, N - 1)
            path.cubicTo(
                xs[i] + (xs[i + 1] - xs[i0]) / 6f, ys[i] + (ys[i + 1] - ys[i0]) / 6f,
                xs[i + 1] - (xs[i3] - xs[i]) / 6f, ys[i + 1] - (ys[i3] - ys[i]) / 6f,
                xs[i + 1], ys[i + 1]
            )
        }
    }

    private fun strokeRope(canvas: Canvas, r: Rope, twist: Boolean) {
        val a = (r.alpha * 255).toInt()
        outlinePaint.color = ColorUtils.setAlphaComponent(r.dark, a)
        fillPaint.color = ColorUtils.setAlphaComponent(r.color, a)
        twistPaint.color = ColorUtils.setAlphaComponent(r.light, a)
        outlinePaint.strokeWidth = cell * 0.3f * r.widthScale * r.thick
        fillPaint.strokeWidth = cell * 0.2f * r.widthScale * r.thick
        canvas.drawPath(path, outlinePaint)
        canvas.drawPath(path, fillPaint)
        if (twist) canvas.drawPath(path, twistPaint)
    }

    private fun drawBody(canvas: Canvas, r: Rope) {
        if (r.widthScale <= 0.01f) return
        buildPath(r.dx, r.dy, 0, N - 1)
        strokeRope(canvas, r, r.vanish == 0f)
    }

    /**
     * Chain-link look at every ring: the rope drawn first is brought back on top for the stretch
     * leading up to the ring, so it passes OVER the other rope on one side and UNDER it on the other.
     */
    private fun drawRingWeave(canvas: Canvas) {
        if (rings.isEmpty()) return
        outlinePaint.strokeCap = Paint.Cap.BUTT
        fillPaint.strokeCap = Paint.Cap.BUTT
        for (ring in rings) {
            val a = ring.a; val b = ring.b
            if (a.widthScale < 0.99f || b.widthScale < 0.99f) continue
            val early = if (order.indexOf(a) < order.indexOf(b)) a else b
            val idx = if (early === a) ring.ia else ring.ib
            val from = max(floor(idx - 1.6f).toInt(), 0)
            val to = min(ceil(idx).toInt(), N - 1)
            if (to <= from) continue
            buildPath(early.dx, early.dy, from, to)
            strokeRope(canvas, early, true)
        }
        outlinePaint.strokeCap = Paint.Cap.ROUND
        fillPaint.strokeCap = Paint.Cap.ROUND
    }

    private fun drawNode(canvas: Canvas, r: Rope, x: Float, y: Float, scale: Float, alpha: Float, lifted: Boolean) {
        if (scale <= 0.01f) return
        val rad = nodeRadius * scale
        val a = (alpha * 255).toInt()
        if (lifted) {
            shadowPaint.alpha = 60
            canvas.drawCircle(x + cell * 0.06f, y + cell * 0.12f, rad, shadowPaint)
        }
        nodePaint.color = ColorUtils.setAlphaComponent(r.dark, a)
        canvas.drawCircle(x, y, rad, nodePaint)
        nodePaint.color = ColorUtils.setAlphaComponent(r.color, a)
        canvas.drawCircle(x, y, rad * 0.84f, nodePaint)
        // inner ring = the eyelet the rope is tied through
        nodeStroke.strokeWidth = rad * 0.2f
        nodeStroke.color = ColorUtils.setAlphaComponent(ColorUtils.blendARGB(r.color, Color.BLACK, 0.28f), a)
        canvas.drawCircle(x, y, rad * 0.5f, nodeStroke)
        nodePaint.color = ColorUtils.setAlphaComponent(Color.WHITE, (alpha * 190).toInt())
        canvas.drawCircle(x - rad * 0.3f, y - rad * 0.32f, rad * 0.16f, nodePaint)
    }
}
