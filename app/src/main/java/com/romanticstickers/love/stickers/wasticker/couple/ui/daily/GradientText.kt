package com.romanticstickers.love.stickers.wasticker.couple.ui.daily

import android.graphics.LinearGradient
import android.graphics.Shader
import android.widget.TextView

/** Vertical gradient fill for a TextView's glyphs (Figma "gradient text"); [heightDp] is the line box the gradient spans. */
fun TextView.setVerticalGradient(heightDp: Float, colors: IntArray, positions: FloatArray? = null) {
    val h = heightDp * resources.displayMetrics.density
    paint.shader = LinearGradient(0f, 0f, 0f, h, colors, positions, Shader.TileMode.CLAMP)
    invalidate()
}

object DailyGradients {
    /** Day number on a finished card: white to ice blue. */
    val DONE = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFB8EDFF.toInt())
    /** Today's card and the ribbon titles: cream to gold to orange. */
    val GOLD = intArrayOf(0xFFFFFCC4.toInt(), 0xFFFFDF4D.toInt(), 0xFFFF9F19.toInt())
    val POS = floatArrayOf(0f, 0.5f, 1f)
}
