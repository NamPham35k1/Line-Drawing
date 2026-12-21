package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers

import android.content.Context
import android.content.Intent
import androidx.recyclerview.widget.GridLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.bottom_sheet.PermissionBts
import com.romanticstickers.love.stickers.wasticker.couple.extention.loadStickerImage
import com.romanticstickers.love.stickers.wasticker.couple.ui.feature.main.MainActivity
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.WhiteTileStickerAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data.LoveStickerRepository
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerItem
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerPack
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.utils.StickerActionHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.PermissionManager
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivitySingleStickerBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SingleStickerActivity : BaseActivity<CommonVM, ActivitySingleStickerBinding>() {

    private lateinit var otherStickersAdapter: WhiteTileStickerAdapter
    private var selectedSticker: StickerItem? = null
    private var currentPack: StickerPack? = null

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinding(): ActivitySingleStickerBinding =
        ActivitySingleStickerBinding.inflate(layoutInflater)

    override fun initView() {
        val packId = intent.getStringExtra(EXTRA_PACK_ID)
        val stickerId = intent.getStringExtra(EXTRA_STICKER_ID)

        currentPack = packId?.let { LoveStickerRepository.getPackById(it) }
            ?: LoveStickerRepository.packs.value.firstOrNull()
        val stickers = currentPack?.stickers.orEmpty()
        selectedSticker = stickers.firstOrNull { it.id == stickerId } ?: stickers.firstOrNull()

        fun updateSelectedImage(sticker: StickerItem) {
            val isPhoto = currentPack?.tabType == StickerTabType.PICTURE || !sticker.imageUrl.isNullOrEmpty() || sticker.packId.contains("pic", ignoreCase = true) || sticker.packId.contains("api", ignoreCase = true)
            if (isPhoto) {
                binding.ivSelectedSticker.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                binding.ivSelectedSticker.setPadding(0, 0, 0, 0)
            } else {
                binding.ivSelectedSticker.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                val p = (16 * resources.displayMetrics.density).toInt()
                binding.ivSelectedSticker.setPadding(p, p, p, p)
            }
            binding.ivSelectedSticker.loadStickerImage(sticker.imageUrl, binding.lottieSelectedLoading)
        }

        selectedSticker?.let { updateSelectedImage(it) }

        otherStickersAdapter = WhiteTileStickerAdapter { sticker ->
            selectedSticker = sticker
            updateSelectedImage(sticker)
        }

        binding.rvOtherStickers.apply {
            layoutManager = GridLayoutManager(this@SingleStickerActivity, 3)
            adapter = otherStickersAdapter
        }
        otherStickersAdapter.submitList(stickers)

        binding.icBack.setOnClickListener {
            AdsHelper.loadAndShowInter(this, Constants.RemoteKeys.inter_back, Constants.AdsKey.inter_back) {
                finish()
            }
        }

        binding.ivHome.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_SELECT_HOME, true)
            }
            startActivity(intent)
            finish()
        }

        binding.btnAddWhatsApp.setOnClickListener {
            StickerActionHelper.addToWhatsApp(this, selectedSticker, currentPack)
        }

        binding.btnAddTelegram.setOnClickListener {
            StickerActionHelper.addToTelegram(this, selectedSticker, currentPack)
        }

        binding.btnShare.setOnClickListener {
            selectedSticker?.let { sticker ->
                StickerActionHelper.shareSticker(this, sticker)
            }
        }

        binding.btnDownload.setOnClickListener {
            val sticker = selectedSticker ?: return@setOnClickListener
            if (!PermissionManager.hasStoragePermission(this)) {
                PermissionBts.show(supportFragmentManager) {
                    StickerActionHelper.downloadSticker(this, sticker)
                }
            } else {
                StickerActionHelper.downloadSticker(this, sticker)
            }
        }
    }

    override fun bindViewModel() {
    }

    companion object {
        private const val EXTRA_PACK_ID = "extra_pack_id"
        private const val EXTRA_STICKER_ID = "extra_sticker_id"

        fun start(context: Context, packId: String, stickerId: String? = null) {
            val intent = Intent(context, SingleStickerActivity::class.java).apply {
                putExtra(EXTRA_PACK_ID, packId)
                stickerId?.let { putExtra(EXTRA_STICKER_ID, it) }
            }
            context.startActivity(intent)
        }
    }
}
