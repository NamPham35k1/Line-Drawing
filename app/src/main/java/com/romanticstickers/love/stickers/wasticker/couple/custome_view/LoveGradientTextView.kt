package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import com.romanticstickers.love.stickers.wasticker.couple.R

class LoveGradientTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    var gradientEnabled: Boolean = true
        set(value) {
            field = value
            applyGradient()
            invalidate()
        }

    private val startColor: Int = ContextCompat.getColor(context, R.color.love_pink_start)
    private val endColor: Int = ContextCompat.getColor(context, R.color.love_pink_end)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyGradient()
    }

    private fun applyGradient() {
        if (gradientEnabled && height > 0) {
            paint.shader = LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                intArrayOf(startColor, endColor),
                null,
                Shader.TileMode.CLAMP
            )
        } else {
            paint.shader = null
        }
    }
}
