package com.romanticstickers.love.stickers.wasticker.couple.ui.feature

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.room.util.findColumnIndexBySuffix
import com.airbnb.lottie.LottieDrawable
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityHomeBinding
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivitySuccessBinding

class SuccessActivity : BaseActivity<CommonVM, ActivitySuccessBinding>() {

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinding(): ActivitySuccessBinding = ActivitySuccessBinding.inflate(layoutInflater)
    override fun initView() {

        val keyTurn = intent.getStringExtra("KEY_TURN")
        if (keyTurn == "TURN_ON") {
            binding.tvContent.visibility = View.VISIBLE
            binding.tvContent2.visibility = View.GONE
        } else {
            binding.tvContent.visibility = View.GONE
            binding.tvContent2.visibility = View.VISIBLE
        }
        binding.lotteAnimation.apply {
            setAnimation(R.raw.sucess)
            repeatCount = LottieDrawable.INFINITE
            playAnimation()
        }

    }

    override fun bindViewModel() {
        binding.icBack.tap {
            finish()
        }
    }
}
