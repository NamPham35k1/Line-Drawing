package com.romanticstickers.love.stickers.wasticker.couple.ui.rope_game

import android.view.View
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.RopeGameView
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityGameBinding
import com.romanticstickers.love.stickers.wasticker.couple.ui.rope_game.logic.RopeLevelFactory
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameActivity : BaseActivity<GameVM, ActivityGameBinding>() {

    private var level = 1

    override fun createViewModel(): Class<GameVM> = GameVM::class.java
    override fun getViewDataBinding(): ActivityGameBinding = ActivityGameBinding.inflate(layoutInflater)

    override fun initView() {
        binding.gameView.listener = object : RopeGameView.Listener {
            override fun onMovesChanged(moves: Int, canUndo: Boolean) {
                binding.btnUndo.alpha = if (canUndo) 1f else 0.4f
            }

            override fun onSolved() = showWin()
        }
        binding.btnUndo.setOnClickListener { binding.gameView.undo() }
        binding.btnRestart.setOnClickListener { binding.gameView.restart() }
        binding.btnNext.setOnClickListener { nextLevel() }
        level = sharePrefApp.ropeLevel
        updateCoins()
        startLevel()
    }

    override fun bindViewModel() {}

    private fun startLevel() {
        binding.tvLevel.text = getString(R.string.rope_level_fmt, level)
        binding.gameView.loadLevel(RopeLevelFactory.create(level))
    }

    private fun updateCoins() {
        binding.tvCoins.text = sharePrefApp.ropeCoins.toString()
    }

    private fun showWin() {
        val reward = 30
        sharePrefApp.ropeCoins += reward
        sharePrefApp.ropeLevel = level + 1
        binding.tvReward.text = "+$reward"
        binding.overlayWin.alpha = 0f
        binding.overlayWin.visibility = View.VISIBLE
        binding.overlayWin.animate().alpha(1f).setDuration(250).start()
        binding.winContent.scaleX = 0.6f
        binding.winContent.scaleY = 0.6f
        binding.winContent.animate().scaleX(1f).scaleY(1f).setDuration(450)
            .setInterpolator(android.view.animation.OvershootInterpolator(2f)).start()
        binding.confetti.burst()
        updateCoins()
    }

    private fun nextLevel() {
        binding.confetti.stop()
        binding.overlayWin.animate().alpha(0f).setDuration(200).withEndAction {
            binding.overlayWin.visibility = View.GONE
        }.start()
        level += 1
        startLevel()
    }
}
