package com.romanticstickers.love.stickers.wasticker.couple.ui.settings

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.CheckBox
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyles
import com.romanticstickers.love.stickers.wasticker.couple.share_pref.SharePrefApp
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.LanguageSettingActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.LineStyleActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.SystemUtil
import com.romanticstickers.love.stickers.wasticker.couple.utils.policy
import com.romanticstickers.love.stickers.wasticker.couple.utils.shareApp
import java.util.Locale

/**
 * Full-screen Settings (Figma 4.01): Music, Sound, Haptic, Line style, Language, Rate, Share, Privacy.
 * Music/Sound/Haptic are stored in [SharePrefApp] (musicOn / soundOn / lineVibrate).
 * Row actions default to the app's own screens; override any lambda to customise.
 *
 *   SettingsDialog(this, sharePrefApp).apply { onDismissed = { refreshStyle() } }.show()
 */
class SettingsDialog(
    private val activity: Activity,
    private val prefs: SharePrefApp
) : Dialog(activity, R.style.CustomAlertDialog) {

    var onLineStyle: (() -> Unit)? = null
    var onLanguage: (() -> Unit)? = null
    var onRate: (() -> Unit)? = null
    var onShare: (() -> Unit)? = null
    var onPrivacy: (() -> Unit)? = null
    var onMusicChanged: ((Boolean) -> Unit)? = null
    var onSoundChanged: ((Boolean) -> Unit)? = null
    var onHapticChanged: ((Boolean) -> Unit)? = null
    var onDismissed: (() -> Unit)? = null

    private lateinit var swMusic: CheckBox
    private lateinit var swSound: CheckBox
    private lateinit var swHaptic: CheckBox
    private lateinit var tvLineStyle: TextView
    private lateinit var tvLanguage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_settings)
        window?.apply {
            setBackgroundDrawable(Color.parseColor("#0A1233").toDrawable())
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setDimAmount(0f)
        }

        swMusic = findViewById(R.id.swMusic)
        swSound = findViewById(R.id.swSound)
        swHaptic = findViewById(R.id.swHaptic)
        tvLineStyle = findViewById(R.id.tvLineStyle)
        tvLanguage = findViewById(R.id.tvLanguage)

        swMusic.isChecked = prefs.musicOn
        swSound.isChecked = prefs.soundOn
        swHaptic.isChecked = prefs.lineVibrate

        findViewById<View>(R.id.btnBack).setOnClickListener { GameAudio.playClick(); dismiss() }

        findViewById<View>(R.id.rowMusic).setOnClickListener {
            val on = !swMusic.isChecked
            swMusic.isChecked = on
            prefs.musicOn = on
            GameAudio.syncMusic()
            onMusicChanged?.invoke(on)
        }
        findViewById<View>(R.id.rowSound).setOnClickListener {
            val on = !swSound.isChecked
            swSound.isChecked = on
            prefs.soundOn = on
            GameAudio.playClick() // silent when just turned off
            onSoundChanged?.invoke(on)
        }
        findViewById<View>(R.id.rowHaptic).setOnClickListener {
            val on = !swHaptic.isChecked
            swHaptic.isChecked = on
            prefs.lineVibrate = on
            GameAudio.playClick()
            onHapticChanged?.invoke(on)
        }
        findViewById<View>(R.id.rowLineStyle).setOnClickListener {
            GameAudio.playClick()
            val cb = onLineStyle
            if (cb != null) cb() else activity.startActivity(Intent(activity, LineStyleActivity::class.java))
        }
        findViewById<View>(R.id.rowLanguage).setOnClickListener {
            GameAudio.playClick()
            val cb = onLanguage
            if (cb != null) cb() else activity.startActivity(Intent(activity, LanguageSettingActivity::class.java))
        }
        findViewById<View>(R.id.rowRate).setOnClickListener {
            GameAudio.playClick()
            val cb = onRate
            if (cb != null) cb() else RateDialog(activity).show()
        }
        findViewById<View>(R.id.rowShare).setOnClickListener {
            GameAudio.playClick()
            val cb = onShare
            if (cb != null) cb() else activity.shareApp()
        }
        findViewById<View>(R.id.rowPrivacy).setOnClickListener {
            GameAudio.playClick()
            val cb = onPrivacy
            if (cb != null) cb() else activity.policy()
        }
        setOnDismissListener { onDismissed?.invoke() }
    }

    override fun onStart() {
        super.onStart()
        refresh()
    }

    /** Re-reads the values shown on the right of the rows (call again after returning from Line style / Language). */
    fun refresh() {
        if (!::tvLineStyle.isInitialized) return
        tvLineStyle.text = LineStyles.byId(prefs.lineStyle).name
        val name = SystemUtil.getPreLanguageName(activity)
        tvLanguage.text = name.ifBlank { Locale.getDefault().displayName }
        swMusic.isChecked = prefs.musicOn
        swSound.isChecked = prefs.soundOn
        swHaptic.isChecked = prefs.lineVibrate
    }

    private fun openStoreListing() {
        val pkg = activity.packageName
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$pkg".toUri()))
        } catch (e: ActivityNotFoundException) {
            activity.startActivity(
                Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$pkg".toUri())
            )
        }
    }
}
