package com.romanticstickers.love.stickers.wasticker.couple.ui.fragment.fragment_favorite

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseFragment
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.OpenStickerPackActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.GridPackAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data.LoveStickerRepository
import com.romanticstickers.love.stickers.wasticker.couple.databinding.FragmentFavoriteBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FavoriteFragment : BaseFragment<CommonVM, FragmentFavoriteBinding>() {

    private lateinit var gridAdapter: GridPackAdapter

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinging(): FragmentFavoriteBinding =
        FragmentFavoriteBinding.inflate(layoutInflater)

    override fun initView() {
        gridAdapter = GridPackAdapter(
            onPackClick = { pack ->
                AdsHelper.loadAndShowInter(requireActivity(), Constants.RemoteKeys.inter_home, Constants.AdsKey.inter_home) {
                    OpenStickerPackActivity.start(requireContext(), pack.id)
                }
            },
            onFavoriteClick = { pack ->
                LoveStickerRepository.toggleFavorite(pack.id)
            }
        )

        binding.rvFavorites.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = gridAdapter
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
                            binding.rvFavorites.visibility = View.GONE
                            binding.tvEmpty.visibility = View.GONE
                        } else {
                            binding.lottieLoading.cancelAnimation()
                            binding.lottieLoading.visibility = View.GONE
                            binding.rvFavorites.visibility = View.VISIBLE
                            val favorites = LoveStickerRepository.getFavoritePacks(allPacks)
                            gridAdapter.submitList(favorites)
                            binding.tvEmpty.visibility = if (favorites.isEmpty()) View.VISIBLE else View.GONE
                        }
                    }
            }
        }
    }
}
