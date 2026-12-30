package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.welcome_back

import android.content.Intent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import com.vifarmer.ads.lib.admob.AdmobApi
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import com.vifarmer.ads.lib.callback.AppOpenCallback
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityWelcomeBackBinding
import com.google.android.gms.ads.appopen.AppOpenAd
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.ads.NativeType
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper.loadNative

/**
 * Welcome back. Used as the resume screen of the ads library, and once after the intro on the very first launch:
 * then [EXTRA_NEXT] names the screen that follows and Continue opens it.
 */
@AndroidEntryPoint
class WelcomeBackActivity : BaseActivity<WelcomeBackViewModel, ActivityWelcomeBackBinding>() {
    companion object {
        const val EXTRA_NEXT = "welcome_back_next"
        const val EXTRA_AFTER = "welcome_back_after"
    }

    private val nextScreen: String? by lazy { intent.getStringExtra(EXTRA_NEXT) }

    /** First-launch flow: go on to the next screen; otherwise just close. */
    private fun leave() {
        val next = nextScreen
        if (next == null) {
            finish()
            return
        }
        // first launch chain: Welcome back -> Welcome -> (permissions) -> game; EXTRA_AFTER names what follows next
        startActivity(
            Intent(this, Class.forName(next)).apply {
                this@WelcomeBackActivity.intent.getStringExtra(EXTRA_AFTER)?.let { putExtra(EXTRA_NEXT, it) }
            }
        )
        finishAffinity()
    }

    override fun createViewModel(): Class<WelcomeBackViewModel> = WelcomeBackViewModel::class.java

    override fun getViewDataBinding(): ActivityWelcomeBackBinding = ActivityWelcomeBackBinding.inflate(layoutInflater)

    override fun initView() {
        enableEdgeToEdge()
        //Preload
        AppOpenManager.getInstance().loadAd(this, AdmobApi.getInstance().getListIDByName(Constants.RemoteKeys.resume_wb), object : AppOpenCallback() {
            override fun onAdLoaded(ad: AppOpenAd?) {
                super.onAdLoaded(ad)
                binding.tvStart.alpha = 1f
                binding.tvStart.isEnabled = true
            }

            override fun onAdFailedToLoad() {
                super.onAdFailedToLoad()
                binding.tvStart.alpha = 1f
                binding.tvStart.isEnabled = true
            }
        }, Constants.RemoteKeys.resume_wb)

        binding.tvStart.tap {
            //Show resume preload
            AppOpenManager.getInstance().showAdIfAvailableWelcomeBack(
                this,
                AdmobApi.getInstance().getListIDByName(Constants.RemoteKeys.resume_wb),
                object : AppOpenCallback() {
                    override fun onAdFailedToShowFullScreenContent() {
                        super.onAdFailedToShowFullScreenContent()
                        leave()
                    }

                    override fun onAdDismissedFullScreenContent() {
                        super.onAdDismissedFullScreenContent()
                        leave()
                    }
                }, Constants.RemoteKeys.resume_wb
            )
        }
            //Load and show resume
            /*AppOpenManager.getInstance().loadAndShowResumeAds(this, AdmobApi.getInstance().getListIDByName(Constants.RemoteKeys.resume_wb), object : AppOpenCallback() {
                override fun onAdFailedToLoad() {
                    super.onAdFailedToLoad()
                    finish()
                }

                override fun onAdDismissedFullScreenContent() {
                    super.onAdDismissedFullScreenContent()
                    finish()
                }

                override fun onAdFailedToShowFullScreenContent() {
                    super.onAdFailedToShowFullScreenContent()
                    finish()
                }
            }, Constants.RemoteKeys.resume_wb)*//*
        }

        */AdsHelper.loadNative(
            activity = this,
            lifecycleOwner = this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_wb,
            remoteKeySecondary = Constants.RemoteKeys.native_wb,
            type = NativeType.NATIVE_LARGE_ABOVE
        )
    }

    override fun bindViewModel() {

    }

    override fun onBackPressCustom() {

    }

    override fun onBackPressedSystem() {
        if (nextScreen == null) finish()
    }
}
