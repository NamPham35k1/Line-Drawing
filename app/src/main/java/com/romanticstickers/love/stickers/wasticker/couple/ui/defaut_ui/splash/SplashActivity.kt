package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.splash

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge

import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.InstallStatus
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.extention.toast
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.LanguageStartActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.no_internet.NoInternetActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.welcome_back.WelcomeBackActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivitySplashBinding
import com.vifarmer.ads.lib.Utils.EventTrackingHelper
import com.vifarmer.ads.lib.Utils.NetworkUtil
import com.vifarmer.ads.lib.Utils.RemoteConfigHelper
import com.vifarmer.ads.lib.admob.Admob
import com.vifarmer.ads.lib.admob.AdmobApi
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import com.vifarmer.ads.lib.ads.splash_ads.AsyncSplash
import com.vifarmer.ads.lib.callback.AppOpenCallback
import com.vifarmer.ads.lib.callback.BannerCallback
import com.vifarmer.ads.lib.callback.InterCallback
import com.vifarmer.ads.lib.callback.NativeCallback
import com.vifarmer.ads.lib.update_app.UpdateApplicationManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : BaseActivity<CommonVM, ActivitySplashBinding>() {
    private val TAG = "SplashActivity"
    private var jsonIdAdsDefault = ""
    private var isHandleAsyncSplash = false
    private var countOpenSplash = 1L

    private var progressJob: Job? = null
    private var wasJobRunning = false
    private var timeStart = 0

    companion object {
        var isShowSplashAds = false
        var isCloseSplashAds = false
        var appUpdateManager: AppUpdateManager? = null
        var installStateUpdatedListener: InstallStateUpdatedListener? = null
        var nativeLanguageMainPreload: NativeAd? = null
        var nativeLanguageClickPreload: NativeAd? = null
        var isShowNativeLanguagePreloadAtSplash = false
        var isShowNativeLanguageClickPreloadAtSplash = false
    }

    private val openCallback = object : AppOpenCallback() {
        override fun onNextAction() {
            super.onNextAction()
//            startNextAct()
        }

        override fun onAdShowedFullScreenContent() {
            super.onAdShowedFullScreenContent()
            isShowSplashAds = true
        }

        override fun onAdImpression() {
            super.onAdImpression()
            AppOpenManager.getInstance().appOpenAdSplash = null
        }

        override fun onAdDismissedFullScreenContent() {
            super.onAdDismissedFullScreenContent()
            isCloseSplashAds = true
        }

        override fun onAdFailedToShowFullScreenContent() {
            super.onAdFailedToShowFullScreenContent()
            isCloseSplashAds = true
        }
    }

    private val interCallback = object : InterCallback() {
        override fun onNextAction() {
            super.onNextAction()
            startNextAct()
        }

        override fun onAdShowedFullScreenContent() {
            super.onAdShowedFullScreenContent()
            isShowSplashAds = true
        }

        override fun onAdImpression() {
            super.onAdImpression()
            Admob.getInstance().interstitialAdSplash = null
        }

        override fun onAdDismissedFullScreenContent() {
            super.onAdDismissedFullScreenContent()
            isCloseSplashAds = true
        }

        override fun onAdFailedToShowFullScreenContent() {
            super.onAdFailedToShowFullScreenContent()
            isCloseSplashAds = true
        }
    }

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinding(): ActivitySplashBinding = ActivitySplashBinding.inflate(layoutInflater)

    override fun initView() {
        if (!isTaskRoot
            && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
            && intent.action != null && intent.action.equals(Intent.ACTION_MAIN)
        ) {
            finish()
            return
        }
        enableEdgeToEdge()
        AsyncSplash.getInstance().setTimeSplashCheck()
        isShowSplashAds = false
        isCloseSplashAds = false

        EventTrackingHelper.logEvent(this, Constants.TrackingKeys.splash_open)
        countOpenSplash = RemoteConfigHelper.getInstance().get_config_long(this, "countOpenSplash") + 1
        if (countOpenSplash <= 10) {
            Log.d(TAG, "logEvent: $countOpenSplash")
            EventTrackingHelper.logEvent(this, Constants.TrackingKeys.splash_open + "_${countOpenSplash}")
        }
        RemoteConfigHelper.getInstance().set_config_long_commit(this, "countOpenSplash", countOpenSplash)
        RemoteConfigHelper.getInstance().set_config_commit(this, "isLogEventLanguageFO", false)

        UpdateApplicationManager.getInstance().init(this, object : UpdateApplicationManager.IonUpdateApplication {
            override fun onUpdateApplicationFail() {
                toast(getString(R.string.update_application_fail))
                handleAsyncSplashJustOnce()
            }

            override fun onUpdateApplicationSuccess() {

            }

            override fun onMustNotUpdateApplication() {
                handleAsyncSplashJustOnce()
            }

            override fun requestUpdateFail() {
                handleAsyncSplashJustOnce()
            }
        })

        if (NetworkUtil.isNetworkActive(this)) {
            handleAsyncSplashJustOnce()
        } else {
            val bundle = Bundle()
            bundle.putString(Constants.ScreenKey.SCREEN, Constants.ScreenKey.SPLASH_ACTIVITY)
            showActivity(NoInternetActivity::class.java, bundle)
        }
    }

    private fun handleAsyncSplashJustOnce() {
        if (!isHandleAsyncSplash) { //important
            AsyncSplash.getInstance().init(
                activity = this@SplashActivity,
                appOpenCallback = openCallback,
                interCallback = interCallback,
                adjustKey = getString(R.string.adjust_key),
                linkServer = getString(R.string.link_server),
                appId = getString(R.string.app_id),
                jsonIdAdsDefault = jsonIdAdsDefault
            )
            //Test TechManager
            AsyncSplash.getInstance().setDebug(true) //Production set to false
            AsyncSplash.getInstance().setAsyncSplashAds()
            //AsyncSplash.getInstance().setLoadAndShowIdInterAdSplashAsync() //Nếu request load đồng thời inter_splash va inter_splash_high
            AsyncSplash.getInstance().setListTurnOffRemoteKeys(addListTurnOffRemoteKeys())
            //Case without welcome back
//            AsyncSplash.getInstance().setInitResumeAdsNormal()
            //Case welcome back above ads resume
            AsyncSplash.getInstance().setInitWelcomeBackAboveResumeAds(WelcomeBackActivity::class.java)
            //Case welcome back below ads resume
            AsyncSplash.getInstance().setUseAdPreloading(true)

//            AsyncSplash.getInstance().setInitWelcomeBackBelowResumeAds(WelcomeBackActivity::class.java)
            //If app use billing IAP
//            AsyncSplash.getInstance().setUseBilling(arrayListOf())
            AsyncSplash.getInstance().handleAsync(
                this@SplashActivity, this@SplashActivity, lifecycleScope,
                onAsyncSplashDone = {
                    loadBannerSettingForTech{
                        preloadANativeMainLanguage()
                    }

                },
                onNoInternetAction = {
                    interCallback.onNextAction()
                }
            )
            isHandleAsyncSplash = true
        }
    }


    private fun addListTurnOffRemoteKeys(): MutableList<String> {
        return mutableListOf(
            Constants.RemoteKeys.native_language,
            Constants.RemoteKeys.native_language_2,
            Constants.RemoteKeys.native_intro,
            Constants.RemoteKeys.native_intro_2,
            Constants.RemoteKeys.native_intro_full,
            Constants.RemoteKeys.native_intro_full_2,
            Constants.RemoteKeys.native_intro_full1,
            Constants.RemoteKeys.native_intro_full1_2,
            Constants.RemoteKeys.inter_intro,
            Constants.RemoteKeys.native_per,
            Constants.RemoteKeys.resume_wb,
            Constants.RemoteKeys.native_wb,
            Constants.RemoteKeys.native_popup,
            Constants.RemoteKeys.collapse_banner,
            Constants.RemoteKeys.collapse_preview,
            Constants.RemoteKeys.native_all,
            Constants.RemoteKeys.inter_all,
            Constants.RemoteKeys.inter_home,
            Constants.RemoteKeys.inter_back,
            Constants.RemoteKeys.collap_home,
            Constants.RemoteKeys.native_listitem_dropdown,
            Constants.RemoteKeys.native_pin,
            Constants.RemoteKeys.rewarded_items,
            Constants.RemoteKeys.rewarded_all,
        )
    }

    override fun bindViewModel() {

    }

    override fun onBackPressCustom() {

    }

    private fun preloadANativeMainLanguage() {
        Admob.getInstance().loadNativeAds(
            this,
            AdmobApi.getInstance().getListIDByName(Constants.AdsKey.native_language),
            object : NativeCallback() {
                override fun onNativeAdLoaded(nativeAd: NativeAd?) {
                    super.onNativeAdLoaded(nativeAd)
                    nativeLanguageMainPreload = nativeAd
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    isShowNativeLanguagePreloadAtSplash = true
                }
            }, Constants.RemoteKeys.native_language
        )
    }

    private fun loadBannerSettingForTech(onDone: () -> Unit) {
        var isDoneCalled = false
        val safeDone = {
            if (!isDoneCalled) {
                isDoneCalled = true
                onDone()
            }
        }
        Admob.getInstance().loadBannerAds(
            this,
            AdmobApi.getInstance().getListIDByName(Constants.RemoteKeys.banner_setting),
            binding.frAds,
            object : BannerCallback() {
                override fun onAdLoaded() {
                    super.onAdLoaded()
                    safeDone()
                }

                override fun onAdFailedToLoad() {
                    super.onAdFailedToLoad()
                    safeDone()
                }
            },
            {
                safeDone()
            },
            Constants.RemoteKeys.banner_setting
        )
    }
    private fun startNextAct() {
        progressJob?.cancel()
        binding.tvPercent.text = getString(R.string.loading, 99)
        binding.progressIndicator.progress = 99

        val bundle = Bundle()
        bundle.putString(Constants.ScreenKey.SCREEN, Constants.ScreenKey.SPLASH_ACTIVITY)
        showActivity(LanguageStartActivity::class.java, bundle)
        finish()

    }

    override fun onResume() {
        super.onResume()
        AsyncSplash.getInstance().checkShowSplashWhenFail()
        if (wasJobRunning || progressJob == null || !progressJob!!.isActive) {
            startProgress(timeStart) {
                startNextAct()
            }
        }
    }

    private fun startProgress(timeStart: Int, onComplete: () -> Unit) {
        progressJob?.cancel()

        progressJob = lifecycleScope.launch {
            for (i in timeStart..99) {
                binding.progressIndicator.progress = i
                binding.tvPercent.text = getString(R.string.loading, i)
                this@SplashActivity.timeStart = i
                delay(60)
            }
            onComplete()
        }
    }
}