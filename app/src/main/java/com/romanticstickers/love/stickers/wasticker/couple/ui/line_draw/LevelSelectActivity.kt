package com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw

import android.content.Intent
import androidx.recyclerview.widget.GridLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityLevelSelectBinding
import com.romanticstickers.love.stickers.wasticker.couple.ui.line_draw.logic.LineLevelFactory
import dagger.hilt.android.AndroidEntryPoint

/** Levels, twelve per page, with the stars earned; finished / current / locked states. */
@AndroidEntryPoint
class LevelSelectActivity : BaseActivity<LevelSelectVM, ActivityLevelSelectBinding>() {

    private var page = 0
    private val pages = (LineLevelFactory.LEVEL_COUNT + PAGE_SIZE - 1) / PAGE_SIZE

    override fun createViewModel(): Class<LevelSelectVM> = LevelSelectVM::class.java
    override fun getViewDataBinding(): ActivityLevelSelectBinding =
        ActivityLevelSelectBinding.inflate(layoutInflater)

    override fun initView() {
        val unlocked = minOf(sharePrefApp.lineUnlocked, LineLevelFactory.LEVEL_COUNT)
        val current = sharePrefApp.lineLevel.coerceIn(1, LineLevelFactory.LEVEL_COUNT)
        binding.icBack.setOnClickListener { finish() }
        binding.tvProgress.text = getString(R.string.lv_current_fmt, current, LineLevelFactory.LEVEL_COUNT)
        binding.btnContinue.setOnClickListener { pick(current) }

        val adapter = LevelAdapter(unlocked, current, { sharePrefApp.lineStars(it) }) { pick(it) }
        binding.rvLevels.layoutManager = GridLayoutManager(this, 3)
        binding.rvLevels.adapter = adapter

        fun show(p: Int) {
            page = p.coerceIn(0, pages - 1)
            val first = page * PAGE_SIZE + 1
            val count = minOf(PAGE_SIZE, LineLevelFactory.LEVEL_COUNT - first + 1)
            adapter.showPage(first, count)
            binding.tvRange.text = getString(R.string.line_range_fmt, first, first + count - 1)
            binding.btnPrev.alpha = if (page == 0) 0.4f else 1f
            binding.btnNextPage.alpha = if (page == pages - 1) 0.4f else 1f
        }
        binding.btnPrev.setOnClickListener { show(page - 1) }
        binding.btnNextPage.setOnClickListener { show(page + 1) }
        show((current - 1) / PAGE_SIZE)
    }

    private fun pick(level: Int) {
        setResult(RESULT_OK, Intent().putExtra(EXTRA_LEVEL, level))
        finish()
    }

    override fun bindViewModel() {}

    companion object {
        const val EXTRA_LEVEL = "level"
        private const val PAGE_SIZE = 12
    }
}
