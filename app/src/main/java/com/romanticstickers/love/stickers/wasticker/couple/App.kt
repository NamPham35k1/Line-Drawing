package com.romanticstickers.love.stickers.wasticker.couple

import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.splash.SplashActivity
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import com.vifarmer.ads.lib.application.AdsApplication
import dagger.hilt.android.HiltAndroidApp
import kotlin.jvm.java
@HiltAndroidApp
class App : AdsApplication(){
    companion object {
        lateinit var instance: App
            private set
    }
    override fun onCreate() {
        super.onCreate()
        instance = this
        AppOpenManager.getInstance().disableAppResumeWithActivity(SplashActivity::class.java)

    }
    override fun getAppTokenAdjust(): String {
        return getString(R.string.adjust_key)
    }

    override fun getFacebookID(): String {
        return getString(R.string.facebook_app_id)
    }

    override fun buildDebug(): Boolean {
        return false
    }
}