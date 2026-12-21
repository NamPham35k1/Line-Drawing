package com.romanticstickers.love.stickers.wasticker.couple.ui.fragment.fragment_picture

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseFragment
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.ListStickerActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.OpenStickerPackActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.CategorySectionAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data.LoveStickerRepository
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.databinding.FragmentPictureBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class PictureFragment : BaseFragment<CommonVM, FragmentPictureBinding>() {

    private lateinit var categoryAdapter: CategorySectionAdapter

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinging(): FragmentPictureBinding =
        FragmentPictureBinding.inflate(layoutInflater)

    override fun initView() {
        categoryAdapter = CategorySectionAdapter(
            onSeeMoreClick = { section ->
                AdsHelper.loadAndShowInter(requireActivity(), Constants.RemoteKeys.inter_home, Constants.AdsKey.inter_home) {
                    ListStickerActivity.start(
                        requireContext(),
                        title = section.title,
                        tabType = section.tabType
                    )
                }
            },
            onPackClick = { pack ->
                AdsHelper.loadAndShowInter(requireActivity(), Constants.RemoteKeys.inter_home, Constants.AdsKey.inter_home) {
                    OpenStickerPackActivity.start(requireContext(), pack.id)
                }
            },
            onFavoriteClick = { pack ->
                LoveStickerRepository.toggleFavorite(pack.id)
            }
        )

        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = categoryAdapter
        }
    }

    override fun bindViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    LoveStickerRepository.isLoading,
                    LoveStickerRepository.packs
                ) { isLoading, allPacks -> isLoading to allPacks }
                    .collect { (isLoading, allPacks) ->
                        val showLoading = isLoading && allPacks.isEmpty()
                        if (showLoading) {
                            binding.lottieLoading.visibility = View.VISIBLE
                            binding.lottieLoading.playAnimation()
                            binding.rvCategories.visibility = View.GONE
                        } else {
                            binding.lottieLoading.cancelAnimation()
                            binding.lottieLoading.visibility = View.GONE
                            binding.rvCategories.visibility = View.VISIBLE
                            val sections = LoveStickerRepository.getSectionsForTab(
                                StickerTabType.PICTURE,
                                allPacks
                            )
                            categoryAdapter.submitList(sections)
                        }
                    }
            }
        }
    }
}
