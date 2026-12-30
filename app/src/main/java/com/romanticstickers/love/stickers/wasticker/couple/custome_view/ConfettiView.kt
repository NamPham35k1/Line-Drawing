package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.random.Random

/** Lightweight falling confetti for the "Level completed" overlay. */
class ConfettiView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private class Piece(
        var x: Float, var y: Float, val vx: Float, val vy: Float,
        val size: Float, val color: Int, var rot: Float, val spin: Float
    )

    private val colors = intArrayOf(
        0xFFFF5252.toInt(), 0xFFFFD740.toInt(), 0xFF40C4FF.toInt(),
        0xFF69F0AE.toInt(), 0xFFFF80AB.toInt(), 0xFFB388FF.toInt()
    )
    private val pieces = ArrayList<Piece>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var last = 0L
    private var running = false

    fun burst(count: Int = 90) {
        if (width == 0) { post { burst(count) }; return }
        val d = resources.displayMetrics.density
        pieces.clear()
        repeat(count) {
            pieces.add(Piece(
                Random.nextFloat() * width, -Random.nextFloat() * height * 0.4f,
                (Random.nextFloat() - 0.5f) * 80f * d, (120f + Random.nextFloat() * 260f) * d,
                (4f + Random.nextFloat() * 5f) * d, colors[Random.nextInt(colors.size)],
                Random.nextFloat() * 360f, (Random.nextFloat() - 0.5f) * 540f
            ))
        }
        running = true; last = 0L
        invalidate()
    }

    fun stop() { running = false; pieces.clear(); invalidate() }

    override fun onDraw(canvas: Canvas) {
        if (!running) return
        val now = System.nanoTime()
        val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.05f)
        last = now
        var alive = false
        for (p in pieces) {
            p.x += p.vx * dt; p.y += p.vy * dt; p.rot += p.spin * dt
            if (p.y < height + p.size) alive = true else continue
            paint.color = p.color
            canvas.save()
            canvas.rotate(p.rot, p.x, p.y)
            canvas.drawRect(p.x - p.size, p.y - p.size * 0.5f, p.x + p.size, p.y + p.size * 0.5f, paint)
            canvas.restore()
        }
        if (alive) postInvalidateOnAnimation() else running = false
    }
}
