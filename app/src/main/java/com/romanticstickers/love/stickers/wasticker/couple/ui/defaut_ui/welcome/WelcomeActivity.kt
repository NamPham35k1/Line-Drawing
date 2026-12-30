package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.welcome

import android.content.Intent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityWelcomeBinding
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.welcome_back.WelcomeBackActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.LineDrawActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineLevelFactory
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyles

/** First-launch welcome (Figma "1.01 / Welcome"). Continue -> the screen named by [EXTRA_NEXT] (default: the game, which starts the envelope tutorial). */
@AndroidEntryPoint
class WelcomeActivity : BaseActivity<WelcomeVM, ActivityWelcomeBinding>() {
    override fun createViewModel(): Class<WelcomeVM> = WelcomeVM::class.java

    override fun getViewDataBinding(): ActivityWelcomeBinding = ActivityWelcomeBinding.inflate(layoutInflater)

    override fun initView() {
        enableEdgeToEdge()
        showEnvelope()
        binding.tvContinue.tap {
            sharePrefApp.welcomeSeen = true
            val next = intent.getStringExtra(WelcomeBackActivity.EXTRA_NEXT)
            startActivity(Intent(this, if (next != null) Class.forName(next) else LineDrawActivity::class.java))
            finishAffinity()
        }
    }

    /** Same data as the "EASY" tutorial (the envelope), shown already drawn and not touchable. */
    private fun showEnvelope() {
        val v = binding.welcomeShape
        v.setOnTouchListener { _, _ -> true }
        v.lineStyle = LineStyles.byId(sharePrefApp.lineStyle)
        v.loadLevel(LineLevelFactory.tutorial())
        v.post { v.showCompleted() }
    }

    override fun bindViewModel() {}

    override fun onBackPressCustom() {}
}
