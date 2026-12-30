package com.romanticstickers.love.stickers.wasticker.couple.ui.settings

import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.Toast
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio
import com.romanticstickers.love.stickers.wasticker.couple.rate.SharePrefUtils

/**
 * "Rate us" dialog (Figma 4.02 / 4.03). Tapping a star lights stars 1..n, then:
 * 4-5 stars open the store listing, 1-3 stars just say thanks. The red button closes it.
 */
class RateDialog(context: Context) : Dialog(context, R.style.CustomAlertDialog) {

    private val stars = ArrayList<ImageView>()
    private var chosen = 0
    private val submit = Runnable { submitRating() }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(R.layout.dialog_rate_us)
        window?.apply {
            setBackgroundDrawable(0x00000000.toDrawable())
            setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setDimAmount(0.7f)
        }
        setCanceledOnTouchOutside(true)
        listOf(R.id.star1, R.id.star2, R.id.star3, R.id.star4, R.id.star5).forEachIndexed { i, id ->
            val v = findViewById<ImageView>(id)
            v.contentDescription = context.getString(R.string.rt_star_fmt, i + 1)
            v.setOnClickListener { select(i + 1) }
            stars.add(v)
        }
        findViewById<View>(R.id.btnClose).setOnClickListener {
            GameAudio.playClick()
            dismiss()
        }
        setOnDismissListener { stars.firstOrNull()?.removeCallbacks(submit) }
    }

    private fun select(n: Int) {
        GameAudio.playClick()
        chosen = n
        stars.forEachIndexed { i, v ->
            v.setImageResource(if (i < n) R.drawable.rt3_star_on else R.drawable.rt3_star_off)
        }
        stars[0].removeCallbacks(submit)
        stars[0].postDelayed(submit, 450)   // let the lit stars show before closing
    }

    private fun submitRating() {
        if (!isShowing || chosen == 0) return
        SharePrefUtils.forceRated(context)
        if (chosen >= 4) {
            openStoreListing()
        } else {
            Toast.makeText(context, R.string.rt_thanks, Toast.LENGTH_SHORT).show()
        }
        dismiss()
    }

    private fun openStoreListing() {
        val pkg = context.packageName
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$pkg".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$pkg".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
