package com.romanticstickers.love.stickers.wasticker.couple.share_pref

import android.content.Context
import androidx.core.content.edit
import com.google.common.reflect.TypeToken
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class SharePrefApp @Inject constructor(
    @ApplicationContext context: Context
) {
    companion object {
        const val SHARED_PREF_NAME = "SharePrefConfigApp"
        const val FREE_THEME_VOICE_LOCK_IDS = "FREE_THEME_VOICE_LOCK_IDS"
        const val SELECTED_WORLD_CLOCKS = "SELECTED_WORLD_CLOCKS"

        const val FIRST_OPEN_APP = "FIRST_OPEN_APP"
        const val FIRST_OPEN_TAP_HOME = "FIRST_OPEN_TAP_HOME"
        const val RATING_APPEAR = "RatingAppear"
        const val ID_PATTERN = "ID_PATTERN"
        const val MODE = "MODE"
        const val TOGGLE_APP = "TOGGLE_APP"
        const val SWITCH_TURN_SERVICE = "SWITCH_TURN_SERVICE"

    }

    private val sharePref = context.getSharedPreferences(SHARED_PREF_NAME, Context.MODE_PRIVATE)


    var listThemeFree: Set<String>
        get() = sharePref.getStringSet(FREE_THEME_VOICE_LOCK_IDS, emptySet()) ?: emptySet()
        set(value) = sharePref.edit() { putStringSet(FREE_THEME_VOICE_LOCK_IDS, value) }

    var isFirstOpenApp: Boolean
        get() = sharePref.getBoolean(FIRST_OPEN_APP, true)
        set(value) = sharePref.edit() { putBoolean(FIRST_OPEN_APP, value) }
    var isFirstOpenTapHome: Boolean
        get() = sharePref.getBoolean(FIRST_OPEN_TAP_HOME, true)
        set(value) = sharePref.edit() { putBoolean(FIRST_OPEN_TAP_HOME, value) }

    var countRatingAppear: Int
        get() = sharePref.getInt(RATING_APPEAR, 1)
        set(value) = sharePref.edit {
            putInt(RATING_APPEAR, value)
        }
    var isRated: Boolean
        get() = sharePref.getBoolean("RATE", false)
        set(value) = sharePref.edit { putBoolean("RATE", value) }
    var idPattern: Int
        get() = sharePref.getInt(ID_PATTERN, 1)
        set(value) = sharePref.edit {
            putInt(ID_PATTERN, value)
        }
    var modeTilt: String?
        get() = sharePref.getString(MODE, "")
        set(value) = sharePref.edit {
            putString(MODE, value)
        }

    //
    var checktoggle: Boolean
        get() = sharePref.getBoolean(TOGGLE_APP, false)
        set(value) = sharePref.edit() { putBoolean(TOGGLE_APP, value) }

    var switchTurnService: Boolean
        get() = sharePref.getBoolean(SWITCH_TURN_SERVICE, true)
        set(value) = sharePref.edit() { putBoolean(SWITCH_TURN_SERVICE, value) }



    var ropeLevel: Int
        get() = sharePref.getInt("ROPE_LEVEL", 1)
        set(value) = sharePref.edit { putInt("ROPE_LEVEL", value) }

    var ropeCoins: Int
        get() = sharePref.getInt("ROPE_COINS", 0)
        set(value) = sharePref.edit { putInt("ROPE_COINS", value) }

    var lineLevel: Int
        get() = sharePref.getInt("LINE_LEVEL", 1)
        set(value) = sharePref.edit { putInt("LINE_LEVEL", value) }

    /** Highest level the player may open in the level list. */
    var lineUnlocked: Int
        get() = maxOf(sharePref.getInt("LINE_UNLOCKED", 1), lineLevel)
        set(value) = sharePref.edit { putInt("LINE_UNLOCKED", value) }

    /** One digit (0-3 stars) per level, level 1 first. */
    fun lineStars(level: Int): Int =
        sharePref.getString("LINE_STARS", "")?.getOrNull(level - 1)?.digitToIntOrNull() ?: 0

    /** Keeps the best result. */
    fun setLineStars(level: Int, stars: Int) {
        val s = StringBuilder(sharePref.getString("LINE_STARS", "") ?: "")
        while (s.length < level) s.append('0')
        if (stars > s[level - 1].digitToInt()) {
            s[level - 1] = ('0' + stars)
            sharePref.edit { putString("LINE_STARS", s.toString()) }
        }
    }

    var lineTutorialSeen: Boolean
        get() = sharePref.getBoolean("LINE_TUTORIAL", false)
        set(value) = sharePref.edit { putBoolean("LINE_TUTORIAL", value) }

    var welcomeSeen: Boolean
        get() = sharePref.getBoolean("WELCOME_SEEN", false)
        set(value) = sharePref.edit { putBoolean("WELCOME_SEEN", value) }

    /** Id of the chosen [com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyle]. */
    var lineStyle: Int
        get() = sharePref.getInt("LINE_STYLE", 0)
        set(value) = sharePref.edit { putInt("LINE_STYLE", value) }

    var lineVibrate: Boolean
        get() = sharePref.getBoolean("LINE_VIBRATE", true)
        set(value) = sharePref.edit { putBoolean("LINE_VIBRATE", value) }

    /** Background music on/off (Settings > Music). */
    var musicOn: Boolean
        get() = sharePref.getBoolean("MUSIC_ON", true)
        set(value) = sharePref.edit { putBoolean("MUSIC_ON", value) }

    /** Line / feedback sound effects on/off (Settings > Sound). */
    var soundOn: Boolean
        get() = sharePref.getBoolean("SOUND_ON", true)
        set(value) = sharePref.edit { putBoolean("SOUND_ON", value) }

    var panelOpacity: Int
        get() = sharePref.getInt("PANEL_OPACITY", 80) // default 80%
        set(value) = sharePref.edit {
            putInt("PANEL_OPACITY", value)
        }
    fun increaseCountRatingAppear() {
        val value = sharePref.getInt(RATING_APPEAR, 1)
        sharePref.edit {
            putInt(RATING_APPEAR, value + 1)
        }
    }

    // ---- Daily Challenge: 10 days, one playable per calendar day, unlocked after Level 10 ----
    /** True once Level 10 has been completed (level 11 is open). */
    fun dailyUnlocked(): Boolean = lineUnlocked > 10

    private fun dailyEpochDay(): Int {
        val now = System.currentTimeMillis()
        return ((now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L).toInt()
    }

    /** Calendar day on which Day 1 was opened (0 = challenge not started). */
    var dailyStartDay: Int
        get() = sharePref.getInt("DAILY_START_DAY", 0)
        set(value) = sharePref.edit { putInt("DAILY_START_DAY", value) }

    /**
     * Today's day of the challenge: 0 = still locked, 1..10 = playable day, 11 = the 10 days are over.
     * The first call after unlocking starts the challenge (today = Day 1).
     */
    fun dailyToday(): Int {
        if (!dailyUnlocked()) return 0
        val today = dailyEpochDay()
        if (dailyStartDay == 0) dailyStartDay = today
        return (today - dailyStartDay + 1).coerceIn(1, 11)
    }

    fun isDailyDone(day: Int): Boolean = sharePref.getString("DAILY_DONE", "")?.contains("|$day|") == true

    fun setDailyDone(day: Int) {
        if (isDailyDone(day)) return
        val cur = sharePref.getString("DAILY_DONE", "") ?: ""
        sharePref.edit { putString("DAILY_DONE", if (cur.isEmpty()) "|$day|" else "$cur$day|") }
    }

    /** Drives the red dot on the Daily icon: today's challenge exists and is not done yet. */
    fun dailyPending(): Boolean {
        val t = dailyToday()
        return t in 1..10 && !isDailyDone(t)
    }
}
