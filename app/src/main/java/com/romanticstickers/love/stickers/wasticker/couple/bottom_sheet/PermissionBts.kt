package com.romanticstickers.love.stickers.wasticker.couple.bottom_sheet

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentManager
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseBottomSheetFragment
import com.romanticstickers.love.stickers.wasticker.couple.databinding.LayoutBtsPerBinding
import com.romanticstickers.love.stickers.wasticker.couple.dialog.DialogPer
import com.romanticstickers.love.stickers.wasticker.couple.extention.clickWithBounce
import com.romanticstickers.love.stickers.wasticker.couple.extention.openAppPermissionSettings
import com.romanticstickers.love.stickers.wasticker.couple.utils.PermissionManager

class PermissionBts : BaseBottomSheetFragment<LayoutBtsPerBinding>(true) {

    var onStorageGranted: (() -> Unit)? = null
    private var hasNotifiedGranted = false

    private val storageLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        updateSwitch()
        if (isGranted) {
            notifyGrantedAndDismiss()
        } else {
            val permission = PermissionManager.getStoragePermission()
            if (permission != null && !shouldShowRequestPermissionRationale(permission)) {
                showSettingsDialog()
            }
        }
    }

    private val notificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        updateSwitch()
        if (!isGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            showSettingsDialog()
        }
    }

    override fun initView() {
        binding.rowStorage.visibility =
            if (PermissionManager.getStoragePermission() != null) View.VISIBLE else View.GONE
        binding.rowNotification.visibility =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) View.VISIBLE else View.GONE

        binding.tvContinue.clickWithBounce {
            if (PermissionManager.hasStoragePermission(requireContext())) {
                notifyGrantedAndDismiss()
            } else {
                dismiss()
            }
        }

        updateSwitch()
    }

    private fun updateSwitch() {
        val ctx = context ?: return
        val isStorage = PermissionManager.hasStoragePermission(ctx)
        val isNoti = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        binding.swOverlay.setOnCheckedChangeListener(null)
        binding.swOverlay.isChecked = isStorage
        binding.swOverlay.isEnabled = !isStorage
        binding.swOverlay.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                PermissionManager.getStoragePermission()?.let { storageLauncher.launch(it) }
            }
        }

        binding.swNotification.setOnCheckedChangeListener(null)
        binding.swNotification.isChecked = isNoti
        binding.swNotification.isEnabled = !isNoti
        binding.swNotification.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun notifyGrantedAndDismiss() {
        if (hasNotifiedGranted) return
        hasNotifiedGranted = true
        val callback = onStorageGranted
        dismissAllowingStateLoss()
        callback?.invoke()
    }

    private fun showSettingsDialog() {
        val fm = activity?.supportFragmentManager ?: return
        if (fm.findFragmentByTag("dialog_bts_permission_settings") != null) return
        DialogPer {
            activity?.let { AdsHelper.dismissAppOpen(it) }
            requireContext().openAppPermissionSettings()
        }.show(fm, "dialog_bts_permission_settings")
    }

    override fun onResume() {
        super.onResume()
        updateSwitch()
        if (PermissionManager.hasStoragePermission(requireContext()) && onStorageGranted != null) {
            notifyGrantedAndDismiss()
        }
    }

    override fun setViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): LayoutBtsPerBinding = LayoutBtsPerBinding.inflate(inflater, container, false)

    companion object {
        private const val TAG = "PermissionBts"

        fun show(fragmentManager: FragmentManager, onStorageGranted: (() -> Unit)? = null) {
            if (fragmentManager.findFragmentByTag(TAG) != null) return
            PermissionBts().apply {
                this.onStorageGranted = onStorageGranted
            }.show(fragmentManager, TAG)
        }
    }
}
