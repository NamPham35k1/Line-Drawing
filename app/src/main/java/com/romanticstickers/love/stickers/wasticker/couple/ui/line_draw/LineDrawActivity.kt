package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw

import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.FireLineView
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LineStyles
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityLineDrawBinding
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineLevelFactory
import com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio
import com.romanticstickers.love.stickers.wasticker.couple.ui.settings.ExitDialog
import com.romanticstickers.love.stickers.wasticker.couple.ui.settings.SettingsDialog
import com.romanticstickers.love.stickers.wasticker.couple.ui.settings.StillThereDialog
import dagger.hilt.android.AndroidEntryPoint

/** "One line draw": trace every stroke of the shape in a single continuous line. */
@AndroidEntryPoint
class LineDrawActivity : BaseActivity<LineDrawVM, ActivityLineDrawBinding>() {

    private var level = 1
    private var busy = false          // solved / skipping: ignore the board and the buttons
    private var hintUsed = false
    private var failures = 0

    private val showComplete = Runnable { showCompleteDialog() }
    private var perfectShown = false
    private val autoHome = Runnable {
        if (afterTutorial) {
            afterTutorial = false
            goToLevel(level)
        }
    }
    private val hideFail = Runnable {
        clearFailLook()
        if (tutorialMode) binding.fireView.startDemo()
    }

    /** Wrong move: the board blurs and dims so the red X stands out. */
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
                .setInterpolator(android.view.animation.OvershootInterpolator(2f)).start()
        }
    }

    private fun clearFailLook() {
        binding.failBadge.animate().cancel()
        binding.failBadge.visibility = View.GONE
        binding.failScrim.animate().cancel()
        binding.failScrim.visibility = View.GONE
    }
    private val finishSkip = Runnable { goToLevel(level + 1) }

    private val levelPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val picked = r.data?.getIntExtra(LevelSelectActivity.EXTRA_LEVEL, 0) ?: 0
        if (r.resultCode == RESULT_OK && picked > 0) goToLevel(picked)
    }

    override fun createViewModel(): Class<LineDrawVM> = LineDrawVM::class.java
    override fun getViewDataBinding(): ActivityLineDrawBinding = ActivityLineDrawBinding.inflate(layoutInflater)

    override fun initView() {
        GameAudio.init(this, sharePrefApp)
        binding.fireView.listener = object : FireLineView.Listener {
            override fun onProgress(fraction: Float) {
                setIq(fraction, animate = !busy)
                if (!busy && fraction > 0f) GameAudio.playTick()
                // drawing smoothly (no mistake yet) up to about half of the shape: cheer once
                if (!perfectShown && !busy && !tutorialMode && failures == 0 && fraction >= 0.5f) {
                    perfectShown = true
                    showPerfect()
                }
            }

            override fun onStrokeBroken() {
                failures++
                GameAudio.playFail()
                vibrate()
                showFailLook()
                binding.root.removeCallbacks(hideFail)
                binding.root.postDelayed(hideFail, 1200)
            }

            override fun onSolved() = onLevelSolved()
        }
        // the hint glove runs along the whole remaining route
        binding.fireView.hintHand = { x, y, visible ->
            val dd = resources.displayMetrics.density
            binding.imgHand.visibility = if (visible) View.VISIBLE else View.GONE
            binding.imgHand.x = binding.fireView.x + x - 35f * dd
            binding.imgHand.y = binding.fireView.y + y - 6f * dd
        }
        binding.btnHint.setOnClickListener {
            if (busy) return@setOnClickListener
            hintUsed = true
            if (!binding.fireView.showHint()) {
                Toast.makeText(this, R.string.line_hint_stuck, Toast.LENGTH_SHORT).show()
            }
        }
        binding.btnSkip.setOnClickListener { if (!busy) skipLevel() }
        binding.tvLevel.setOnClickListener {
            if (!busy) levelPicker.launch(Intent(this, LevelSelectActivity::class.java))
        }
        binding.btnDaily.setOnClickListener { openDaily() }
        binding.btnHelp.setOnClickListener { showHow() }
        binding.btnGotIt.setOnClickListener {
            hideHow()
            sharePrefApp.lineTutorialSeen = true
        }
        binding.btnSettings.setOnClickListener {
            GameAudio.playClick()
            SettingsDialog(this, sharePrefApp).show()
        }
        binding.btnRetry.setOnClickListener {
            binding.root.removeCallbacks(autoHome)
            afterTutorial = false
            binding.overlayComplete.visibility = View.GONE
            binding.confetti.clear()
            loadLevel()
        }
        binding.btnNext.setOnClickListener {
            binding.root.removeCallbacks(autoHome)
            val t = afterTutorial
            afterTutorial = false
            goToLevel(if (t) level else level + 1)
        }

        level = sharePrefApp.lineLevel.coerceAtLeast(1)
        loadLevel()
        if (!sharePrefApp.lineTutorialSeen) startTutorial()
    }

    override fun onResume() {
        super.onResume()
        GameAudio.init(this, sharePrefApp)
        GameAudio.startMusic()
        armIdleTimer()
        binding.dailyDot.visibility = if (dailyPending()) View.VISIBLE else View.GONE
        binding.fireView.lineStyle = LineStyles.byId(sharePrefApp.lineStyle)
    }

    override fun bindViewModel() {}

    private fun showHow() {
        binding.overlayHow.visibility = View.VISIBLE
        val v = binding.howShape
        val d = resources.displayMetrics.density
        v.setOnTouchListener { _, _ -> true }
        v.lineStyle = LineStyles.byId(sharePrefApp.lineStyle)
        v.demoHand = { x, y, visible ->
            binding.howHand.visibility = if (visible) View.VISIBLE else View.INVISIBLE
            binding.howHand.x = v.x + x - 25f * d
            binding.howHand.y = v.y + y - 4f * d
        }
        val play = {
            v.loadLevel(LineLevelFactory.tutorial())
            v.post { if (binding.overlayHow.visibility == View.VISIBLE) v.startDemo() }
        }
        v.onDemoDone = {
            v.postDelayed({ if (binding.overlayHow.visibility == View.VISIBLE) play() }, 1200L)
        }
        v.post { play() }
    }

    private fun hideHow() {
        binding.overlayHow.visibility = View.GONE
        binding.howShape.onDemoDone = null
        binding.howShape.stopDemo()
        binding.howHand.visibility = View.INVISIBLE
    }

    /** The bar shows how much of the current shape is traced. */
    private fun setIq(inLevel: Float, animate: Boolean) {
        binding.progress.setFraction(inLevel.coerceIn(0f, 1f), animate)
    }

    /** Red dot on the Daily button while today's challenge is still undone. */
    private fun dailyPending(): Boolean = sharePrefApp.dailyPending()

    private val hideDailyNotice = Runnable { binding.cardDailyNotice.visibility = View.GONE }

    private fun openDaily() {
        if (!sharePrefApp.dailyUnlocked()) {
            // Level 10 not finished yet: say so on the game screen and stay here
            binding.tvDailyNotice1.text = getString(R.string.dc_game_notice_1)
            binding.tvDailyNotice2.text = getString(R.string.dc_game_notice_2)
            binding.cardDailyNotice.visibility = View.VISIBLE
            binding.cardDailyNotice.removeCallbacks(hideDailyNotice)
            binding.cardDailyNotice.postDelayed(hideDailyNotice, 2500)
            return
        }
        startActivity(Intent(this, com.romanticstickers.love.stickers.wasticker.couple.ui.daily.DailyChallengeActivity::class.java))
    }

    private fun showPerfect() {
        binding.tvPerfect.apply {
            animate().cancel()
            visibility = View.VISIBLE
            alpha = 0f; scaleX = 0.4f; scaleY = 0.4f
            animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260)
                .setInterpolator(android.view.animation.OvershootInterpolator(2.2f))
                .withEndAction {
                    animate().alpha(0f).setStartDelay(900).setDuration(300)
                        .withEndAction { visibility = View.GONE }.start()
                }.start()
        }
    }

    private fun skipLevel() {
        busy = true
        // a skipped level stays at 0 stars; the next one opens
        sharePrefApp.lineUnlocked = maxOf(sharePrefApp.lineUnlocked, level + 1)
        binding.tvSkipLevel.text = getString(R.string.line_level_fmt, level + 1)
        binding.overlaySkip.visibility = View.VISIBLE
        binding.root.postDelayed(finishSkip, 900)
    }

    // ---- first launch: the shape draws itself while a hand follows it, then the player tries
    private var tutorialMode = false

    private fun gameChrome() = listOf(
        binding.tvLevel, binding.btnDaily, binding.dailyDot, binding.btnHelp, binding.btnSettings, binding.progress,
        binding.btnHint, binding.tvHint, binding.btnSkip, binding.tvSkip
    )

    private fun startTutorial() {
        tutorialMode = true
        gameChrome().forEach { it.visibility = View.INVISIBLE }
        binding.tvTutTitle.visibility = View.VISIBLE
        binding.tvTutHint.visibility = View.VISIBLE
        val d = resources.displayMetrics.density
        binding.fireView.loadLevel(LineLevelFactory.tutorial())
        binding.fireView.demoHand = { x, y, visible ->
            binding.imgHand.visibility = if (visible) View.VISIBLE else View.INVISIBLE
            binding.imgHand.x = binding.fireView.x + x - 35f * d
            binding.imgHand.y = binding.fireView.y + y - 6f * d
        }
        binding.fireView.onDemoDone = { if (tutorialMode) onLevelSolved() }
        binding.fireView.post { if (tutorialMode) binding.fireView.startDemo() }
    }

    private fun finishTutorial() {
        tutorialMode = false
        sharePrefApp.lineTutorialSeen = true
        binding.fireView.stopDemo()
        binding.fireView.demoHand = null
        binding.imgHand.visibility = View.GONE
        binding.tvTutTitle.visibility = View.GONE
        binding.tvTutHint.visibility = View.GONE
        binding.fireView.onDemoDone = null
        gameChrome().forEach { it.visibility = View.VISIBLE }
        afterTutorial = true
    }
    private var afterTutorial = false

    private fun onLevelSolved() {
        if (busy) return
        GameAudio.playWin()
        if (tutorialMode) finishTutorial()
        busy = true
        val stars = when {
            failures >= 3 -> 1
            hintUsed -> 2
            else -> 3
        }
        if (!afterTutorial) {
            sharePrefApp.setLineStars(level, stars)
            sharePrefApp.lineUnlocked = maxOf(sharePrefApp.lineUnlocked, level + 1)
            sharePrefApp.lineLevel = minOf(level + 1, LineLevelFactory.LEVEL_COUNT)
        }
        binding.confetti.burst()
        binding.root.postDelayed(showComplete, 900)
    }

    private fun showCompleteDialog() {
        binding.tvPerfect.animate().cancel()
        binding.tvPerfect.visibility = View.GONE
        val stars = if (afterTutorial) 3 else sharePrefApp.lineStars(level)
        binding.imgStars.setImageResource(
            when {
                stars >= 3 -> R.drawable.b3_stars3
                stars == 2 -> R.drawable.b3_stars2
                stars == 1 -> R.drawable.b3_stars1
                else -> R.drawable.b3_stars0
            }
        )
        // Figma 1.04: after the tutorial it is only the celebration (no message, no buttons), over a purple glow
        binding.tvResultMsg.visibility = if (afterTutorial) View.GONE else View.VISIBLE
        binding.rowResultBtns.visibility = if (afterTutorial) View.GONE else View.VISIBLE
        binding.overlayComplete.setBackgroundColor(if (afterTutorial) 0xB0261070.toInt() else 0xE6050A28.toInt())
        binding.overlayComplete.visibility = View.VISIBLE
        // first-launch tutorial: this screen only shows for a few seconds, then Level 1 opens
        if (afterTutorial) binding.root.postDelayed(autoHome, 3000)
    }

    private fun goToLevel(next: Int) {
        level = ((next - 1).coerceAtLeast(0) % LineLevelFactory.LEVEL_COUNT) + 1
        sharePrefApp.lineUnlocked = maxOf(sharePrefApp.lineUnlocked, level)
        sharePrefApp.lineLevel = level
        binding.confetti.clear()
        binding.overlayComplete.visibility = View.GONE
        binding.overlaySkip.visibility = View.GONE
        loadLevel()
    }

    private fun loadLevel() {
        busy = false
        hintUsed = false
        failures = 0
        perfectShown = false
        binding.root.removeCallbacks(showComplete)
        binding.root.removeCallbacks(finishSkip)
        binding.root.removeCallbacks(autoHome)
        binding.tvPerfect.animate().cancel()
        binding.tvPerfect.visibility = View.GONE
        clearFailLook()
        binding.tvLevel.text = getString(R.string.line_level_fmt, level)
        // the red dot appears as soon as Level 10 is done and today's daily challenge has not been played
        binding.dailyDot.visibility = if (dailyPending()) View.VISIBLE else View.GONE
        setIq(0f, animate = false)
        binding.fireView.loadLevel(LineLevelFactory.create(level))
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
            // no vibrator / permission revoked: the red flash is enough feedback
        }
    }

    // ---- exit dialog on back, "are you still there?" after a minute without touching the screen
    private val stillThere = Runnable {
        if (!isFinishing && !isDestroyed && !tutorialMode && !stillDialogShown) {
            stillDialogShown = true
            StillThereDialog(this) {
                stillDialogShown = false
                armIdleTimer()
            }.show()
        }
    }
    private var stillDialogShown = false

    private fun armIdleTimer() {
        binding.root.removeCallbacks(stillThere)
        binding.root.postDelayed(stillThere, 60_000L)
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (!stillDialogShown) armIdleTimer()
        return super.dispatchTouchEvent(ev)
    }

    override fun onBackPressedSystem() {
        ExitDialog(this, onKeepPlaying = {}, onExit = { finish() }).show()
    }

    override fun onPause() {
        GameAudio.pauseMusic()
        binding.root.removeCallbacks(stillThere)
        super.onPause()
    }

    override fun onDestroy() {
        binding.root.removeCallbacks(stillThere)
        binding.root.removeCallbacks(showComplete)
        binding.root.removeCallbacks(hideFail)
        binding.root.removeCallbacks(finishSkip)
        binding.root.removeCallbacks(autoHome)
        super.onDestroy()
    }
}
