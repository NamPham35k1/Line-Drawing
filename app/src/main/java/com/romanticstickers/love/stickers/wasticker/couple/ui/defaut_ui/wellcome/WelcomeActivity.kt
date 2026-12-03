package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.wellcome

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.ads.NativeType
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.welcome_back.WelcomeBackViewModel
import com.romanticstickers.love.stickers.wasticker.couple.ui.feature.main.MainActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper.loadNative
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityWelcomeBackBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityWellcomeBinding

class WelcomeActivity : BaseActivity<WelcomeBackViewModel, ActivityWellcomeBinding>() {
    override fun createViewModel(): Class<WelcomeBackViewModel> = WelcomeBackViewModel::class.java

    override fun getViewDataBinding(): ActivityWellcomeBinding = ActivityWellcomeBinding.inflate(layoutInflater)
    override fun initView() {
        binding.tvStart.tap {
            showActivity(MainActivity::class.java, null)
            finish()
        }
        AdsHelper.loadNative(
            activity = this,
            lifecycleOwner = this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_wel,
            remoteKeySecondary = Constants.RemoteKeys.native_wel,
            type = NativeType.NATIVE_LARGE_ABOVE
        )
    }

    override fun bindViewModel() {

    }

    override fun onBackPressedSystem() {
       finish()
    }
}