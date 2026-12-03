package com.romanticstickers.love.stickers.wasticker.couple.ui.feature

import android.content.Context
import android.content.Intent
import android.view.View
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.extention.logDebug
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.rate.RatingDialog
import com.romanticstickers.love.stickers.wasticker.couple.rate.SharePrefUtils
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.LanguageSettingActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.DataProject
import com.romanticstickers.love.stickers.wasticker.couple.utils.SystemUtil
import com.romanticstickers.love.stickers.wasticker.couple.utils.policy
import com.romanticstickers.love.stickers.wasticker.couple.BuildConfig
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivitySettingBinding

class SettingActivity : BaseActivity<CommonVM, ActivitySettingBinding>() {

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinding(): ActivitySettingBinding = ActivitySettingBinding.inflate(layoutInflater)
    override fun initView() {
        binding.ivBack.tap { onBackPressedSystem() }
        binding.tvShare.tap {
            shareApp()
        }
        binding.llLanguage.setOnClickListener {
            val intent = Intent(this, LanguageSettingActivity::class.java)
            intent.putExtra("screen", "SettingsFragment")
            startActivity(intent)
        }
        binding.tvPrivacyPolicy.tap {
           policy()
        }
        binding.tvRateUs.tap {
            rateApp()
        }
        val version = getString(R.string.version, getAppVersionName())
        binding.tvAppVersion.text = version
    }

    override fun bindViewModel() {

    }
    override fun onResume() {
        super.onResume()
        checkRate()
    }

    private fun checkRate() {
        if (SharePrefUtils.isRated(this)) {
            binding.tvRateUs.visibility = View.GONE
            logDebug("check ","oke")
        } else {
            binding.tvRateUs.visibility = View.VISIBLE
        }
    }

    private fun rateApp() {
        RatingDialog(this).apply {
            setOnDismissListener {
                checkRate()
            }
        }.show()
    }

    private fun shareApp() {
        AdsHelper.dismissAppOpen(this)
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "text/plain"
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
        var shareMessage = getString(R.string.app_name)
        shareMessage = "$shareMessage \nhttps://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage)
        startActivity(Intent.createChooser(shareIntent, "Share to"))
    }

    override fun onPostResume() {
        super.onPostResume()
        binding.tvCurrentLanguage.text = getCurrentLanguage()
    }
    private fun getCurrentLanguage(): String {
        val currentIsoLang = SystemUtil.getPreLanguage(this)
        val currentLang = DataProject.listLanguage().find {
            it.isoLanguage == currentIsoLang
        }?.languageName

        return currentLang ?: "UnKnown"
    }
    fun Context.getAppVersionName(): String {
        return packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
    }
}