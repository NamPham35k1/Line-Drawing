package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.romanticstickers.love.stickers.wasticker.couple.extention.logDebug
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.model.LanguageModel
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.model.LanguageSubModel
import com.romanticstickers.love.stickers.wasticker.couple.R

import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLanguageBinding

class LanguageAdapter(
    private val lists: List<LanguageModel>?,
    private val onClickSubLanguage: (LanguageSubModel) -> Unit,
    private val onClickDropDown: () -> Unit,
    private val onClickSingleLanguage : (LanguageModel) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return LanguageViewHolder(ItemLanguageBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    }
    var languageSubAdapter: LanguageSubAdapter? = null

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val data = lists!![position]
        if (holder is LanguageViewHolder) {
            holder.bind(data, position)
        }
    }

    override fun getItemCount(): Int {
        return lists?.size ?: 0
    }

    inner class LanguageViewHolder(private var binding: ItemLanguageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(data: LanguageModel, position: Int) {
            val hasSub = data.listLanguageSubModel.isNotEmpty()
            val selected = if (hasSub) data.isExpand else data.isCheck
            binding.rlLayoutParent.setBackgroundResource(
                if (selected) R.drawable.lg_bg_row_sel else R.drawable.lg_bg_row
            )
            binding.recyclerView.visibility = if (hasSub && data.isExpand) View.VISIBLE else View.GONE
            binding.imgState.setImageResource(
                when {
                    hasSub && data.isExpand -> R.drawable.lg_st_collapse
                    hasSub -> R.drawable.lg_st_expand
                    data.isCheck -> R.drawable.lg_st_selected
                    else -> R.drawable.lg_st_available
                }
            )
            data.image?.let { binding.imgAvatar.setImageResource(it) }
            binding.tvTitle.text = data.languageName
            if(data.listLanguageSubModel.isNotEmpty()){
                languageSubAdapter = LanguageSubAdapter(data.listLanguageSubModel,
                    onClickSubLanguage = {
                        notifyItemChanged(findSelectedLanguageIndex())
                        it.isCheck = true
                        notifyItemChanged(position)
                        onClickSubLanguage.invoke(it)
                    }
                )
                binding.recyclerView.adapter = languageSubAdapter
            }

            binding.root.tap {
                val isCurrentlyExpanded = data.isExpand
                if (data.listLanguageSubModel.isNotEmpty()) {
                    lists?.forEachIndexed { index, item ->
                        if (item.isExpand && index != position) {
                            item.isExpand = false
                            notifyItemChanged(index)
                        }
                    }
                    data.isExpand = !isCurrentlyExpanded
                    notifyItemChanged(position)
                    onClickDropDown.invoke()

                }else{
                    val prevIndex = findSelectedLanguageIndex()
                    logDebug(message = "prevIndex: $prevIndex")
                    if (prevIndex != -1) {
                        notifyItemChanged(prevIndex)
                    }
                    data.isCheck = !data.isCheck
                    notifyItemChanged(position)
                    onClickSingleLanguage(data)
                }
            }
        }

    }

    fun findSelectedLanguageIndex(): Int {
        lists?.forEachIndexed { index, languageModel ->
            languageModel.listLanguageSubModel.forEach {
                if (it.isCheck) {
                    it.isCheck = false
                    return index
                }
            }
            if (languageModel.isCheck) {
                languageModel.isCheck = false
                return index
            }
        }
        return -1
    }

    fun checkSelectLanguage(): Boolean {
        lists?.forEach {
            it.listLanguageSubModel.forEach {
                if (it.isCheck) {
                    return true
                }
            }
        }
        return false
    }
}
