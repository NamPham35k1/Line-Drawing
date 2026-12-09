package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data

import com.romanticstickers.love.stickers.wasticker.couple.retrofit.RetrofitClient
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerCategorySection
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerItem
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerLove
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerPack
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object LoveStickerRepository {

    private val _packs = MutableStateFlow<List<StickerPack>>(emptyList())
    val packs: StateFlow<List<StickerPack>> = _packs.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var isApiDataLoaded = false

    init {
        loadStickersFromApi()
    }

    fun loadStickersFromApi() {
        _isLoading.value = true
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val apiStickers = RetrofitClient.getAllLoveStickers()
                if (apiStickers.isNotEmpty()) {
                    val packsFromApi = parseStickerLovesToPacks(apiStickers)
                    if (packsFromApi.isNotEmpty()) {
                        isApiDataLoaded = true
                        _packs.value = packsFromApi
                    }
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun parseStickerLovesToPacks(items: List<StickerLove>): List<StickerPack> {
        val result = mutableListOf<StickerPack>()

        val groupedByTabSectionCategory = items.groupBy { item ->
            val typeTab = item.typeTab.orEmpty().trim().ifEmpty { "ILLUSTRATION" }
            val section = item.sectionName.orEmpty().trim().ifEmpty { "Romance" }
            val category = item.category.orEmpty().trim().ifEmpty { "Love Stickers" }
            Triple(typeTab, section, category)
        }

        groupedByTabSectionCategory.entries.forEachIndexed { packIdx, (key, listInCat) ->
            val (typeTabStr, sectionName, catTitle) = key
            val firstItem = listInCat.firstOrNull()

            val tabType = if (typeTabStr.equals("PICTURE", ignoreCase = true)) {
                StickerTabType.PICTURE
            } else {
                StickerTabType.ILLUSTRATION
            }

            val packId = "api_pack_${packIdx + 1}"
            val stickers = listInCat.mapIndexed { stkIdx, stk ->
                StickerItem(
                    id = stk.id?.toString() ?: "${packId}_stk_${stkIdx + 1}",
                    packId = packId,
                    imageUrl = stk.image
                )
            }

            result.add(
                StickerPack(
                    id = packId,
                    title = catTitle,
                    categoryName = sectionName,
                    tabType = tabType,
                    thumbnailUrl = firstItem?.image,
                    stickers = stickers,
                    isFavorite = packIdx < 2
                )
            )
        }
        return result
    }

    val forYouStickers: List<StickerItem>
        get() = _packs.value.flatMap { it.stickers }.take(10)

    fun getSectionsForTab(tabType: StickerTabType, allPacks: List<StickerPack> = _packs.value): List<StickerCategorySection> {
        val packsForTab = allPacks.filter { it.tabType == tabType }
        val grouped = packsForTab.groupBy { it.categoryName }
        return grouped.entries.mapIndexed { idx, (categoryName, packList) ->
            StickerCategorySection(
                id = "${tabType.name}_$idx",
                title = categoryName,
                tabType = tabType,
                packs = packList
            )
        }
    }

    fun getPacksByCategory(categoryName: String, tabType: StickerTabType? = null): List<StickerPack> {
        val current = _packs.value
        if (categoryName.equals("For you", ignoreCase = true)) {
            return if (tabType != null) current.filter { it.tabType == tabType } else current
        }
        return current.filter { pack ->
            pack.categoryName.equals(categoryName, ignoreCase = true) &&
                (tabType == null || pack.tabType == tabType)
        }
    }

    fun getFavoritePacks(allPacks: List<StickerPack> = _packs.value): List<StickerPack> {
        return allPacks.filter { it.isFavorite }
    }

    fun getPackById(packId: String): StickerPack? {
        return _packs.value.firstOrNull { it.id == packId }
    }

    fun toggleFavorite(packId: String) {
        _packs.update { list ->
            list.map { pack ->
                if (pack.id == packId) pack.copy(isFavorite = !pack.isFavorite) else pack
            }
        }
    }

    private fun createStickers(packId: String, count: Int = 15): List<StickerItem> {
        return (1..count).map { idx ->
            StickerItem(
                id = "${packId}_sticker_$idx",
                packId = packId,
                imageRes = R.drawable.img_sticker_sample
            )
        }
    }

    private fun createInitialPacks(): List<StickerPack> {
        val result = mutableListOf<StickerPack>()

        val illustrationCategories = listOf(
            "Romance" to listOf("Sweet Love", "Cute Duck", "Love Notes", "Heart Hugs"),
            "Cute Couples" to listOf("Cuddle Time", "Date Night", "Sweet Kiss", "Forever Us"),
            "Daily Love" to listOf("Good Morning", "Miss You", "Thank You", "Good Night")
        )

        illustrationCategories.forEachIndexed { catIdx, (catName, titles) ->
            titles.forEachIndexed { packIdx, title ->
                val id = "illus_${catIdx}_${packIdx + 1}"
                result.add(
                    StickerPack(
                        id = id,
                        title = title,
                        categoryName = catName,
                        tabType = StickerTabType.ILLUSTRATION,
                        thumbnailRes = R.drawable.img_sticker_sample,
                        stickers = createStickers(id, 15),
                        isFavorite = catIdx == 0 && packIdx < 2
                    )
                )
            }
        }

        val pictureCategories = listOf(
            "Romance" to listOf("Lovely Moments", "Pink Hearts", "Sweet Memes", "Cute Moods"),
            "Sweet Moments" to listOf("Warm Hugs", "Happy Vibes", "Bestie Love", "Couple Goals"),
            "Celebration" to listOf("Anniversary", "Valentine", "Birthday", "Surprise")
        )

        pictureCategories.forEachIndexed { catIdx, (catName, titles) ->
            titles.forEachIndexed { packIdx, title ->
                val id = "pic_${catIdx}_${packIdx + 1}"
                result.add(
                    StickerPack(
                        id = id,
                        title = title,
                        categoryName = catName,
                        tabType = StickerTabType.PICTURE,
                        thumbnailRes = R.drawable.img_sticker_sample,
                        stickers = createStickers(id, 15),
                        isFavorite = catIdx == 0 && packIdx < 2
                    )
                )
            }
        }

        return result
    }
}
