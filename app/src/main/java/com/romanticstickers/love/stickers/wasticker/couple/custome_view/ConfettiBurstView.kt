package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Full-screen confetti + star explosion shown when a level is completed. Never eats touches. */
class ConfettiBurstView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private class Piece(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val size: Float, val color: Int, var rot: Float, val spin: Float,
        var life: Float, val maxLife: Float, val star: Boolean
    )

    private val d = resources.displayMetrics.density
    private val colors = intArrayOf(
        0xFFFF4F6D.toInt(), 0xFFFFD23F.toInt(), 0xFF3FD8FF.toInt(), 0xFF7CFF6B.toInt(),
        0xFFFF9A1F.toInt(), 0xFFB388FF.toInt(), 0xFFFFFFFF.toInt()
    )
    private val pieces = ArrayList<Piece>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPath = Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) 1f else 0.45f
            val a = Math.toRadians(-90.0 + 36.0 * i)
            val px = (r * cos(a)).toFloat()
            val py = (r * sin(a)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    private var last = 0L

    fun burst(count: Int = 150) {
        if (width == 0) { post { burst(count) }; return }
        repeat(count) {
            val ang = Random.nextFloat() * 6.2832f
            val sp = (160f + Random.nextFloat() * 620f) * d
            val life = 1.6f + Random.nextFloat() * 1.4f
            pieces.add(
                Piece(
                    width * (0.2f + Random.nextFloat() * 0.6f), height * (0.3f + Random.nextFloat() * 0.3f),
                    cos(ang) * sp, sin(ang) * sp - 260f * d,
                    (3f + Random.nextFloat() * 5f) * d, colors[Random.nextInt(colors.size)],
                    Random.nextFloat() * 360f, (Random.nextFloat() - 0.5f) * 720f,
                    life, life, Random.nextFloat() < 0.28f
                )
            )
        }
        last = 0L
        invalidate()
    }

    fun clear() { pieces.clear(); invalidate() }

    override fun onDraw(canvas: Canvas) {
        if (pieces.isEmpty()) return
        val now = System.nanoTime()
        val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.05f)
        last = now
        val it = pieces.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f || p.y > height + p.size * 4) { it.remove(); continue }
            p.vy += 520f * d * dt
            p.vx *= (1f - 1.4f * dt)
            p.vy *= (1f - 0.7f * dt)
            p.x += p.vx * dt; p.y += p.vy * dt; p.rot += p.spin * dt
            val a = (p.life / p.maxLife).coerceIn(0f, 1f)
            paint.color = (p.color and 0x00FFFFFF) or ((255 * minOf(1f, a * 2.5f)).toInt() shl 24)
            canvas.save()
            canvas.translate(p.x, p.y)
            canvas.rotate(p.rot)
            if (p.star) {
                canvas.scale(p.size * 1.5f, p.size * 1.5f)
                canvas.drawPath(starPath, paint)
            } else {
                canvas.drawRect(-p.size, -p.size * 0.45f, p.size, p.size * 0.45f, paint)
            }
            canvas.restore()
        }
        if (pieces.isNotEmpty()) postInvalidateOnAnimation()
    }
}
