package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyle
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyles
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityLineStyleBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLineStyleBinding
import dagger.hilt.android.AndroidEntryPoint

/** Pick how the glowing line looks: two columns of animated previews. */
@AndroidEntryPoint
class LineStyleActivity : BaseActivity<LineStyleVM, ActivityLineStyleBinding>() {

    override fun createViewModel(): Class<LineStyleVM> = LineStyleVM::class.java
    override fun getViewDataBinding(): ActivityLineStyleBinding =
        ActivityLineStyleBinding.inflate(layoutInflater)

    override fun initView() {
        binding.icBack.setOnClickListener { finish() }
        binding.rvStyles.layoutManager = GridLayoutManager(this, 2)
        binding.rvStyles.adapter = StyleAdapter(LineStyles.DISPLAY_ORDER, sharePrefApp.lineStyle) { style ->
            sharePrefApp.lineStyle = style.id
        }
    }

    override fun bindViewModel() {}

    private class StyleAdapter(
        private val items: List<LineStyle>,
        private var selected: Int,
        private val onPick: (LineStyle) -> Unit
    ) : RecyclerView.Adapter<StyleAdapter.VH>() {

        class VH(val b: ItemLineStyleBinding) : RecyclerView.ViewHolder(b.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            VH(ItemLineStyleBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun getItemCount() = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            val b = holder.b
            b.preview.bind(s)
            b.tvNum.text = "%02d".format(position + 1)
            b.tvName.text = s.name
            val on = s.id == selected
            b.imgCheck.visibility = if (on) View.VISIBLE else View.GONE
            b.card.isSelected = on
            b.root.setOnClickListener {
                val old = items.indexOfFirst { it.id == selected }
                selected = s.id
                onPick(s)
                if (old >= 0) notifyItemChanged(old)
                notifyItemChanged(position)
            }
        }
    }
}
