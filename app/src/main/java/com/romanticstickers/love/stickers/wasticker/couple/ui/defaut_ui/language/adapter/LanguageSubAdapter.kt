package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.model.LanguageSubModel
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLanguageSubBinding


class LanguageSubAdapter(
    private val lists: List<LanguageSubModel>,
    private val onClickSubLanguage: (LanguageSubModel) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return LanguageViewHolder(
            ItemLanguageSubBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val data = lists[position]
        if (holder is LanguageViewHolder) {
            holder.bind(data, position)
        }
    }

    override fun getItemCount(): Int {
        return lists.size
    }

    inner class LanguageViewHolder(private val binding: ItemLanguageSubBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(data: LanguageSubModel, position: Int) {
            binding.ivFlag.setImageResource(data.flag)
            binding.tvLanguage.text = data.languageName
            binding.root.setOnClickListener {
                onClickSubLanguage.invoke(data)
                notifyItemChanged(position)
            }
            binding.rowSub.setBackgroundResource(if (data.isCheck) R.drawable.lg_bg_region_sel else 0)
            binding.tvLanguage.setTextColor(if (data.isCheck) 0xFFFFF3B4.toInt() else 0xFFF3F7FF.toInt())
            binding.imgState.setImageResource(
                if (data.isCheck) R.drawable.lg_st_selected else R.drawable.lg_st_available
            )
        }
    }

    fun setSelectLanguage(languageName: String) {
        lists.forEach {
            it.isCheck = it.languageName == languageName
        }
        notifyDataSetChanged()
    }

    fun checkSelectLanguage(): Boolean {
        lists.forEach {
            if (it.isCheck) {
                return true
            }
        }
        return false
    }
}
