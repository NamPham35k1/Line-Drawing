package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineGraph
import kotlin.math.max
import kotlin.math.min

/** Tiny preview of a level's shape for the level list. */
class LevelThumbView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        strokeWidth = 2.4f * d
    }
    private val path = Path()
    private var graph: LineGraph? = null

    fun bind(g: LineGraph, color: Int) {
        graph = g
        paint.color = color
        rebuild()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        val g = graph ?: return
        if (width == 0 || height == 0) return
        val b = g.bounds()
        val bw = max(1f, b[2] - b[0])
        val bh = max(1f, b[3] - b[1])
        val pad = 6f * d
        val scale = min((width - 2 * pad) / bw, (height - 2 * pad) / bh)
        val dx = (width - bw * scale) / 2f - b[0] * scale
        val dy = (height - bh * scale) / 2f - b[1] * scale
        path.reset()
        for (e in g.edges) {
            path.moveTo(e.pts[0] * scale + dx, e.pts[1] * scale + dy)
            for (i in 1 until e.count) path.lineTo(e.pts[2 * i] * scale + dx, e.pts[2 * i + 1] * scale + dy)
        }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPath(path, paint)
    }
}
