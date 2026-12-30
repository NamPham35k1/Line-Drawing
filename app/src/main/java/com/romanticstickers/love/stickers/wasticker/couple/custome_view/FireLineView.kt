package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineGraph
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineTracer
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * "One line draw" board. The shape is drawn as a dull slate outline; dragging a finger along it
 * lights the traced part up as a shimmering fire line with embers flying off the head.
 */
class FireLineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface Listener {
        fun onProgress(fraction: Float)
        fun onSolved()
        /** The finger was lifted before the shape was finished: the stroke is lost. */
        fun onStrokeBroken()
    }

    var listener: Listener? = null

    /** Look of the glowing line. */
    var lineStyle: LineStyle = LineStyles.DEFAULT
        set(value) {
            field = value
            brush.style = value
            invalidate()
        }

    private val d = resources.displayMetrics.density
    private val lineWidth = 11f * d
    private val startRadius = 68f * d     // how close to a corner you must touch to start
    private val grabRadius = 90f * d       // how close to the flame head you must touch to keep going
    private val failMs = 700L
    private val LEAD_MS = 22f        // how far ahead (in ms of finger motion) the flame is aimed
    private val MAX_LEAD_DP = 14f    // never aim further ahead than this

    private var failing = false
    private var failStart = 0L
    private val padding = 30f * d

    private var source: LineGraph? = null
    private var graph: LineGraph? = null
    private var tracer: LineTracer? = null
    private val basePaths = ArrayList<Path>()

    private var dragging = false
    // finger minus flame head at touch-down. It only steers the very first move (a touch that is a
    // bit off the corner must not tilt the direction) and fades to 0 over [offsetDecay] of finger
    // travel, after which the flame always sits on the point of the line closest to the finger.
    private var offX = 0f
    private var offY = 0f
    private var prevX = 0f
    private var prevY = 0f
    private var prevT = 0L
    private var velX = 0f          // finger velocity, px per millisecond
    private var velY = 0f
    private var lastMoveNanos = 0L
    private var leadActive = false
    private var lastFx = 0f
    private var lastFy = 0f
    private var fingerTravel = 0f
    private val offsetDecay = 80f * d
    private var touchX = 0f
    private var touchY = 0f
    private var solved = false
    private var lastFraction = -1f

    // --- paints
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        color = 0xFF4D586B.toInt(); strokeWidth = lineWidth
    }
    private val baseEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        color = 0xFF5F6B80.toInt(); strokeWidth = lineWidth * 0.35f
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val brush = LineBrush(d)
    private val litPath = Path()
    private val hintPath = Path()

    // --- particles
    private class Ember(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var life: Float, val maxLife: Float, val size: Float
    )

    private class Twinkle(val x: Float, val y: Float, var life: Float, val maxLife: Float, val size: Float)

    private val embers = ArrayList<Ember>()
    private val twinkles = ArrayList<Twinkle>()
    private val tmp = FloatArray(2)

    // --- hint
    private var hint: LineTracer.Hint? = null
    private var hintUntil = 0L

    private var lastNanos = 0L
    private var time = 0f

    // ------------------------------------------------------------------ public api

    // ---- tutorial demo: the flame draws the shape by itself while a hand follows it
    /** Called every frame while the demo runs: hand position in this view, and whether it is visible. */
    var demoHand: ((Float, Float, Boolean) -> Unit)? = null
    /** Fired once when the demo has drawn the whole shape. */
    var onDemoDone: (() -> Unit)? = null
    private var demo = false
    private var demoPts = FloatArray(0)
    private var demoCum = FloatArray(0)
    private var demoStart = -1
    private var demoDist = 0f
    private var demoPauseUntil = 0L

    fun startDemo() {
        val t = tracer ?: return
        if (!buildDemoPath(t.graph)) return
        t.reset()
        solved = false
        demo = true
        demoDist = 0f
        demoPauseUntil = System.nanoTime() + 700_000_000L
        invalidate()
    }

    fun stopDemo() {
        if (!demo) return
        demo = false
        demoHand?.invoke(0f, 0f, false)
        tracer?.reset()
        invalidate()
    }

    private fun buildDemoPath(g: LineGraph): Boolean {
        if (g.edges.isEmpty()) return false
        val n = g.nodes.size
        val deg = IntArray(n)
        for (e in g.edges) { deg[e.a]++; deg[e.b]++ }
        val start = g.nodes.firstOrNull { deg[it.id] % 2 == 1 }?.id ?: g.edges[0].a
        val usedE = BooleanArray(g.edges.size)
        val ptr = IntArray(n)
        val stackN = ArrayList<Int>(); val stackE = ArrayList<Int>()
        val out = ArrayList<Int>()
        stackN.add(start); stackE.add(-1)
        while (stackN.isNotEmpty()) {
            val v = stackN.last()
            var advanced = false
            while (ptr[v] < g.incident[v].size) {
                val id = g.incident[v][ptr[v]++]
                if (usedE[id]) continue
                usedE[id] = true
                val e = g.edges[id]
                val fwd = e.a == v
                stackN.add(if (fwd) e.b else e.a)
                stackE.add(id * 2 + (if (fwd) 0 else 1))
                advanced = true
                break
            }
            if (!advanced) {
                val code = stackE.removeAt(stackE.size - 1)
                stackN.removeAt(stackN.size - 1)
                if (code >= 0) out.add(code)
            }
        }
        out.reverse()
        if (out.size != g.edges.size) return false
        val pts = ArrayList<Float>()
        for (code in out) {
            val e = g.edges[code / 2]
            val fwd = code % 2 == 0
            val cnt = e.count
            for (k in 0 until cnt) {
                val i = if (fwd) k else cnt - 1 - k
                if (pts.isNotEmpty() && k == 0) continue
                pts.add(e.pts[2 * i]); pts.add(e.pts[2 * i + 1])
            }
        }
        demoPts = pts.toFloatArray()
        val m = demoPts.size / 2
        demoCum = FloatArray(m)
        for (i in 1 until m) {
            demoCum[i] = demoCum[i - 1] + hypot(demoPts[2 * i] - demoPts[2 * i - 2], demoPts[2 * i + 1] - demoPts[2 * i - 1])
        }
        demoStart = start
        return true
    }

    /** Static picture of the finished drawing (no touch, no celebration): the whole shape is lit. */
    fun showCompleted() {
        val t = tracer ?: return
        if (!buildDemoPath(t.graph)) return
        t.reset()
        t.begin(demoStart)
        val total = demoCum.last()
        var dist = 0f
        val step = 3f * d
        while (dist < total) {
            dist = minOf(total, dist + step)
            var i = 1
            while (i < demoCum.size - 1 && demoCum[i] < dist) i++
            val seg = demoCum[i] - demoCum[i - 1]
            val f = if (seg <= 1e-6f) 0f else (dist - demoCum[i - 1]) / seg
            t.move(
                demoPts[2 * i - 2] + (demoPts[2 * i] - demoPts[2 * i - 2]) * f,
                demoPts[2 * i - 1] + (demoPts[2 * i + 1] - demoPts[2 * i - 1]) * f
            )
        }
        t.move(demoPts[demoPts.size - 2], demoPts[demoPts.size - 1])
        demo = false
        solved = true
        dragging = false
        invalidate()
    }

    private fun stepDemo(t: LineTracer, dt: Float, now: Long) {
        if (now < demoPauseUntil) return
        val total = demoCum.last()
        val limit = total * 0.985f
        if (demoDist == 0f) t.begin(demoStart)
        demoDist += 150f * d * dt
        if (demoDist >= limit) {
            t.move(demoPts[demoPts.size - 2], demoPts[demoPts.size - 1])
            demoHand?.invoke(0f, 0f, false)
            demo = false
            demoDist = 0f
            onDemoDone?.invoke()
            return
        }
        var i = 1
        while (i < demoCum.size - 1 && demoCum[i] < demoDist) i++
        val seg = demoCum[i] - demoCum[i - 1]
        val f = if (seg <= 1e-6f) 0f else (demoDist - demoCum[i - 1]) / seg
        val x = demoPts[2 * i - 2] + (demoPts[2 * i] - demoPts[2 * i - 2]) * f
        val y = demoPts[2 * i - 1] + (demoPts[2 * i + 1] - demoPts[2 * i - 1]) * f
        t.move(x, y)
        demoHand?.invoke(x, y, true)
    }


    fun loadLevel(g: LineGraph) {
        demo = false
        source = g
        solved = false
        failing = false
        dragging = false
        hint = null
        stopHint()
        embers.clear(); twinkles.clear()
        lastFraction = -1f
        rebuild()
    }

    fun restart() {
        tracer?.reset()
        solved = false
        failing = false
        dragging = false
        hint = null
        stopHint()
        embers.clear(); twinkles.clear()
        notifyProgress()
        invalidate()
    }

    // ---- full hint: a glove runs along the whole remaining route
    /** Hand position (view coordinates) while a full hint plays; visible=false when it ends. */
    var hintHand: ((Float, Float, Boolean) -> Unit)? = null
    private var hintRun = false
    private var hintPts = FloatArray(0)
    private var hintCum = FloatArray(0)
    private var hintStartNs = 0L

    private fun stopHint() {
        if (!hintRun) return
        hintRun = false
        hintHand?.invoke(0f, 0f, false)
    }

    private fun startRouteHint(): Boolean {
        val t = tracer ?: return false
        val g = t.graph
        val route = t.hintRoute() ?: return false
        if (route.isEmpty()) return false
        val pts = ArrayList<Float>()
        for ((i, st) in route.withIndex()) {
            val e = g.edges[st.edge]
            val d0 = if (st.forward) st.from else 0f
            val d1 = if (st.forward) e.length else e.length - st.from
            val seg = ArrayList<Float>()
            e.walk(d0, d1, 6f * d) { x0, y0, x1, y1, _ ->
                if (seg.isEmpty()) { seg.add(x0); seg.add(y0) }
                seg.add(x1); seg.add(y1)
            }
            if (seg.isEmpty()) continue
            val n = seg.size / 2
            val order = if (st.forward) (0 until n) else (n - 1 downTo 0)
            for (k in order) {
                val x = seg[2 * k]
                val y = seg[2 * k + 1]
                if (pts.isNotEmpty() && i > 0 && pts.size >= 2 &&
                    abs(pts[pts.size - 2] - x) < 0.01f && abs(pts[pts.size - 1] - y) < 0.01f) continue
                pts.add(x); pts.add(y)
            }
        }
        if (pts.size < 4) return false
        hintPts = pts.toFloatArray()
        val m = hintPts.size / 2
        hintCum = FloatArray(m)
        for (i in 1 until m) {
            hintCum[i] = hintCum[i - 1] + hypot(hintPts[2 * i] - hintPts[2 * i - 2], hintPts[2 * i + 1] - hintPts[2 * i - 1])
        }
        hintRun = true
        hintStartNs = System.nanoTime()
        hint = null
        invalidate()
        return true
    }

    private fun drawHintRoute(canvas: Canvas, now: Long) {
        val total = hintCum.last()
        val speed = 260f * d
        val el = (now - hintStartNs) / 1e9f
        val dist = min(total, el * speed)
        val hold = el - total / speed
        if (hold > 0.8f) { stopHint(); return }
        val fade = if (hold > 0.3f) 1f - (hold - 0.3f) / 0.5f else 1f
        var i = 1
        while (i < hintCum.size - 1 && hintCum[i] < dist) i++
        val seg = hintCum[i] - hintCum[i - 1]
        val f = if (seg <= 1e-6f) 0f else ((dist - hintCum[i - 1]) / seg).coerceIn(0f, 1f)
        val hx = hintPts[2 * i - 2] + (hintPts[2 * i] - hintPts[2 * i - 2]) * f
        val hy = hintPts[2 * i - 1] + (hintPts[2 * i + 1] - hintPts[2 * i - 1]) * f
        hintPath.reset()
        hintPath.moveTo(hintPts[0], hintPts[1])
        for (k in 1 until i) hintPath.lineTo(hintPts[2 * k], hintPts[2 * k + 1])
        hintPath.lineTo(hx, hy)
        glowPaint.strokeWidth = lineWidth * 1.9f
        glowPaint.color = Color.argb((120 * fade).toInt(), 255, 214, 80)
        canvas.drawPath(hintPath, glowPaint)
        glowPaint.strokeWidth = lineWidth * 0.5f
        glowPaint.color = Color.argb((230 * fade).toInt(), 255, 240, 170)
        canvas.drawPath(hintPath, glowPaint)
        dotPaint.color = Color.argb((255 * fade).toInt(), 255, 214, 80)
        canvas.drawCircle(hx, hy, 6f * d, dotPaint)
        hintHand?.invoke(hx, hy, fade > 0.05f)
    }

    /** Flashes the next stroke. Returns false when the current stroke can no longer be finished. */
    fun showHint(): Boolean {
        if (failing || solved) return true
        if (startRouteHint()) return true
        val h = tracer?.hint()
        hint = h
        if (h == null) return false
        hintUntil = System.nanoTime() + 2_600_000_000L
        invalidate()
        return true
    }

    // ------------------------------------------------------------------ layout

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        val src = source ?: return
        if (width == 0 || height == 0) return
        val b = src.bounds()
        val bw = max(1f, b[2] - b[0])
        val bh = max(1f, b[3] - b[1])
        val scale = min((width - 2 * padding) / bw, (height - 2 * padding) / bh)
        val dx = (width - bw * scale) / 2f - b[0] * scale
        val dy = (height - bh * scale) / 2f - b[1] * scale
        val g = src.transformed(scale, dx, dy)
        graph = g
        tracer = LineTracer(g, 2f * d)
        failing = false
        basePaths.clear()
        for (e in g.edges) {
            val p = Path()
            p.moveTo(e.pts[0], e.pts[1])
            for (i in 1 until e.count) p.lineTo(e.pts[2 * i], e.pts[2 * i + 1])
            basePaths.add(p)
        }
        notifyProgress()
        invalidate()
    }

    // ------------------------------------------------------------------ touch

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val t = tracer ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (demo) stopDemo()
                if (solved || failing) return false
                touchX = event.x; touchY = event.y
                var grabbed = false
                if (t.runs.isNotEmpty() && t.headPos(tmp) &&
                    hypot(tmp[0] - event.x, tmp[1] - event.y) <= grabRadius
                ) {
                    grabbed = true
                } else if (t.runs.isEmpty()) {
                    // a stroke always starts on a corner/end point of the shape
                    val n = t.nearestNode(event.x, event.y, startRadius)
                    if (n >= 0) { t.begin(n); grabbed = true }
                }
                dragging = grabbed
                if (grabbed && t.headPos(tmp)) {
                    // The head follows how the finger MOVES, not where it is: touching a bit off the
                    // corner must not tilt the direction of the first move (same as the gray dot
                    // offset from the flame in the reference video).
                    offX = event.x - tmp[0]
                    offY = event.y - tmp[1]
                    lastFx = event.x
                    lastFy = event.y
                    fingerTravel = 0f
                    prevX = event.x
                    prevY = event.y
                    prevT = event.eventTime
                    velX = 0f
                    velY = 0f
                    leadActive = false
                }
                if (grabbed) {
                    // deliver touch events as they happen instead of once per frame: less lag
                    requestUnbufferedDispatch(event)
                    parent?.requestDisallowInterceptTouchEvent(true)
                    hint = null
                    stopHint()
                    invalidate()
                }
                return grabbed
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging) return false
                for (i in 0 until event.historySize) {
                    steer(event.getHistoricalX(i), event.getHistoricalY(i), event.getHistoricalEventTime(i))
                }
                steer(event.x, event.y, event.eventTime)
                touchX = event.x; touchY = event.y
                lastMoveNanos = System.nanoTime()
                leadActive = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasDragging = dragging
                dragging = false
                if (wasDragging && !solved && t.runs.isNotEmpty()) breakStroke()
                invalidate()
                return true
            }
        }
        return true
    }

    /** Finger lifted mid-way: the lit line flashes red, fades out and the drawing starts over. */
    private fun breakStroke() {
        failing = true
        failStart = System.nanoTime()
        hint = null
        stopHint()
        embers.clear(); twinkles.clear()
        listener?.onStrokeBroken()
    }

    /**
     * Feeds one finger sample to the tracer, aimed a few milliseconds ahead along the finger's own
     * velocity. Drawing/touch latency would otherwise leave the flame a little behind the finger.
     */
    private fun steer(x: Float, y: Float, timeMs: Long) {
        val dt = (timeMs - prevT).toFloat()
        if (dt > 0f) {
            velX = velX * 0.5f + (x - prevX) / dt * 0.5f
            velY = velY * 0.5f + (y - prevY) / dt * 0.5f
        }
        prevX = x; prevY = y; prevT = timeMs
        var lx = velX * LEAD_MS
        var ly = velY * LEAD_MS
        val len = hypot(lx, ly)
        val cap = MAX_LEAD_DP * d
        if (len > cap) { lx *= cap / len; ly *= cap / len }
        follow(x + lx, y + ly)
    }

    private fun follow(x: Float, y: Float) {
        val t = tracer ?: return
        fingerTravel += hypot(x - lastFx, y - lastFy)
        lastFx = x
        lastFy = y
        val keep = (1f - fingerTravel / offsetDecay).coerceIn(0f, 1f)
        val moved = t.move(x - offX * keep, y - offY * keep)
        if (moved > 0f && t.headPos(tmp)) {
            emitEmbers(tmp[0], tmp[1], min(8, 1 + (moved / (5f * d)).toInt()))
        }
        notifyProgress()
        if (!solved && t.isComplete()) {
            solved = true
            dragging = false
            celebrate()
            listener?.onSolved()
        }
    }

    private fun notifyProgress() {
        val f = tracer?.fraction() ?: 0f
        if (f != lastFraction) {
            lastFraction = f
            listener?.onProgress(f)
        }
    }

    // ------------------------------------------------------------------ particles

    private fun emitEmbers(x: Float, y: Float, n: Int) {
        if (embers.size > 420) return
        repeat(n) {
            val ang = Random.nextFloat() * 6.2832f
            val sp = (6f + Random.nextFloat() * 42f) * d
            val life = 0.35f + Random.nextFloat() * 0.55f
            embers.add(
                Ember(
                    x + (Random.nextFloat() - 0.5f) * lineWidth * 1.2f, y + (Random.nextFloat() - 0.5f) * lineWidth * 1.2f,
                    kotlin.math.cos(ang) * sp, kotlin.math.sin(ang) * sp - 12f * d,
                    life, 0.95f, (0.5f + Random.nextFloat() * 1.1f) * d
                )
            )
        }
    }

    private fun celebrate() {
        val g = graph ?: return
        repeat(160) {
            val e = g.edges[Random.nextInt(g.edges.size)]
            e.pointAt(Random.nextFloat() * e.length, tmp)
            emitEmbers(tmp[0], tmp[1], 1)
        }
    }

    private fun randomLitPoint(out: FloatArray): Boolean {
        val t = tracer ?: return false
        val g = graph ?: return false
        if (t.runs.isEmpty()) return false
        val r = t.runs[Random.nextInt(t.runs.size)]
        val e = g.edges[r.edge]
        val p = Random.nextFloat() * r.progress
        e.pointAt(if (r.forward) p else e.length - p, out)
        return true
    }

    private fun updateParticles(dt: Float) {
        val it = embers.iterator()
        while (it.hasNext()) {
            val e = it.next()
            e.life -= dt
            if (e.life <= 0f) { it.remove(); continue }
            e.x += e.vx * dt; e.y += e.vy * dt
            e.vy -= 55f * d * dt
            e.vx *= (1f - 1.6f * dt)
            e.vy *= (1f - 0.8f * dt)
        }
        val ti = twinkles.iterator()
        while (ti.hasNext()) {
            val w = ti.next()
            w.life -= dt
            if (w.life <= 0f) ti.remove()
        }
        // idle shimmer: sparkles + a few embers rising from the lit line
        val lit = tracer?.runs?.isNotEmpty() == true && !failing
        if (lit) {
            if (Random.nextFloat() < dt * 12f && twinkles.size < 24 && randomLitPoint(tmp)) {
                twinkles.add(Twinkle(tmp[0], tmp[1], 0.45f, 0.45f, (2f + Random.nextFloat() * 2.5f) * d))
            }
            if (Random.nextFloat() < dt * (if (solved) 70f else 9f) && randomLitPoint(tmp)) {
                emitEmbers(tmp[0], tmp[1], 1)
            }
            if (!solved && Random.nextFloat() < dt * 18f && tracer?.headPos(tmp) == true) {
                emitEmbers(tmp[0], tmp[1], 1)
            }
        }
    }

    // ------------------------------------------------------------------ drawing

    override fun onDraw(canvas: Canvas) {
        val g = graph ?: return
        val t = tracer ?: return
        val now = System.nanoTime()
        val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1e9f).coerceIn(0f, 0.05f)
        lastNanos = now
        time += dt

        if (demo) stepDemo(t, dt, now)

        // finger stopped: pull the flame back from its predicted spot onto the real touch point
        if (dragging && leadActive && now - lastMoveNanos > 45_000_000L) {
            leadActive = false
            velX = 0f; velY = 0f
            follow(touchX, touchY)
        }

        // finger lifted too early: after the red flash the whole drawing starts over
        var failT = 0f
        if (failing) {
            failT = ((now - failStart) / 1e6f / failMs).coerceIn(0f, 1f)
            if (failT >= 1f) {
                failing = false
                failT = 0f
                t.reset()
                embers.clear(); twinkles.clear()
                notifyProgress()
            }
        }
        updateParticles(dt)

        // 1. dull outline
        for (p in basePaths) canvas.drawPath(p, basePaint)
        for (p in basePaths) canvas.drawPath(p, baseEdgePaint)

        // 2. hint
        if (hintRun) drawHintRoute(canvas, now) else drawHint(canvas, g, now)

        // 3. fire line
        if (t.runs.isNotEmpty()) {
            if (failing) {
                val fade = (1f - failT)
                val alpha = (255 * fade * fade * (0.8f + 0.2f * sin(time * 55f))).toInt().coerceIn(0, 255)
                val save = canvas.save()
                canvas.translate(sin(time * 70f) * 5f * d * fade, 0f)
                canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), alpha)
                drawFire(canvas, g, t, true)
                canvas.restoreToCount(save)
            } else {
                drawFire(canvas, g, t, false)
            }
        }

        // 4. sparkles
        for (w in twinkles) {
            val a = (w.life / w.maxLife).coerceIn(0f, 1f)
            val s = w.size * (0.4f + 0.6f * sin(a * 3.1416f))
            ringPaint.color = Color.argb((255 * a).toInt(), 255, 244, 190)
            ringPaint.strokeWidth = max(1f, d * 1.1f)
            canvas.drawLine(w.x - s, w.y, w.x + s, w.y, ringPaint)
            canvas.drawLine(w.x, w.y - s, w.x, w.y + s, ringPaint)
            dotPaint.color = Color.argb((255 * a).toInt(), 255, 255, 235)
            canvas.drawCircle(w.x, w.y, s * 0.28f, dotPaint)
        }

        // 5. embers
        for (e in embers) {
            val a = (e.life / e.maxLife).coerceIn(0f, 1f)
            dotPaint.color = emberColor(a)
            canvas.drawCircle(e.x, e.y, e.size * (0.45f + 0.55f * a), dotPaint)
        }

        // 6. flame head + finger
        if (!solved && !failing && t.headPos(tmp)) drawHead(canvas, tmp[0], tmp[1], t.runs.isNotEmpty())
        if (dragging) {
            dotPaint.color = 0x66D0D0D0
            canvas.drawCircle(touchX, touchY, 12f * d, dotPaint)
            dotPaint.color = 0x99E6E6E6.toInt()
            canvas.drawCircle(touchX, touchY, 7f * d, dotPaint)
        }

        val hintLive = hint != null && now < hintUntil
        if (!hintLive) hint = null
        if (t.runs.isNotEmpty() || embers.isNotEmpty() || twinkles.isNotEmpty() || hintLive || hintRun || dragging || failing || demo) {
            postInvalidateOnAnimation()
        } else {
            lastNanos = 0L
        }
    }

    private fun drawFire(canvas: Canvas, g: LineGraph, t: LineTracer, red: Boolean) {
        litPath.reset()
        for (r in t.runs) {
            val e = g.edges[r.edge]
            val d0 = if (r.forward) 0f else e.length - r.progress
            val d1 = if (r.forward) r.progress else e.length
            var first = true
            e.walk(d0, d1, 6f * d) { x0, y0, x1, y1, _ ->
                if (first) { litPath.moveTo(x0, y0); first = false }
                litPath.lineTo(x1, y1)
            }
        }
        val pulse = 0.82f + 0.18f * sin(time * 9f)
        val boost = if (solved) 1.25f else 1f
        brush.drawGlow(canvas, litPath, pulse, boost, red)

        // flowing, shimmering body: wide body, bright middle, hot core
        val piece = 7f * d
        for (layer in 0 until LineBrush.LAYERS) {
            for (r in t.runs) {
                val e = g.edges[r.edge]
                val d0 = if (r.forward) 0f else e.length - r.progress
                val d1 = if (r.forward) r.progress else e.length
                val off = e.id * 1.7f
                e.walk(d0, d1, piece) { x0, y0, x1, y1, dd ->
                    brush.piece(canvas, layer, x0, y0, x1, y1, dd, off, time, solved, red)
                }
            }
        }
    }

    private fun drawHead(canvas: Canvas, x: Float, y: Float, started: Boolean) {
        val flick = 0.85f + 0.15f * sin(time * 17f) + 0.05f * sin(time * 31f)
        val s = if (started) 1f else 0.8f
        val st = brush.style
        dotPaint.color = (34 shl 24) or (st.glow and 0xFFFFFF)
        canvas.drawCircle(x, y, 30f * d * flick * s, dotPaint)
        dotPaint.color = (70 shl 24) or (st.bodyB and 0xFFFFFF)
        canvas.drawCircle(x, y, 19f * d * flick * s, dotPaint)
        dotPaint.color = (150 shl 24) or (st.midB and 0xFFFFFF)
        canvas.drawCircle(x, y, 11f * d * s, dotPaint)
        dotPaint.color = st.coreB
        canvas.drawCircle(x, y, 5.5f * d * s, dotPaint)
    }

    private fun drawHint(canvas: Canvas, g: LineGraph, now: Long) {
        val h = hint ?: return
        if (now >= hintUntil) return
        val left = (hintUntil - now) / 1e9f
        val fade = min(1f, left / 0.5f)
        val pulse = 0.5f + 0.5f * sin(time * 8f)
        when (h) {
            is LineTracer.Hint.StartAt -> {
                val n = g.nodes[h.node]
                ringPaint.color = Color.argb((255 * fade * (0.45f + 0.55f * pulse)).toInt(), 255, 214, 80)
                ringPaint.strokeWidth = 3f * d
                canvas.drawCircle(n.x, n.y, (14f + 10f * pulse) * d, ringPaint)
                dotPaint.color = Color.argb((255 * fade).toInt(), 255, 214, 80)
                canvas.drawCircle(n.x, n.y, 5f * d, dotPaint)
            }
            is LineTracer.Hint.Follow -> {
                val e = g.edges[h.edge]
                val d0 = if (h.forward) h.fromProgress else 0f
                val d1 = if (h.forward) e.length else e.length - h.fromProgress
                hintPath.reset()
                var first = true
                e.walk(d0, d1, 6f * d) { x0, y0, x1, y1, _ ->
                    if (first) { hintPath.moveTo(x0, y0); first = false }
                    hintPath.lineTo(x1, y1)
                }
                glowPaint.strokeWidth = lineWidth * 1.9f
                glowPaint.color = Color.argb((120 * fade * (0.4f + 0.6f * pulse)).toInt(), 255, 214, 80)
                canvas.drawPath(hintPath, glowPaint)
                glowPaint.strokeWidth = lineWidth * 0.5f
                glowPaint.color = Color.argb((230 * fade * (0.5f + 0.5f * pulse)).toInt(), 255, 240, 170)
                canvas.drawPath(hintPath, glowPaint)
            }
        }
    }

    private fun mix(a: Int, b: Int, t: Float): Int = brush.mix(a, b, t)

    /** a = remaining life 1 -> 0 : yellow -> orange -> red, fading out. */
    private fun emberColor(a: Float): Int {
        val s = brush.style
        val c = if (a > 0.5f) mix(s.midA, s.coreA, (a - 0.5f) * 2f)
        else mix(s.bodyA, s.midA, a * 2f)
        val alpha = (255 * min(1f, a * 1.6f)).toInt()
        return (c and 0x00FFFFFF) or (alpha shl 24)
    }
}
