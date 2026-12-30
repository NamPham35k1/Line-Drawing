package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import com.romanticstickers.love.stickers.wasticker.couple.R

/**
 * Title text like the Figma headings: vertical two-colour fill, a dark outline and a hard drop
 * shadow below it (a TextView alone can only do a flat colour).
 */
class GradientTextView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var top = 0xFFFFF3B4.toInt()
    private var bottom = 0xFFFFB82E.toInt()
    private var stroke = 0xFF3E0F75.toInt()
    private var strokeWidth = 0f
    private var shadowCol = 0xFF22074A.toInt()
    private var shadowDy = 0f

    init {
        val d = resources.displayMetrics.density
        strokeWidth = 3f * d
        shadowDy = 2f * d
        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.GradientTextView)
            top = a.getColor(R.styleable.GradientTextView_gtvTop, top)
            bottom = a.getColor(R.styleable.GradientTextView_gtvBottom, bottom)
            stroke = a.getColor(R.styleable.GradientTextView_gtvStroke, stroke)
            strokeWidth = a.getDimension(R.styleable.GradientTextView_gtvStrokeWidth, strokeWidth)
            shadowCol = a.getColor(R.styleable.GradientTextView_gtvShadowColor, shadowCol)
            shadowDy = a.getDimension(R.styleable.GradientTextView_gtvShadowDy, shadowDy)
            a.recycle()
        }
        // room for the outline and the shadow so nothing is clipped
        val pad = (strokeWidth + shadowDy).toInt()
        setPadding(paddingLeft + pad, paddingTop + pad, paddingRight + pad, paddingBottom + pad)
    }

    override fun onDraw(canvas: Canvas) {
        val lay = layout ?: return
        val p = lay.paint
        val left = compoundPaddingLeft.toFloat()
        val boxH = height - extendedPaddingTop - extendedPaddingBottom
        val dy = extendedPaddingTop + when (gravity and android.view.Gravity.VERTICAL_GRAVITY_MASK) {
            android.view.Gravity.CENTER_VERTICAL -> (boxH - lay.height) / 2f
            android.view.Gravity.BOTTOM -> (boxH - lay.height).toFloat()
            else -> 0f
        }
        val oldColor = p.color
        val oldStyle = p.style
        val oldW = p.strokeWidth
        val oldJoin = p.strokeJoin
        p.shader = null
        p.strokeJoin = Paint.Join.ROUND
        // 1. shadow: outline colour shifted down
        p.style = Paint.Style.FILL_AND_STROKE
        p.strokeWidth = strokeWidth
        p.color = shadowCol
        canvas.save(); canvas.translate(left, dy + shadowDy); lay.draw(canvas); canvas.restore()
        // 2. outline
        p.color = stroke
        canvas.save(); canvas.translate(left, dy); lay.draw(canvas); canvas.restore()
        // 3. gradient fill
        p.style = Paint.Style.FILL
        p.strokeWidth = 0f
        p.color = 0xFFFFFFFF.toInt()
        p.shader = LinearGradient(0f, 0f, 0f, lay.height.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        canvas.save(); canvas.translate(left, dy); lay.draw(canvas); canvas.restore()
        p.shader = null
        p.color = oldColor
        p.style = oldStyle
        p.strokeWidth = oldW
        p.strokeJoin = oldJoin
    }
}
