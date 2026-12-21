package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.GridPackAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data.LoveStickerRepository
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityListStickerBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.ads.NativeType
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ListStickerActivity : BaseActivity<CommonVM, ActivityListStickerBinding>() {

    private lateinit var gridAdapter: GridPackAdapter
    private var categoryTitle: String = ""
    private var tabType: StickerTabType? = null

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinding(): ActivityListStickerBinding =
        ActivityListStickerBinding.inflate(layoutInflater)

    override fun initView() {
        categoryTitle = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.for_you)
        tabType = intent.getStringExtra(EXTRA_TAB_TYPE)?.let {
            runCatching { StickerTabType.valueOf(it) }.getOrNull()
        }

        binding.tvTitle.text = categoryTitle

        gridAdapter = GridPackAdapter(
            onPackClick = { pack ->
                OpenStickerPackActivity.start(this, pack.id)
            },
            onFavoriteClick = { pack ->
                LoveStickerRepository.toggleFavorite(pack.id)
            }
        )

        binding.icBack.setOnClickListener {
            AdsHelper.loadAndShowInter(this, Constants.RemoteKeys.inter_back, Constants.AdsKey.inter_back) {
                finish()
            }
        }

        AdsHelper.loadNative(
            activity = this,
            lifecycleOwner = this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_listitem_dropdown,
            adsKeyMain = Constants.AdsKey.native_listitem_dropdown,
            type = NativeType.NATIVE_LARGE_BELOW,
            isDropdown = true
        )

        binding.rvPackGrid.apply {
            layoutManager = GridLayoutManager(this@ListStickerActivity, 2)
            adapter = gridAdapter
        }
    }

    override fun bindViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    LoveStickerRepository.isLoading,
                    LoveStickerRepository.packs
                ) { isLoading, allPacks -> isLoading to allPacks }
                    .collect { (isLoading, allPacks) ->
                        val showLoading = isLoading && allPacks.isEmpty()
                        if (showLoading) {
                            binding.lottieLoading.visibility = View.VISIBLE
                            binding.lottieLoading.playAnimation()
                            binding.rvPackGrid.visibility = View.GONE
                        } else {
                            binding.lottieLoading.cancelAnimation()
                            binding.lottieLoading.visibility = View.GONE
                            binding.rvPackGrid.visibility = View.VISIBLE
                            val items = LoveStickerRepository.getPacksByCategory(categoryTitle, tabType)
                            gridAdapter.submitList(items)
                        }
                    }
            }
        }
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_TAB_TYPE = "extra_tab_type"

        fun start(context: Context, title: String, tabType: StickerTabType? = null) {
            val intent = Intent(context, ListStickerActivity::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                tabType?.let { putExtra(EXTRA_TAB_TYPE, it.name) }
            }
            context.startActivity(intent)
        }
    }
}
