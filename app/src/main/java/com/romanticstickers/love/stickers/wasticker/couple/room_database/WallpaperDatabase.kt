package com.romanticstickers.love.stickers.wasticker.couple.room_database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.romanticstickers.love.stickers.wasticker.couple.model.TypeWallpaperConverter
import com.romanticstickers.love.stickers.wasticker.couple.model.Wallpaper

@Database(entities = [Wallpaper::class], version = 1, exportSchema = false)
@TypeConverters(TypeWallpaperConverter::class)
abstract class WallpaperDatabase : RoomDatabase() {
    abstract fun dao(): WallpaperDao
}