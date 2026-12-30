package com.romanticstickers.love.stickers.wasticker.couple.ui.daily

/** Which shape each day of the Daily Challenge uses (indexes into the existing level graphs). */
object DailyChallenge {
    const val DAYS = 10
    const val EXTRA_DAY = "daily_day"
    private val LEVELS = intArrayOf(3, 6, 9, 12, 16, 20, 25, 30, 36, 42)

    fun levelFor(day: Int): Int = LEVELS[(day - 1).coerceIn(0, DAYS - 1)]
}
