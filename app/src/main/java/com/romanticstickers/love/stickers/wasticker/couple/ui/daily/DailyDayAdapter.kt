package com.romanticstickers.love.stickers.wasticker.couple.ui.daily

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemDailyDayBinding
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineLevelFactory

enum class DayState { DONE, TODAY, FUTURE, MISSED }

class DailyDayAdapter(
    private val stateOf: (Int) -> DayState,
    private val onClick: (day: Int, state: DayState) -> Unit
) : RecyclerView.Adapter<DailyDayAdapter.VH>() {

    class VH(val b: ItemDailyDayBinding) : RecyclerView.ViewHolder(b.root)

    override fun getItemCount() = DailyChallenge.DAYS

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemDailyDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val b = holder.b
        val day = position + 1
        val state = stateOf(day)
        val ctx = b.root.context
        b.tvDay.text = ctx.getString(R.string.dc_day_fmt, day)
        b.thumb.bind(
            LineLevelFactory.create(DailyChallenge.levelFor(day)),
            when (state) {
                DayState.DONE -> 0xFFFF8A3D.toInt()
                DayState.TODAY -> 0xFFFFE9B0.toInt()
                else -> 0x99B8C8F0.toInt()
            }
        )
        b.ivPlay.visibility = if (state == DayState.TODAY) View.VISIBLE else View.GONE
        b.tvStatus.visibility = if (state == DayState.TODAY) View.GONE else View.VISIBLE
        b.ivCheck.visibility = if (state == DayState.DONE) View.VISIBLE else View.GONE
        when (state) {
            DayState.DONE -> {
                b.bg.setBackgroundResource(R.drawable.dc3_card_dn)
                b.tvDay.setTextColor(0xFFFFFFFF.toInt())
                b.tvDay.setVerticalGradient(27f, DailyGradients.DONE, DailyGradients.POS)
                b.ivState.setImageResource(R.drawable.dc3_ic_badge)
                place(b.ivState, 112f, 7f)
                b.tvStatus.setText(R.string.dc_completed)
                b.tvStatus.setTextColor(0xFFB2FF92.toInt())
            }
            DayState.TODAY -> {
                b.bg.setBackgroundResource(R.drawable.dc3_card_td)
                b.tvDay.setTextColor(0xFFFFDF4D.toInt())
                b.tvDay.setVerticalGradient(27f, DailyGradients.GOLD, DailyGradients.POS)
                b.ivState.setImageResource(R.drawable.dc3_ic_cup)
                place(b.ivState, 114f, 6f)
            }
            else -> {
                b.bg.setBackgroundResource(R.drawable.dc3_card_lk)
                b.tvDay.setTextColor(0xFFDCE9FF.toInt())
                b.tvDay.paint.shader = null
                b.ivState.setImageResource(R.drawable.dc3_ic_lock)
                place(b.ivState, 115.3f, 7.5f)
                b.tvStatus.setText(if (state == DayState.MISSED) R.string.dc_missed else R.string.dc_locked)
                b.tvStatus.setTextColor(0xFFC9DAFA.toInt())
            }
        }
        b.root.setOnClickListener { onClick(day, state) }
    }

    private fun place(v: View, startDp: Float, topDp: Float) {
        val d = v.resources.displayMetrics.density
        (v.layoutParams as android.view.ViewGroup.MarginLayoutParams).let {
            it.marginStart = (startDp * d).toInt()
            it.topMargin = (topDp * d).toInt()
        }
        v.requestLayout()
    }
}
