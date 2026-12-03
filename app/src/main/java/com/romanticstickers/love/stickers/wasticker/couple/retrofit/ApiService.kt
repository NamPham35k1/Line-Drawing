package com.romanticstickers.love.stickers.wasticker.couple.retrofit

import com.romanticstickers.love.stickers.wasticker.couple.model.Wallpaper
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerLove
import retrofit2.http.GET

interface ApiService {
    @GET("api/APP7_WallpaperLauncher/all")
    suspend fun getAllWallpaper(): List<Wallpaper>

    @GET("api/APP84_LoveSticker/getAll")
    suspend fun getAllLoveStickers(): List<StickerLove>
}
