package com.romanticstickers.love.stickers.wasticker.couple.retrofit

import com.romanticstickers.love.stickers.wasticker.couple.model.Wallpaper
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerLove
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val STICKER_BASE_URL = "http://139.180.209.70/"
    private const val CURRENCY_BASE_URL = "https://currency-api.pages.dev/"

    val instance: ExchangeApiService by lazy {
        Retrofit.Builder()
            .baseUrl(CURRENCY_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExchangeApiService::class.java)
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(STICKER_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    suspend fun getAllWallpaper(): List<Wallpaper> {
        return try {
            apiService.getAllWallpaper()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun getAllLoveStickers(): List<StickerLove> {
        return try {
            apiService.getAllLoveStickers()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}
