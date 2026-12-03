package com.romanticstickers.love.stickers.wasticker.couple.utils

import android.app.Activity
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.core.net.toUri
import com.romanticstickers.love.stickers.wasticker.couple.ui.feature.main.MainActivity
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager

fun Activity.shareApp() {
    AppOpenManager.getInstance().disableAppResumeWithActivity(MainActivity::class.java)
    ShareCompat.IntentBuilder.from(this)
        .setType("text/plain")
        .setChooserTitle("Chooser title")
        .setText("http://play.google.com/store/apps/details?id=" + this.packageName)
        .startChooser()
}

fun Activity.policy() {
    AppOpenManager.getInstance().disableAppResumeWithActivity(MainActivity::class.java)
    val url = "https://sites.google.com/vtdglobal.com/personal-loan-loan-tool-policy/home"
    val i = Intent(Intent.ACTION_VIEW)
    i.data = url.toUri()
    startActivity(i)
}