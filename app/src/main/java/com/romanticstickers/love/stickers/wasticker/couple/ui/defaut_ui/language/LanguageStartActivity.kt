package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.lifecycle.lifecycleScope
import com.vifarmer.ads.lib.Utils.EventTrackingHelper
import com.vifarmer.ads.lib.Utils.RemoteConfigHelper
import com.vifarmer.ads.lib.admob.Admob
import com.vifarmer.ads.lib.admob.AdmobApi
import com.vifarmer.ads.lib.callback.BannerCallback
import com.vifarmer.ads.lib.callback.InterCallback
import com.vifarmer.ads.lib.callback.NativeCallback
import com.romanticstickers.love.stickers.wasticker.couple.extention.setEnableState
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.ads.NativeType
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.extention.logDebug
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.adapter.LanguageAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.model.LanguageModel
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.model.LanguageSubModel
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.splash.SplashActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.tutorial.TutorialActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import com.romanticstickers.love.stickers.wasticker.couple.utils.DataProject
import com.romanticstickers.love.stickers.wasticker.couple.utils.SystemUtil
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper.loadNative
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityLanguageBinding
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.splash.SplashActivity.Companion.isShowNativeLanguageClickPreloadAtSplash
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.splash.SplashActivity.Companion.nativeLanguageClickPreload
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.splash.SplashActivity.Companion.nativeLanguageMainPreload
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants.AdsKey.inter_splash
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants.AdsKey.native_intro
import com.romanticstickers.love.stickers.wasticker.couple.utils.setupCtaZoomAnimation
import com.vifarmer.ads.lib.ads.inter_ads.InterManager
import com.vifarmer.ads.lib.organic.TechManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale


class LanguageStartActivity : BaseActivity<LanguageViewModel, ActivityLanguageBinding>() {
    private var adapter: LanguageAdapter? = null
    private var model: Any? = null
    private var isChooseLanguage = false
    private var isPause = false
    private val TAG = "LanguageStartActivity"
    private var countOpenSplash = 1L

    companion object {
        var isLogEventLanguageUserView = false
        var nativeIntroPreload: NativeAd? = null
        var isShowNativeIntroPreloadAtSplash = false
    }

    override fun createViewModel(): Class<LanguageViewModel> = LanguageViewModel::class.java

    override fun getViewDataBinding(): ActivityLanguageBinding =
        ActivityLanguageBinding.inflate(layoutInflater)

    override fun initView() {
        countOpenSplash = RemoteConfigHelper.getInstance().get_config_long(this, "countOpenSplash")
        if (!RemoteConfigHelper.getInstance().get_config(this, "isLogEventLanguageFO")) {
            EventTrackingHelper.logEvent(this, Constants.TrackingKeys.language_fo_open)
            if (countOpenSplash <= 10) {
                EventTrackingHelper.logEvent(
                    this,
                    Constants.TrackingKeys.language_fo_open + "_${countOpenSplash}"
                )
                RemoteConfigHelper.getInstance().set_config(this, "isLogEventLanguageFO", true)
            }
        }

        binding.ivDone.setEnableState(false, R.drawable.ic_tick_off, R.drawable.ic_tick_on)
        binding.rclLanguage.adapter = adapter
        binding.ivBack.tap {
            onBackPressCustom()
        }
        setUpListLang()
        loadBannerSettingForTech()
        loadNativeLanguage()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preloadANativeClickLanguage()
    }
    override fun bindViewModel() {

    }

    override fun onBackPressCustom() {
        finishAffinity()
    }

    override fun onResume() {
        super.onResume()
        isPause = false
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isPause) {
                showNativeLanguagePreloadAtSplash()
            }
            if (SplashActivity.isShowSplashAds) {
                if (SplashActivity.isCloseSplashAds) {
                    if (countOpenSplash <= 10 && !isLogEventLanguageUserView && !isPause) {
                        EventTrackingHelper.logEvent(
                            this@LanguageStartActivity,
                            "language_user_view" + "_${countOpenSplash}"
                        )
                        EventTrackingHelper.logEvent(
                            this@LanguageStartActivity,
                            "language_user_view"
                        )
                        isLogEventLanguageUserView = true
                    }
                }
            } else {
                if (countOpenSplash <= 10 && !isLogEventLanguageUserView && !isPause) {
                    EventTrackingHelper.logEvent(
                        this@LanguageStartActivity,
                        "language_user_view" + "_${countOpenSplash}"
                    )
                    EventTrackingHelper.logEvent(this@LanguageStartActivity, "language_user_view")
                    isLogEventLanguageUserView = true
                }
            }
        }, 1000)
    }

    override fun onPause() {
        super.onPause()
        isPause = true
    }

    private fun setUpListLang() {

        val nativeManager = AdsHelper.loadNative(
            activity = this,
            lifecycleOwner = this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_language,
            remoteKeySecondary = Constants.RemoteKeys.native_language_2,
            type = NativeType.NATIVE_LARGE_ABOVE
        )

        adapter = LanguageAdapter(
            setLanguageDefault(),
            onClickSubLanguage = {
                logDebug(message = "ChekClickLFO: onClickSubLanguage: ${it.languageName}-${it.isoLanguage} ")
                binding.ivDone.alpha = 1f
                binding.ivDone.isEnabled = true
                EventTrackingHelper.logEvent(this, Constants.TrackingKeys.language_fo_choose)
                if (!isChooseLanguage) {
                    if (countOpenSplash <= 10) {
                        EventTrackingHelper.logEvent(
                            this,
                            Constants.TrackingKeys.language_fo_choose + "_${countOpenSplash}"
                        )
                    }
                }
                isChooseLanguage = true
                binding.ivDone.setEnableState(true, R.drawable.ic_tick_off, R.drawable.ic_tick_on)
                model = it
                translate((model as LanguageSubModel).isoLanguage)
                preloadANativeMainIntro()

            },
            onClickDropDown = {
                logDebug(message = "ChekClickLFO: onClickDropDown")
                nativeManager?.cancelAutoReloadNative()
                showNativeLanguageClickPreloadAtSplash()
                preloadANativeMainIntro()

            },
            onClickSingleLanguage = {
                logDebug(message = "ChekClickLFO: onClickSingleLanguage: ${it.languageName}-${it.isoLanguage}")
                binding.ivDone.setEnableState(true, R.drawable.ic_tick_off, R.drawable.ic_tick_on)
                model = it
                translate((model as LanguageModel).isoLanguage)
                nativeManager?.cancelAutoReloadNative()
                showNativeLanguageClickPreloadAtSplash()
                preloadANativeMainIntro()

            }
        )
        binding.rclLanguage.adapter = adapter
    }

    private fun setLanguageDefault(): List<LanguageModel> {
        val lists: MutableList<LanguageModel> = DataProject.listLanguage()

        return lists
    }

    private fun showNativeLanguageClickPreloadAtSplash() {
        if (SplashActivity.nativeLanguageClickPreload != null &&
            !SplashActivity.isShowNativeLanguageClickPreloadAtSplash &&
            Admob.getInstance().checkCondition(this, Constants.RemoteKeys.native_click)
        ) {
            val adView: NativeAdView = layoutInflater.inflate(
                R.layout.native_large_ads_with_button_above,
                binding.frAds,
                false
            ) as NativeAdView
            binding.frAds.addView(adView)
            Admob.getInstance()
                .populateNativeAdView(SplashActivity.nativeLanguageClickPreload, adView)
        }
    }

    fun ivDone(v: View) {
        startNextAct()
    }


    private fun startNextAct() {
        EventTrackingHelper.logEvent(this, Constants.TrackingKeys.language_fo_save_click)
        if (countOpenSplash < 11) EventTrackingHelper.logEvent(
            this,
            "language_fo_save_click_$countOpenSplash"
        )
        val editor = getSharedPreferences("MY_PRE", MODE_PRIVATE).edit()
        editor.putBoolean("openLanguage", true)
        editor.apply()
        if (model is LanguageSubModel) {
            SystemUtil.setPreLanguage(
                this@LanguageStartActivity,
                (model as LanguageSubModel).isoLanguage
            )
            SystemUtil.setPreLanguageName(this, (model as LanguageSubModel).languageName)
        } else {
            SystemUtil.setPreLanguage(
                this@LanguageStartActivity,
                (model as LanguageModel).isoLanguage
            )
            SystemUtil.setPreLanguageName(this, (model as LanguageModel).languageName)
        }
        SystemUtil.setLocale(this)
        showActivity(TutorialActivity::class.java, null)
        finish()
    }


    private fun getLocalizedString(context: Context, languageCode: String, resId: Int): String {
        val localeParts = languageCode.split("-")
        val myLocale = if (localeParts.size > 1) {
            Locale(localeParts[0], localeParts[1])
        } else {
            Locale(languageCode)
        }
        val config = Configuration(context.resources.configuration)
        config.setLocale(myLocale)
        val localizedContext = context.createConfigurationContext(config)
        return localizedContext.resources.getString(resId)
    }

    //ads
    private fun loadBannerSettingForTech() {
        Admob.getInstance().loadBannerAds(
            this,
            AdmobApi.getInstance().getListIDByName(Constants.AdsKey.banner_setting),
            binding.bannerSetting,
            object : BannerCallback() {},
            {},
            Constants.RemoteKeys.banner_setting
        )
    }


    private fun showNativeLanguagePreloadAtSplash() {
        if (SplashActivity.nativeLanguageMainPreload != null && !SplashActivity.isShowNativeLanguagePreloadAtSplash) {
            val adView: NativeAdView = layoutInflater.inflate(
                R.layout.native_large_ads_with_button_above,
                binding.frAds,
                false
            ) as NativeAdView
            binding.frAds.addView(adView)
            Admob.getInstance().populateNativeAdView(nativeLanguageMainPreload, adView)
        }
    }

    private fun preloadANativeMainIntro() {
        if (!TechManager.getInstance().isTech(this)) {
            Admob.getInstance().loadNativeAds(
                this,
                AdmobApi.getInstance().getListIDByName(Constants.AdsKey.native_intro),
                object : NativeCallback() {
                    override fun onNativeAdLoaded(nativeAd: NativeAd?) {
                        super.onNativeAdLoaded(nativeAd)
                        nativeIntroPreload = nativeAd
                    }

                    override fun onAdImpression() {
                        super.onAdImpression()
                        isShowNativeIntroPreloadAtSplash = true
                    }
                }, Constants.AdsKey.native_intro
            )
        }
    }

    private fun loadNativeLanguage() {
        binding.frAds.setupCtaZoomAnimation()
        AdsHelper.loadNative(
            activity = this,
            lifecycleOwner = this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_language,
            remoteKeySecondary = Constants.RemoteKeys.native_language_2,
            type = NativeType.NATIVE_LARGE_ABOVE
        )
    }
    private fun preloadANativeClickLanguage() {
        Admob.getInstance().loadNativeAds(
            this,
            AdmobApi.getInstance().getListIDByName(Constants.AdsKey.native_click),
            object : NativeCallback() {
                override fun onNativeAdLoaded(nativeAd: NativeAd?) {
                    super.onNativeAdLoaded(nativeAd)
                    nativeLanguageClickPreload = nativeAd
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    isShowNativeLanguageClickPreloadAtSplash = true
                }
            }, Constants.RemoteKeys.native_click
        )
    }
    private fun translate(code: String) {
        val isArabic = code == "ar"
        window.decorView.layoutDirection =
            if (isArabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR

        binding.tvHeader.text =
            getLocalizedString(this, code, R.string.please_select_language_to_continue)
        binding.tvLanguage.text = getLocalizedString(this, code, R.string.language)
    }
}