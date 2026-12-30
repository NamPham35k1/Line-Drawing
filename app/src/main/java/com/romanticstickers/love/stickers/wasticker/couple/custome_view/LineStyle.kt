package com.romanticstickers.love.stickers.wasticker.couple.custome_view

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Look of the glowing line. Each colour pair is mixed along the line: [body] is the wide outer layer,
 * [mid] the bright middle, [core] the hot centre.
 * @param width  thickness multiplier
 * @param jitter sideways wobble of the line in dp (0 = perfectly straight)
 */
class LineStyle(
    val id: Int,
    val name: String,
    val bodyA: Int, val bodyB: Int,
    val midA: Int, val midB: Int,
    val coreA: Int, val coreB: Int,
    val glow: Int,
    val width: Float = 1f,
    val jitter: Float = 0f,
    val glowStrength: Float = 1f
)

object LineStyles {
    private fun c(v: Long) = v.toInt() or 0xFF000000.toInt()

    val ALL: List<LineStyle> = listOf(
        LineStyle(0, "Classic Fire", c(0xFF3D0E), c(0xFF7A1C), c(0xFF9422), c(0xFFC93A), c(0xFFE7A0), c(0xFFFAE0), c(0xFF5A00)),
        LineStyle(1, "Green Energy", c(0x3A8A00), c(0x6FD100), c(0x9BF000), c(0xC8FF30), c(0xE8FF9A), c(0xF8FFD8), c(0x6BFF00), 0.9f, 6f),
        LineStyle(2, "Hard Core", c(0x0B5BFF), c(0x1E90FF), c(0x4DB8FF), c(0x8AD8FF), c(0xFFFFFF), c(0xFFFFFF), c(0x1E8CFF), 1.25f, 0f, 1.3f),
        LineStyle(3, "Haze", c(0x0A7C99), c(0x13A8C9), c(0x28D1E8), c(0x6EEBFF), c(0xBFF8FF), c(0xE8FDFF), c(0x00B7D9), 0.5f, 0f, 0.7f),
        LineStyle(4, "Heat", c(0xFF6A00), c(0xFF9A1F), c(0xFFB347), c(0xFFD27A), c(0xFFEBC2), c(0xFFFAF0), c(0xFF7A00), 0.9f, 1.5f),
        LineStyle(5, "Hot", c(0xFF4E00), c(0xFF8A1C), c(0xFFA83A), c(0xFFD060), c(0xFFF0B8), c(0xFFFFF0), c(0xFF6A00), 0.85f, 3.5f),
        LineStyle(6, "Inferno", c(0xFF3300), c(0xFF7A1C), c(0xFF9A2A), c(0xFFC94A), c(0xFFE8A8), c(0xFFFFEA), c(0xFF5A00), 1.35f, 7f, 1.4f),
        LineStyle(7, "Kryptonite", c(0x4C9A00), c(0x86E600), c(0xA6FF1A), c(0xD2FF66), c(0xEFFFB0), c(0xFAFFE0), c(0x7CFF00), 0.8f, 3f),
        LineStyle(8, "Meteor", c(0xFF4A00), c(0xFF8A2A), c(0xFFA64A), c(0xFFD080), c(0xFFF0C8), c(0xFFFFF4), c(0xFF6A00), 0.7f, 9f, 0.8f),
        LineStyle(9, "Myst", c(0x0A93B0), c(0x19C6E0), c(0x3FE0F2), c(0x8AF3FF), c(0xCFFBFF), c(0xF0FEFF), c(0x00C8E8), 0.8f, 1f),
        LineStyle(10, "Narrow", c(0x2020A0), c(0x3C3CD8), c(0x5A5AF0), c(0x8A8AFF), c(0xB8B8FF), c(0xE0E0FF), c(0x3030FF), 0.4f, 0f, 0.6f),
        LineStyle(11, "Narrow Bright", c(0x2A5FB5), c(0x4A86E0), c(0x6AA4F5), c(0x9AC4FF), c(0xD0E4FF), c(0xFFFFFF), c(0x4A8CFF), 0.4f, 0f, 0.6f),
        LineStyle(12, "Nebula", c(0x6A1FC4), c(0x9A48F0), c(0xB070FF), c(0xD2A0FF), c(0xEAD0FF), c(0xFAF0FF), c(0x9A3CFF), 1.15f, 4.5f, 1.2f),
        LineStyle(13, "Neon", c(0xD6126E), c(0xFF2B8F), c(0xFF5CA9), c(0xFF8EC4), c(0xFFD0E6), c(0xFFFFFF), c(0xFF2B8F), 0.8f, 0f, 1.2f),
        LineStyle(14, "Patronus", c(0x5AA8B0), c(0x9ADCE0), c(0xC4F0F2), c(0xE6FBFC), c(0xFFFFFF), c(0xFFFFFF), c(0x8ADDE8), 0.8f, 2.5f),
        LineStyle(15, "Portal", c(0x0B5BFF), c(0x1E90FF), c(0x34A8FF), c(0x7AD0FF), c(0xC8EEFF), c(0xFFFFFF), c(0x1E8CFF), 1f, 3.5f, 1.2f),
        LineStyle(16, "Protocol", c(0x087F96), c(0x10A6BF), c(0x20C4D8), c(0x5ADCEC), c(0xA8F0F8), c(0xE0FCFF), c(0x00B0C8), 0.4f, 0f, 0.5f),
        LineStyle(17, "Proton", c(0x0E3FC8), c(0x2468F0), c(0x3C86FF), c(0x70AAFF), c(0xB0D0FF), c(0xE8F2FF), c(0x2060FF), 0.55f, 1.5f),
        LineStyle(18, "Pulse", c(0x5FB8C8), c(0xA0E4EE), c(0xD0F6FA), c(0xF0FDFE), c(0xFFFFFF), c(0xFFFFFF), c(0x9AE8F4), 1.3f, 3f, 1.3f),
        LineStyle(19, "Radiant", c(0xB012B8), c(0xE030E8), c(0xF058F4), c(0xF890FA), c(0xFCC8FD), c(0xFFF0FF), c(0xE030E8), 0.6f, 1.5f),
        LineStyle(20, "Simple Orange", c(0xE85A00), c(0xFF7A10), c(0xFF9A30), c(0xFFB860), c(0xFFD9A0), c(0xFFF0D8), c(0xFF7000), 0.7f, 0f, 0.9f)
    )

    /** The order of the Figma "Line Style" grid (01..18), then the styles only this app has. */
    val DISPLAY_ORDER: List<LineStyle> by lazy {
        val figma = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 17, 18)
        figma.map { byId(it) } + ALL.filter { it.id !in figma }
    }

    val DEFAULT: LineStyle get() = ALL[0]

    fun byId(id: Int): LineStyle = ALL.firstOrNull { it.id == id } ?: DEFAULT
}

/** Draws a [LineStyle]; used by the game board and by the previews in the style picker. */
class LineBrush(private val d: Float) {
    companion object {
        /** shadow, rim, body, middle, core, highlight */
        const val LAYERS = 6
    }

    var style: LineStyle = LineStyles.DEFAULT
    val lineWidth = 11f * d

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }

    fun mix(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        val r = ((a shr 16 and 255) + ((b shr 16 and 255) - (a shr 16 and 255)) * k).toInt()
        val g = ((a shr 8 and 255) + ((b shr 8 and 255) - (a shr 8 and 255)) * k).toInt()
        val bl = ((a and 255) + ((b and 255) - (a and 255)) * k).toInt()
        return Color.rgb(r, g, bl)
    }

    /** Soft outer glow around [path]. */
    fun drawGlow(canvas: Canvas, path: Path, pulse: Float, boost: Float, red: Boolean) {
        val s = style
        val rgb = if (red) 0xFF2814 else (s.glow and 0xFFFFFF)
        val w = lineWidth * s.width.coerceAtLeast(0.55f)
        glowPaint.strokeWidth = w * 2.6f
        glowPaint.color = withAlpha(rgb, (30 * pulse * boost * s.glowStrength).toInt())
        canvas.drawPath(path, glowPaint)
        glowPaint.strokeWidth = w * 1.75f
        glowPaint.color = withAlpha(rgb, (64 * pulse * boost * s.glowStrength).toInt())
        canvas.drawPath(path, glowPaint)
    }

    private fun withAlpha(rgb: Int, a: Int) = (a.coerceIn(0, 255) shl 24) or (rgb and 0xFFFFFF)

    private fun wave(dist: Float, off: Float, time: Float, fast: Boolean): Float =
        (sin(dist / d * 0.055f + off - time * (if (fast) 7f else 4.5f)) * 0.5f + 0.5f)

    private fun wobble(dist: Float, off: Float, time: Float): Float {
        val j = style.jitter * d
        if (j == 0f) return 0f
        val x = dist / d
        return j * (sin(x * 0.21f + off + time * 13f) + 0.6f * sin(x * 0.47f - time * 17f + off * 2f) +
            0.35f * cos(x * 0.91f + time * 23f)) / 1.95f
    }

    /**
     * One piece of the line. [layer] 0 = wide body, 1 = bright middle, 2 = hot core.
     * [dd] is the distance along the line at (x0, y0).
     */
    fun piece(
        canvas: Canvas, layer: Int, x0: Float, y0: Float, x1: Float, y1: Float,
        dd: Float, off: Float, time: Float, fast: Boolean, red: Boolean
    ) {
        val s = style
        val len = hypot(x1 - x0, y1 - y0)
        var ax = x0; var ay = y0; var bx = x1; var by = y1
        if (s.jitter != 0f && len > 0.01f) {
            val nx = -(y1 - y0) / len
            val ny = (x1 - x0) / len
            val j0 = wobble(dd, off, time)
            val j1 = wobble(dd + len, off, time)
            ax += nx * j0; ay += ny * j0; bx += nx * j1; by += ny * j1
        }
        val w = s.width
        val lw = lineWidth * w
        when (layer) {
            0 -> { // soft drop shadow under the tube, light comes from the top left
                flowPaint.strokeWidth = lw * 1.25f
                flowPaint.color = 0x55000000
                ax += lw * 0.10f; bx += lw * 0.10f; ay += lw * 0.26f; by += lw * 0.26f
            }
            1 -> { // dark rim: gives the tube its edge
                flowPaint.strokeWidth = lw * 1.2f
                flowPaint.color = mix(Color.BLACK, if (red) 0xFFD50F1F.toInt() else s.bodyA, 0.5f + 0.15f * wave(dd, off, time, fast))
            }
            2 -> {
                flowPaint.strokeWidth = lw * 0.98f
                flowPaint.color = if (red) mix(0xFFD50F1F.toInt(), 0xFFFF2B2B.toInt(), wave(dd, off, time, fast))
                else mix(s.bodyA, s.bodyB, wave(dd, off, time, fast))
            }
            3 -> {
                flowPaint.strokeWidth = lineWidth * 0.68f * w
                flowPaint.color = if (red) mix(0xFFFF3B3B.toInt(), 0xFFFF6A5A.toInt(), wave(dd + 11f * d, off, time, fast))
                else mix(s.midA, s.midB, wave(dd + 11f * d, off, time, fast))
            }
            4 -> {
                flowPaint.strokeWidth = lineWidth * 0.26f * w.coerceAtLeast(0.6f)
                flowPaint.color = if (red) mix(0xFFFFB0A8.toInt(), 0xFFFFD6D0.toInt(), wave(dd + 23f * d, off, time, fast))
                else mix(s.coreA, s.coreB, wave(dd + 23f * d, off, time, fast))
            }
            else -> { // glossy specular streak on the lit side of the tube
                flowPaint.strokeWidth = (lw * 0.16f).coerceAtLeast(1.2f * d)
                val a = (150 + 70 * wave(dd, off * 2f, time, fast)).toInt()
                flowPaint.color = (a shl 24) or 0xFFFFFF
                ax -= lw * 0.14f; bx -= lw * 0.14f; ay -= lw * 0.22f; by -= lw * 0.22f
            }
        }
        // translucent layers must not overlap at the joints, or they show up as dots
        flowPaint.strokeCap = if (layer == 0 || layer == 5) Paint.Cap.BUTT else Paint.Cap.ROUND
        canvas.drawLine(ax, ay, bx, by, flowPaint)
    }
}
