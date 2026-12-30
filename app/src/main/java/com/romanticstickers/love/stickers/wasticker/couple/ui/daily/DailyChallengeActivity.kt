package com.romanticstickers.love.stickers.wasticker.couple.ui.daily

import android.content.Intent
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityDailyChallengeBinding

/**
 * Daily Challenge grid (Figma section "03 · Daily Challenge", frames 3.02–3.06).
 * Ten days, one playable per calendar day. Tapping any other day shows a notice/toast.
 * Open it with: startActivity(Intent(this, DailyChallengeActivity::class.java)).
 */
@AndroidEntryPoint
class DailyChallengeActivity : BaseActivity<DailyVM, ActivityDailyChallengeBinding>() {

    private lateinit var adapter: DailyDayAdapter
    private val hideNotice = Runnable { binding.cardNotice.visibility = android.view.View.GONE }

    override fun createViewModel(): Class<DailyVM> = DailyVM::class.java
    override fun getViewDataBinding(): ActivityDailyChallengeBinding = ActivityDailyChallengeBinding.inflate(layoutInflater)

    private fun stateOf(day: Int): DayState {
        val today = sharePrefApp.dailyToday()
        return when {
            sharePrefApp.isDailyDone(day) -> DayState.DONE
            today in 1..10 && day == today -> DayState.TODAY
            today == 0 || day > today -> DayState.FUTURE
            else -> DayState.MISSED
        }
    }

    override fun initView() {
        binding.btnBack.setOnClickListener { finish() }
        adapter = DailyDayAdapter({ stateOf(it) }) { day, state -> onDayClicked(day, state) }
        binding.rvDays.layoutManager = GridLayoutManager(this, 2)
        binding.rvDays.adapter = adapter
        if (!sharePrefApp.dailyUnlocked()) showNotice(getString(R.string.dc_notice_need_l10_1), getString(R.string.dc_notice_need_l10_2), keep = true)
    }

    override fun onPause() {
        com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio.pauseMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio.init(this, sharePrefApp)
        com.romanticstickers.love.stickers.wasticker.couple.audio.GameAudio.startMusic()
        adapter.notifyDataSetChanged()
    }

    override fun bindViewModel() {}

    private fun onDayClicked(day: Int, state: DayState) {
        when (state) {
            DayState.TODAY -> startActivity(Intent(this, DailyPlayActivity::class.java).putExtra(DailyChallenge.EXTRA_DAY, day))
            DayState.FUTURE -> {
                if (!sharePrefApp.dailyUnlocked()) {
                    showNotice(getString(R.string.dc_notice_need_l10_1), getString(R.string.dc_notice_need_l10_2))
                } else {
                    val left = day - sharePrefApp.dailyToday()
                    showNotice(
                        getString(R.string.dc_notice_locked),
                        if (left <= 1) getString(R.string.dc_notice_tomorrow) else getString(R.string.dc_notice_in_days, left)
                    )
                }
            }
            DayState.DONE -> Toast.makeText(this, R.string.dc_toast_done, Toast.LENGTH_SHORT).show()
            DayState.MISSED -> Toast.makeText(this, R.string.dc_toast_missed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showNotice(line1: String, line2: String, keep: Boolean = false) {
        binding.tvNotice1.text = line1
        binding.tvNotice2.text = line2
        binding.cardNotice.visibility = android.view.View.VISIBLE
        binding.cardNotice.removeCallbacks(hideNotice)
        if (!keep) binding.cardNotice.postDelayed(hideNotice, 2500)
    }

    override fun onDestroy() {
        binding.cardNotice.removeCallbacks(hideNotice)
        super.onDestroy()
    }
}
