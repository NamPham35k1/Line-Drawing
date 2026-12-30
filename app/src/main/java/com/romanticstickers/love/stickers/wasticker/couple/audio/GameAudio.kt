package com.romanticstickers.love.stickers.wasticker.couple.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.share_pref.SharePrefApp

/**
 * Background music (looped [MediaPlayer]) and short effects ([SoundPool]) for the game.
 * Everything honours [SharePrefApp.musicOn] / [SharePrefApp.soundOn]. Call from the main thread.
 *
 *   GameAudio.init(this, sharePrefApp)   // once, e.g. in the game activity's initView
 *   GameAudio.startMusic() / pauseMusic() // onResume / onPause
 *   GameAudio.playTick() / playFail() / playWin() / playClick()
 *   GameAudio.syncMusic()                 // after the Music switch changed
 */
object GameAudio {
    private var appContext: Context? = null
    private var prefs: SharePrefApp? = null
    private var pool: SoundPool? = null
    private var music: MediaPlayer? = null
    private var wantMusic = false
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val doPause = Runnable { pauseNow() }

    private var idTick = 0
    private var idFail = 0
    private var idWin = 0
    private var idClick = 0
    private val loaded = HashSet<Int>()
    private var lastTick = 0L

    private const val MUSIC_VOLUME = 0.35f
    private const val TICK_GAP_MS = 60L

    private var startedActivities = 0
    private var callbacksRegistered = false

    /** Music follows the app, not a screen: it plays while any of our screens is visible and pauses only when the app leaves the foreground. */
    private fun registerLifecycle(app: android.app.Application) {
        if (callbacksRegistered) return
        callbacksRegistered = true
        app.registerActivityLifecycleCallbacks(object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: android.app.Activity) {
                startedActivities++
                startMusic()
            }

            override fun onActivityStopped(activity: android.app.Activity) {
                startedActivities = (startedActivities - 1).coerceAtLeast(0)
                if (startedActivities == 0) {
                    handler.removeCallbacks(doPause)
                    handler.postDelayed(doPause, 400L)
                }
            }

            override fun onActivityCreated(activity: android.app.Activity, savedInstanceState: android.os.Bundle?) {}
            override fun onActivityResumed(activity: android.app.Activity) {}
            override fun onActivityPaused(activity: android.app.Activity) {}
            override fun onActivitySaveInstanceState(activity: android.app.Activity, outState: android.os.Bundle) {}
            override fun onActivityDestroyed(activity: android.app.Activity) {}
        })
    }

    fun init(context: Context, sharePrefApp: SharePrefApp) {
        prefs = sharePrefApp
        val app = context.applicationContext
        appContext = app
        (app as? android.app.Application)?.let { registerLifecycle(it) }
        if (pool != null) return
        loaded.clear()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
        sp.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) loaded.add(sampleId) }
        idTick = sp.load(app, R.raw.snd_tick, 1)
        idFail = sp.load(app, R.raw.snd_fail, 1)
        idWin = sp.load(app, R.raw.snd_win, 1)
        idClick = sp.load(app, R.raw.snd_click, 1)
        pool = sp
    }

    // ---- music
    fun startMusic() {
        handler.removeCallbacks(doPause)   // moving Game -> Daily -> Game: the next screen resumes before this fires
        wantMusic = true
        syncMusic()
    }

    /** Kept for old callers: screens no longer pause the music, the app lifecycle does (see [registerLifecycle]). */
    @Suppress("UNUSED_PARAMETER")
    fun pauseMusic() {
    }

    private fun pauseNow() {
        wantMusic = false
        try {
            music?.takeIf { it.isPlaying }?.pause()
        } catch (e: IllegalStateException) {
        }
    }

    /** Applies the Music switch: plays when wanted and enabled, pauses otherwise. */
    fun syncMusic() {
        val p = prefs ?: return
        if (!wantMusic || !p.musicOn) {
            try {
                music?.takeIf { it.isPlaying }?.pause()
            } catch (e: IllegalStateException) {
            }
            return
        }
        val ctx = appContext ?: return
        try {
            val mp = music ?: MediaPlayer.create(ctx, R.raw.snd_music)?.also {
                it.setOnErrorListener { player, _, _ -> player.release(); music = null; true }
                it.isLooping = true
                it.setVolume(MUSIC_VOLUME, MUSIC_VOLUME)
                music = it
            }
            if (mp != null && !mp.isPlaying) mp.start()
        } catch (e: Exception) {
            music?.release()
            music = null
        }
    }

    // ---- effects
    fun playTick() {
        val now = SystemClock.uptimeMillis()
        if (now - lastTick < TICK_GAP_MS) return
        lastTick = now
        play(idTick, 0.45f)
    }

    fun playFail() = play(idFail, 0.9f)
    fun playWin() = play(idWin, 0.9f)
    fun playClick() = play(idClick, 0.7f)

    private fun play(id: Int, volume: Float) {
        if (prefs?.soundOn != true || id == 0 || id !in loaded) return
        pool?.play(id, volume, volume, 1, 0, 1f)
    }

    fun release() {
        handler.removeCallbacks(doPause)
        wantMusic = false
        music?.release()
        music = null
        pool?.release()
        pool = null
        loaded.clear()
    }
}
