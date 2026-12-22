package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.permission

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.ads.NativeType
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.dialog.DialogPer
import com.romanticstickers.love.stickers.wasticker.couple.extention.openAppPermissionSettings
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.ui.feature.main.MainActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import com.romanticstickers.love.stickers.wasticker.couple.utils.PermissionManager
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityPermissionBinding
import com.romanticstickers.love.stickers.wasticker.couple.utils.setupCtaZoomAnimation
import com.vifarmer.ads.lib.Utils.EventTrackingHelper
import com.vifarmer.ads.lib.ads.app_open_ads.AppOpenManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PermissionActivity : BaseActivity<CommonVM, ActivityPermissionBinding>() {

    private lateinit var perStorageLauncher: ActivityResultLauncher<String>
    private lateinit var notificationLauncher: ActivityResultLauncher<String>

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java

    override fun getViewDataBinding(): ActivityPermissionBinding =
        ActivityPermissionBinding.inflate(layoutInflater)

    override fun initView() {
        EventTrackingHelper.logEvent(this, Constants.TrackingKeys.permission_open)
        // Only show the permission screen on the first launch
        sharePrefApp.isFirstOpenApp = false
        binding.frAds.setupCtaZoomAnimation()

        AdsHelper.loadNative(
            this,
            this,
            frAds = binding.frAds,
            remoteKeyMain = Constants.RemoteKeys.native_per,
            adsKeyMain =Constants.RemoteKeys.native_per ,
            type = NativeType.NATIVE_LARGE_ABOVE
        )

        val storagePermission = PermissionManager.getStoragePermission()

        perStorageLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            updatePermissionSwitchStates()
            if (!isGranted && storagePermission != null &&
                !shouldShowRequestPermissionRationale(storagePermission)
            ) {
                showPermissionSettingsDialog()
            }
        }

        notificationLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            updatePermissionSwitchStates()
            if (!isGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
            ) {
                showPermissionSettingsDialog()
            }
        }

        // Legacy write permission is only needed on Android 9 and below
        binding.rowStorage.visibility =
            if (storagePermission != null) View.VISIBLE else View.GONE

        // Notification runtime permission only exists on Android 13+
        binding.rowNotification.visibility =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) View.VISIBLE else View.GONE

        updatePermissionSwitchStates()

        binding.tvContinue.tap {
            EventTrackingHelper.logEvent(this, Constants.TrackingKeys.permission_continue_click)
            showActivity(MainActivity::class.java, null)
            finishAffinity()
        }
    }

    private fun showPermissionSettingsDialog() {
        if (supportFragmentManager.findFragmentByTag("dialog_permission_settings") != null) return
        val dialog = DialogPer {
            openAppPermissionSettings()
        }
        dialog.show(supportFragmentManager, "dialog_permission_settings")
    }

    override fun onResume() {
        super.onResume()
        updatePermissionSwitchStates()
        AppOpenManager.getInstance().enableAppResumeWithActivity(PermissionActivity::class.java)
    }

    private fun updatePermissionSwitchStates() {
        val isStorage = PermissionManager.hasStoragePermission(this)
        val isNotification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        binding.swOverlay.setOnCheckedChangeListener(null)
        binding.swOverlay.isChecked = isStorage
        binding.swOverlay.isEnabled = !isStorage
        binding.swOverlay.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                requestStoragePermission()
            }
        }

        binding.sWNotification.setOnCheckedChangeListener(null)
        binding.sWNotification.isChecked = isNotification
        binding.sWNotification.isEnabled = !isNotification
        binding.sWNotification.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                requestNotificationPermission()
            }
        }
    }

    private fun requestStoragePermission() {
        val permission = PermissionManager.getStoragePermission() ?: return
        perStorageLauncher.launch(permission)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun bindViewModel() {}

    override fun onBackPressCustom() {
        finishAffinity()
    }
}
