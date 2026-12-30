package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.View
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLineLevelBinding

/**
 * One page of the level list, drawn like the Levels frame of the design: a tile with the number
 * and three stars. Played = blue, current = orange with a play badge and glow, locked = muted
 * with a padlock.
 * @param unlocked highest level the player may open (levels above it are locked)
 * @param current  level the player is on right now
 * @param starsOf  stars (0-3) earned on a level
 */
class LevelAdapter(
    private val unlocked: Int,
    private val current: Int,
    private val starsOf: (Int) -> Int,
    private val onPick: (Int) -> Unit
) : RecyclerView.Adapter<LevelAdapter.VH>() {

    class VH(val b: ItemLineLevelBinding) : RecyclerView.ViewHolder(b.root)

    private var first = 1
    private var size = 0

    fun showPage(firstLevel: Int, count: Int) {
        first = firstLevel
        size = count
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemLineLevelBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = size

    private fun dp(v: View, x: Float) = x * v.resources.displayMetrics.density

    override fun onBindViewHolder(holder: VH, position: Int) {
        val level = first + position
        val b = holder.b
        val locked = level > unlocked
        val isCurrent = level == current && !locked
        val earned = if (locked) 0 else starsOf(level).coerceIn(0, 3)

        // tile art
        b.ivGlow.visibility = if (isCurrent) View.VISIBLE else View.GONE
        b.ivTile.setImageResource(
            when {
                locked -> R.drawable.lv_tile_locked
                isCurrent -> R.drawable.lv_tile_current
                else -> R.drawable.lv_tile_played
            }
        )
        (b.ivTile.layoutParams as ViewGroup.MarginLayoutParams).topMargin =
            if (isCurrent) -dp(b.root, 4f).toInt() else 0

        // number
        b.tvNumber.text = level.toString()
        val lp = b.tvNumber.layoutParams as ViewGroup.MarginLayoutParams
        if (locked) {
            lp.height = dp(b.root, 34f).toInt()
            lp.topMargin = dp(b.root, 10f).toInt()
            b.tvNumber.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 27f)
            b.tvNumber.setTextColor(0xFFD4E0FF.toInt())
            b.tvNumber.setShadowLayer(1f, 0f, 3f, 0xFF122452.toInt())
        } else {
            lp.height = dp(b.root, 58f).toInt()
            lp.topMargin = dp(b.root, 15f).toInt()
            b.tvNumber.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 46f)
            b.tvNumber.setTextColor(0xFFFFFFFF.toInt())
            b.tvNumber.setShadowLayer(1f, 0f, 3f, if (isCurrent) 0xFF8E2807.toInt() else 0xFF0B2058.toInt())
        }
        b.tvNumber.layoutParams = lp

        // stars: gold for the ones earned, dark for the rest (orange tile has its own dark art)
        val gold = intArrayOf(R.drawable.lv_star_gold_l, R.drawable.lv_star_gold_c, R.drawable.lv_star_gold_r)
        val dark = if (isCurrent) {
            intArrayOf(R.drawable.lv_star_darko_l, R.drawable.lv_star_darko_c, R.drawable.lv_star_darko_r)
        } else {
            intArrayOf(R.drawable.lv_star_dark_l, R.drawable.lv_star_dark_c, R.drawable.lv_star_dark_r)
        }
        val views = arrayOf<ImageView>(b.star1, b.star2, b.star3)
        for (i in 0 until 3) views[i].setImageResource(if (i < earned) gold[i] else dark[i])
        (b.starRow.layoutParams as ViewGroup.MarginLayoutParams).apply {
            marginStart = dp(b.root, if (isCurrent) 12.3f else 11f).toInt()
        }
        b.starRow.requestLayout()

        b.card.contentDescription = b.root.context.getString(R.string.line_level_fmt, level)
        b.root.setOnClickListener { if (!locked) onPick(level) }
    }
}
