package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.romanticstickers.love.stickers.wasticker.couple.R

/**
 * "IQ" bar (Figma "IQ / Progress", 328 x 70.36): four rank portraits over a thin track with four
 * milestones. The fill follows how much of the current shape is drawn; ranks that are reached light up.
 * All numbers below are the Figma values in dp for a 328dp wide bar; x positions scale with the width.
 */
class LineProgressView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val d = resources.displayMetrics.density
    private val rect = RectF()

    private val trackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = 0xA86C8FEE.toInt(); strokeWidth = 1f * d
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF091438.toInt() }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xA3FF8720.toInt() }
    private val msFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val msRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f * d }
    private val msDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val iqPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 19.82f * d
        typeface = ResourcesCompat.getFont(context, R.font.luckiest_guy_regular) ?: Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(1f * d, 0f, 2.2f * d, 0xFF101032.toInt())
    }

    private val crestGold = ContextCompat.getDrawable(context, R.drawable.b3_crest_a)!!.mutate()
    private val crestBlue = ContextCompat.getDrawable(context, R.drawable.b3_crest_b)!!.mutate()
    private val avatar = arrayOf(R.drawable.b3_av_baby, R.drawable.b3_av_explorer, R.drawable.b3_av_scholar, R.drawable.b3_av_einstein)
    private val avatarDraw = Array(4) { ContextCompat.getDrawable(context, avatar[it])!!.mutate() }

    private var shown = 0f
    private var target = 0f
    private var animator: ValueAnimator? = null

    /** [f] is 0..1: how much of the current shape is drawn. */
    fun setFraction(f: Float, animate: Boolean = true) {
        target = f.coerceIn(0f, 1f)
        animator?.cancel()
        if (!animate) {
            shown = target; invalidate(); return
        }
        animator = ValueAnimator.ofFloat(shown, target).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener { shown = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, widthMeasureSpec), (70.356f * d).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val u = width / 328f            // px per design dp, horizontally
        fun yy(v: Float) = v * d
        val msX = FloatArray(4) { (46.58f + 86.53f * it) * u }
        val msY = yy(57.48f)

        // "IQ" label
        iqPaint.shader = LinearGradient(0f, yy(45f), 0f, yy(62f),
            intArrayOf(0xFFFFFCC4.toInt(), 0xFFFFDF4D.toInt(), 0xFFFF9F19.toInt()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        canvas.drawText("IQ", 14.86f * d, yy(62f), iqPaint)

        // track: shadow body with a light rim, dark rail inside
        rect.set(44.59f * u, yy(51.53f), 308.18f * u, yy(63.42f))
        trackPaint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, 0xFF040926.toInt(), 0xFF314985.toInt(), Shader.TileMode.CLAMP)
        val r = 7.93f * d
        canvas.drawRoundRect(rect, r, r, trackPaint)
        canvas.drawRoundRect(rect, r, r, trackStroke)
        val railL = 46.57f * u
        val railR = 306.2f * u
        rect.set(railL, yy(53.51f), railR, yy(61.44f))
        canvas.drawRoundRect(rect, r, r, railPaint)

        // fill from the first milestone to the current progress
        val x = msX[0] + (msX[3] - msX[0]) * shown
        if (shown > 0.002f) {
            rect.set(railL, yy(53.51f), x.coerceAtLeast(railL + 8f * d), yy(61.44f))
            fillPaint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom,
                intArrayOf(0xFFFFF464.toInt(), 0xFFFF9C13.toInt(), 0xFFFF5F1A.toInt()), null, Shader.TileMode.CLAMP)
            rect.inset(0f, -1.5f * d)
            canvas.drawRoundRect(rect, r, r, glowPaint.apply { alpha = 70 })
            rect.inset(0f, 1.5f * d)
            canvas.drawRoundRect(rect, r, r, fillPaint)
        }

        for (i in 0..3) {
            val reached = shown >= i / 3f - 0.001f
            val mx = msX[i]

            // medallion behind the portrait (gold when reached, blue otherwise) and the portrait itself
            val crest = if (reached) crestGold else crestBlue
            val cw = 46.6f * d
            crest.setBounds((mx - cw / 2f).toInt(), yy(3.96f).toInt(), (mx + cw / 2f).toInt(), (yy(3.96f) + cw).toInt())
            crest.draw(canvas)
            val aw = 44f * d
            val av = avatarDraw[i]
            av.setBounds((mx - aw / 2f).toInt(), yy(1.98f).toInt(), (mx + aw / 2f).toInt(), (yy(1.98f) + aw * av.intrinsicHeight / av.intrinsicWidth.toFloat()).toInt())
            av.draw(canvas)

            // milestone on the track
            val mr = 6.94f * d
            if (reached) {
                msFill.color = 0xFFFFA42B.toInt(); msRing.color = 0xFFFFC24A.toInt()
            } else {
                msFill.color = 0xFF647BC2.toInt(); msRing.color = 0xFF778ED0.toInt()
            }
            canvas.drawCircle(mx, msY, mr, msFill)
            canvas.drawCircle(mx, msY, mr - 0.7f * d, msRing)
            if (reached) canvas.drawCircle(mx, msY, 2.97f * d, msDot)
        }
    }
}
