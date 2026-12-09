package com.romanticstickers.love.stickers.wasticker.couple.retrofit

import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerLove
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val STICKER_BASE_URL = "http://139.180.209.70/"

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(STICKER_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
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
