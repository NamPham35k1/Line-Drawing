package com.romanticstickers.love.stickers.wasticker.couple.ui.daily

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import dagger.hilt.android.AndroidEntryPoint
import com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.FireLineView
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyles
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityDailyPlayBinding
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineLevelFactory

/** One day of the Daily Challenge (Figma 3.05 / 3.07): same board, hint and skip as the game. */
@AndroidEntryPoint
class DailyPlayActivity : BaseActivity<DailyVM, ActivityDailyPlayBinding>() {

    private var day = 1
    private var busy = false
    private val hideFail = Runnable { clearFailLook() }
    private val finishDay = Runnable { finish() }

    override fun createViewModel(): Class<DailyVM> = DailyVM::class.java
    override fun getViewDataBinding(): ActivityDailyPlayBinding = ActivityDailyPlayBinding.inflate(layoutInflater)

    override fun initView() {
        GameAudio.init(this, sharePrefApp)
        day = intent.getIntExtra(DailyChallenge.EXTRA_DAY, 1)
        binding.tvTitle.text = getString(R.string.dc_day_title, day)
        binding.tvTitle.setVerticalGradient(25.4f, DailyGradients.GOLD, DailyGradients.POS)
        binding.btnBack.setOnClickListener { finish() }
        binding.fireView.listener = object : FireLineView.Listener {
            override fun onProgress(fraction: Float) {
                binding.progress.setFraction(fraction, animate = !busy)
                if (!busy && fraction > 0f) GameAudio.playTick()
            }

            override fun onStrokeBroken() {
                GameAudio.playFail()
                vibrate()
                showFailLook()
                binding.root.removeCallbacks(hideFail)
                binding.root.postDelayed(hideFail, 800)
            }

            override fun onSolved() = onDaySolved()
        }
        // the hint glove runs along the whole remaining route (same API as the game screen)
        binding.fireView.hintHand = { x, y, visible ->
            val dd = resources.displayMetrics.density
            binding.imgGlove.visibility = if (visible) View.VISIBLE else View.GONE
            binding.imgGlove.x = binding.fireView.x + x - 32f * dd
            binding.imgGlove.y = binding.fireView.y + y - 6f * dd
        }
        binding.btnHint.setOnClickListener {
            if (busy) return@setOnClickListener
            if (!binding.fireView.showHint()) {
                Toast.makeText(this, R.string.line_hint_stuck, Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnSkip.setOnClickListener { if (!busy) onDaySolved() }
        binding.progress.setFraction(0f, animate = false)
        binding.fireView.loadLevel(LineLevelFactory.create(DailyChallenge.levelFor(day)))
    }

    override fun onPause() {
        GameAudio.pauseMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        GameAudio.init(this, sharePrefApp)
        GameAudio.startMusic()
        binding.fireView.lineStyle = LineStyles.byId(sharePrefApp.lineStyle)
    }

    override fun bindViewModel() {}

    private fun onDaySolved() {
        if (busy) return
        busy = true
        GameAudio.playWin()
        sharePrefApp.setDailyDone(day)
        binding.confetti.burst()
        binding.root.postDelayed(finishDay, 1600)
    }

    private fun showFailLook() {
        binding.failScrim.apply {
            animate().cancel()
            visibility = View.VISIBLE
            alpha = 0f
            animate().alpha(1f).setDuration(160).start()
        }
        binding.failBadge.apply {
            animate().cancel()
            visibility = View.VISIBLE
            scaleX = 0.3f; scaleY = 0.3f; alpha = 0f
            animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
                .setInterpolator(OvershootInterpolator(2f)).start()
        }
    }

    private fun clearFailLook() {
        binding.failBadge.animate().cancel()
        binding.failBadge.visibility = View.GONE
        binding.failScrim.animate().cancel()
        binding.failScrim.visibility = View.GONE
    }

    private fun vibrate() {
        if (!sharePrefApp.lineVibrate) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(150)
            }
        } catch (e: Exception) {
            // no vibrator: the red flash is enough
        }
    }

    override fun onDestroy() {
        binding.root.removeCallbacks(hideFail)
        binding.root.removeCallbacks(finishDay)
        super.onDestroy()
    }
}
