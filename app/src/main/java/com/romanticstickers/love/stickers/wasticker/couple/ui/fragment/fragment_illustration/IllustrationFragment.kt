package com.romanticstickers.love.stickers.wasticker.couple.ui.fragment.fragment_illustration

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseFragment
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.ListStickerActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.OpenStickerPackActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.SingleStickerActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.CategorySectionAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.ForYouStickerAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data.LoveStickerRepository
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.FragmentIllustrationBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class IllustrationFragment : BaseFragment<CommonVM, FragmentIllustrationBinding>() {

    private lateinit var forYouAdapter: ForYouStickerAdapter
    private lateinit var categoryAdapter: CategorySectionAdapter

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinging(): FragmentIllustrationBinding =
        FragmentIllustrationBinding.inflate(layoutInflater)

    override fun initView() {
        forYouAdapter = ForYouStickerAdapter { sticker ->
            AdsHelper.loadAndShowInter(requireActivity(), Constants.RemoteKeys.inter_home, Constants.AdsKey.inter_home) {
                SingleStickerActivity.start(
                    requireContext(),
                    packId = sticker.packId,
                    stickerId = sticker.id
                )
            }
        }
        binding.rvForYou.apply {
            layoutManager = GridLayoutManager(requireContext(), 2, GridLayoutManager.HORIZONTAL, false)
            adapter = forYouAdapter
        }
        forYouAdapter.submitList(LoveStickerRepository.forYouStickers)

        binding.tvForYouSeeMore.setOnClickListener {
            AdsHelper.loadAndShowInter(requireActivity(), Constants.RemoteKeys.inter_home, Constants.AdsKey.inter_home) {
                ListStickerActivity.start(
                    requireContext(),
                    title = getString(R.string.for_you),
                    tabType = StickerTabType.ILLUSTRATION
                )
            }
        }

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
                            binding.lottieForYouLoading.visibility = View.VISIBLE
                            binding.lottieForYouLoading.playAnimation()
                            binding.lottieCategoriesLoading.visibility = View.VISIBLE
                            binding.lottieCategoriesLoading.playAnimation()
                            binding.rvForYou.visibility = View.INVISIBLE
                            binding.rvCategories.visibility = View.GONE
                        } else {
                            binding.lottieForYouLoading.cancelAnimation()
                            binding.lottieForYouLoading.visibility = View.GONE
                            binding.lottieCategoriesLoading.cancelAnimation()
                            binding.lottieCategoriesLoading.visibility = View.GONE
                            binding.rvForYou.visibility = View.VISIBLE
                            binding.rvCategories.visibility = View.VISIBLE
                            forYouAdapter.submitList(LoveStickerRepository.forYouStickers)
                            val sections = LoveStickerRepository.getSectionsForTab(
                                StickerTabType.ILLUSTRATION,
                                allPacks
                            )
                            categoryAdapter.submitList(sections)
                        }
                    }
            }
        }
    }
}
