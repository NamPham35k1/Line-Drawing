package com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers

import android.content.Context
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.bottom_sheet.PermissionBts
import com.romanticstickers.love.stickers.wasticker.couple.extention.loadStickerImage
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.adapter.WhiteTileStickerAdapter
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.data.LoveStickerRepository
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerPack
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.model.StickerTabType
import com.romanticstickers.love.stickers.wasticker.couple.ui.love_stickers.utils.StickerActionHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.PermissionManager
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityOpenStickerPackBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.ads.NativeType
import com.romanticstickers.love.stickers.wasticker.couple.extention.logDebug
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OpenStickerPackActivity : BaseActivity<CommonVM, ActivityOpenStickerPackBinding>() {

    private lateinit var stickerAdapter: WhiteTileStickerAdapter
    private var packId: String = ""
    private var currentPack: StickerPack? = null

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinding(): ActivityOpenStickerPackBinding =
        ActivityOpenStickerPackBinding.inflate(layoutInflater)

    override fun initView() {
        packId = intent.getStringExtra(EXTRA_PACK_ID)
            ?: LoveStickerRepository.packs.value.firstOrNull()?.id.orEmpty()

        stickerAdapter = WhiteTileStickerAdapter { sticker ->
            SingleStickerActivity.start(
                this,
                packId = packId,
                stickerId = sticker.id
            )
        }

        binding.rvStickers.apply {
            layoutManager = GridLayoutManager(this@OpenStickerPackActivity, 3)
            adapter = stickerAdapter
        }

        binding.icBack.setOnClickListener {
            AdsHelper.loadAndShowInter(this, Constants.RemoteKeys.inter_back, Constants.AdsKey.inter_back) {
                finish()
                logDebug("backInter","nampt")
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

        binding.ivPackFavorite.setOnClickListener {
            if (packId.isNotEmpty()) {
                LoveStickerRepository.toggleFavorite(packId)
            }
        }

        binding.ivShare.setOnClickListener {
            currentPack?.let { pack ->
                StickerActionHelper.shareStickerPack(this, pack)
            }
        }

        binding.ivDownload.setOnClickListener {
            val pack = currentPack ?: return@setOnClickListener
            if (!PermissionManager.hasStoragePermission(this)) {
                PermissionBts.show(supportFragmentManager) {
                    StickerActionHelper.downloadStickerPack(this, pack)
                }
            } else {
                StickerActionHelper.downloadStickerPack(this, pack)
            }
        }

        binding.btnAddWhatsApp.setOnClickListener {
            StickerActionHelper.addToWhatsApp(this, null, currentPack)
        }

        binding.btnAddTelegram.setOnClickListener {
            StickerActionHelper.addToTelegram(this, null, currentPack)
        }
    }

    override fun bindViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                LoveStickerRepository.packs.collect { allPacks ->
                    val pack = allPacks.firstOrNull { it.id == packId } ?: allPacks.firstOrNull()
                    if (pack != null) {
                        currentPack = pack
                        binding.tvTopTitle.text = pack.title
                        binding.tvPackTitle.text = pack.title
                        binding.tvPackCount.text = getString(R.string.items_count, pack.itemCount)
                        if (pack.tabType == StickerTabType.PICTURE) {
                            binding.ivPackThumb.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                            binding.ivPackThumb.setPadding(0, 0, 0, 0)
                        } else {
                            binding.ivPackThumb.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                            val p = (10 * resources.displayMetrics.density).toInt()
                            binding.ivPackThumb.setPadding(p, p, p, p)
                        }
                        binding.ivPackThumb.loadStickerImage(pack.thumbnailUrl, binding.lottiePackThumbLoading)
                        binding.ivPackFavorite.setImageResource(
                            if (pack.isFavorite) R.drawable.ic_love_heart_bold else R.drawable.ic_love_heart_linear
                        )
                        stickerAdapter.submitList(pack.stickers)
                    }
                }
            }
        }
    }

    companion object {
        private const val EXTRA_PACK_ID = "extra_pack_id"

        fun start(context: Context, packId: String) {
            val intent = Intent(context, OpenStickerPackActivity::class.java).apply {
                putExtra(EXTRA_PACK_ID, packId)
            }
            context.startActivity(intent)
        }
    }
}
