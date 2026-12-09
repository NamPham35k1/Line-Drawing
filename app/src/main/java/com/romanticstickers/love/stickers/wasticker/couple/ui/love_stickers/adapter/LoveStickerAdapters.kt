package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.romanticstickers.love.stickers.wasticker.couple.extention.loadStickerImage
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerCategorySection
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerItem
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerPack
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLoveCategorySectionBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLoveForYouStickerBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLovePackCompactBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLovePackGridBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ItemLoveStickerTileWhiteBinding

class ForYouStickerAdapter(
    private val onStickerClick: (StickerItem) -> Unit
) : ListAdapter<StickerItem, ForYouStickerAdapter.VH>(StickerDiff) {

    inner class VH(val binding: ItemLoveForYouStickerBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLoveForYouStickerBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        holder.binding.ivSticker.loadStickerImage(item.imageUrl, holder.binding.lottieLoading)
        holder.binding.root.setOnClickListener { onStickerClick(item) }
    }
}

class CompactPackAdapter(
    private val onPackClick: (StickerPack) -> Unit,
    private val onFavoriteClick: (StickerPack) -> Unit
) : ListAdapter<StickerPack, CompactPackAdapter.VH>(PackDiff) {

    inner class VH(val binding: ItemLovePackCompactBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLovePackCompactBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        if (item.tabType == StickerTabType.PICTURE) {
            holder.binding.ivThumbnail.scaleType = ImageView.ScaleType.CENTER_CROP
            holder.binding.ivThumbnail.setPadding(0, 0, 0, 0)
        } else {
            holder.binding.ivThumbnail.scaleType = ImageView.ScaleType.FIT_CENTER
            val p = (12 * ctx.resources.displayMetrics.density).toInt()
            holder.binding.ivThumbnail.setPadding(p, p, p, p)
        }
        holder.binding.ivThumbnail.loadStickerImage(item.thumbnailUrl, holder.binding.lottieLoading)
        holder.binding.tvTitle.text = item.title
        holder.binding.tvCount.text = ctx.getString(R.string.items_count, item.itemCount)
        holder.binding.ivFavorite.setImageResource(
            if (item.isFavorite) R.drawable.ic_love_heart_bold else R.drawable.ic_love_heart_linear
        )
        holder.binding.root.setOnClickListener { onPackClick(item) }
        holder.binding.ivFavorite.setOnClickListener { onFavoriteClick(item) }
    }
}

class GridPackAdapter(
    private val onPackClick: (StickerPack) -> Unit,
    private val onFavoriteClick: (StickerPack) -> Unit
) : ListAdapter<StickerPack, GridPackAdapter.VH>(PackDiff) {

    inner class VH(val binding: ItemLovePackGridBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLovePackGridBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        if (item.tabType == StickerTabType.PICTURE) {
            holder.binding.ivThumbnail.scaleType = ImageView.ScaleType.CENTER_CROP
            holder.binding.ivThumbnail.setPadding(0, 0, 0, 0)
        } else {
            holder.binding.ivThumbnail.scaleType = ImageView.ScaleType.FIT_CENTER
            val p = (18 * ctx.resources.displayMetrics.density).toInt()
            holder.binding.ivThumbnail.setPadding(p, p, p, p)
        }
        holder.binding.ivThumbnail.loadStickerImage(item.thumbnailUrl, holder.binding.lottieLoading)
        holder.binding.tvTitle.text = item.title
        holder.binding.tvCount.text = ctx.getString(R.string.items_count, item.itemCount)
        holder.binding.ivFavorite.setImageResource(
            if (item.isFavorite) R.drawable.ic_love_heart_bold else R.drawable.ic_love_heart_linear
        )
        holder.binding.root.setOnClickListener { onPackClick(item) }
        holder.binding.ivFavorite.setOnClickListener { onFavoriteClick(item) }
    }
}

class CategorySectionAdapter(
    private val onSeeMoreClick: (StickerCategorySection) -> Unit,
    private val onPackClick: (StickerPack) -> Unit,
    private val onFavoriteClick: (StickerPack) -> Unit
) : ListAdapter<StickerCategorySection, CategorySectionAdapter.VH>(SectionDiff) {

    private val sharedPool = RecyclerView.RecycledViewPool()

    inner class VH(val binding: ItemLoveCategorySectionBinding) : RecyclerView.ViewHolder(binding.root) {
        val packAdapter = CompactPackAdapter(onPackClick, onFavoriteClick)

        init {
            binding.rvPacks.apply {
                layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
                adapter = packAdapter
                setRecycledViewPool(sharedPool)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLoveCategorySectionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val section = getItem(position)
        holder.binding.tvCategoryTitle.text = section.title
        holder.binding.tvSeeMore.setOnClickListener { onSeeMoreClick(section) }
        holder.packAdapter.submitList(section.packs)
    }
}

class WhiteTileStickerAdapter(
    private val isPictureMode: Boolean = false,
    private val onStickerClick: (StickerItem) -> Unit
) : ListAdapter<StickerItem, WhiteTileStickerAdapter.VH>(StickerDiff) {

    inner class VH(val binding: ItemLoveStickerTileWhiteBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemLoveStickerTileWhiteBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val ctx = holder.binding.root.context
        val isPhoto = isPictureMode || !item.imageUrl.isNullOrEmpty() || item.packId.contains("pic", ignoreCase = true) || item.packId.contains("api", ignoreCase = true)
        if (isPhoto) {
            holder.binding.ivSticker.scaleType = ImageView.ScaleType.CENTER_CROP
            holder.binding.ivSticker.setPadding(0, 0, 0, 0)
        } else {
            holder.binding.ivSticker.scaleType = ImageView.ScaleType.FIT_CENTER
            val p = (8 * ctx.resources.displayMetrics.density).toInt()
            holder.binding.ivSticker.setPadding(p, p, p, p)
        }
        holder.binding.ivSticker.loadStickerImage(item.imageUrl, holder.binding.lottieLoading)
        holder.binding.cardSticker.setOnClickListener { onStickerClick(item) }
    }
}

private object StickerDiff : DiffUtil.ItemCallback<StickerItem>() {
    override fun areItemsTheSame(oldItem: StickerItem, newItem: StickerItem) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: StickerItem, newItem: StickerItem) = oldItem == newItem
}

private object PackDiff : DiffUtil.ItemCallback<StickerPack>() {
    override fun areItemsTheSame(oldItem: StickerPack, newItem: StickerPack) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: StickerPack, newItem: StickerPack) = oldItem == newItem
}

private object SectionDiff : DiffUtil.ItemCallback<StickerCategorySection>() {
    override fun areItemsTheSame(oldItem: StickerCategorySection, newItem: StickerCategorySection) =
        oldItem.id == newItem.id

    override fun areContentsTheSame(oldItem: StickerCategorySection, newItem: StickerCategorySection) =
        oldItem == newItem
}
