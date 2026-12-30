package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

/** A short strip of line drawn in a [LineStyle], animated like the real thing. */
class LineStylePreviewView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val d = resources.displayMetrics.density
    // the card is small: the sample line is a slimmer version of the one on the board
    private val brush = LineBrush(d * 0.55f)
    private val path = Path()
    private var startNanos = 0L

    fun bind(style: LineStyle) {
        brush.style = style
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startNanos = System.nanoTime()
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        val time = (System.nanoTime() - startNanos) / 1e9f
        val x0 = width * 0.1f
        val x1 = width * 0.9f
        val y = height * 26f / 78f // Figma: the line sits 26 of 78dp from the top of the card
        path.reset()
        path.moveTo(x0, y)
        path.lineTo(x1, y)
        brush.drawGlow(canvas, path, 0.82f + 0.18f * kotlin.math.sin(time * 9f), 1f, false)
        val piece = 3.3f * d
        val n = max(1, ((x1 - x0) / piece).toInt())
        for (layer in 0 until LineBrush.LAYERS) {
            for (i in 0 until n) {
                val a = x0 + (x1 - x0) * i / n
                val b = x0 + (x1 - x0) * (i + 1) / n
                brush.piece(canvas, layer, a, y, b, y, a - x0, 0.7f, time, false, false)
            }
        }
        if (isAttachedToWindow) postInvalidateOnAnimation()
    }
}
