package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model

import androidx.annotation.DrawableRes
import com.google.gson.annotations.SerializedName
import com.romanticstickers.love.stickers.wasticker.couple.R

enum class StickerTabType {
    ILLUSTRATION,
    PICTURE
}

data class StickerLove(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("section_name")
    val sectionName: String? = null,

    @SerializedName("category")
    val category: String? = null,

    @SerializedName("image")
    val image: String? = null,

    @SerializedName("type_tab")
    val typeTab: String? = null
)

data class StickerItem(
    val id: String,
    val packId: String,
    val imageUrl: String? = null,
    @DrawableRes val imageRes: Int = R.drawable.img_sticker_sample
)

data class StickerPack(
    val id: String,
    val title: String,
    val categoryName: String,
    val tabType: StickerTabType,
    val thumbnailUrl: String? = null,
    @DrawableRes val thumbnailRes: Int = R.drawable.img_sticker_sample,
    val stickers: List<StickerItem>,
    val isFavorite: Boolean = false
) {
    val itemCount: Int get() = stickers.size
}

data class StickerCategorySection(
    val id: String,
    val title: String,
    val tabType: StickerTabType,
    val packs: List<StickerPack>
)
