package com.romanticstickers.love.stickers.wasticker.couple.ui.fragment.fragment_settings

import android.content.Intent
import android.view.View
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseFragment
import com.romanticstickers.love.stickers.wasticker.couple.base.CommonVM
import com.romanticstickers.love.stickers.wasticker.couple.extention.tap
import com.romanticstickers.love.stickers.wasticker.couple.rate.RatingDialog
import com.romanticstickers.love.stickers.wasticker.couple.rate.SharePrefUtils
import com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.language.LanguageSettingActivity
import com.romanticstickers.love.stickers.wasticker.couple.utils.DataProject
import com.romanticstickers.love.stickers.wasticker.couple.utils.SystemUtil
import com.romanticstickers.love.stickers.wasticker.couple.utils.policy
import com.romanticstickers.love.stickers.wasticker.couple.utils.shareApp
import com.romanticstickers.love.stickers.wasticker.couple.BuildConfig
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.FragmentSettingsBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class SettingsFragment : BaseFragment<CommonVM, FragmentSettingsBinding>() {

    override fun createViewModel(): Class<CommonVM> = CommonVM::class.java
    override fun getViewDataBinging(): FragmentSettingsBinding =
        FragmentSettingsBinding.inflate(layoutInflater)

    override fun initView() {
        binding.rowLanguage.tap {
            val intent = Intent(requireContext(), LanguageSettingActivity::class.java)
            intent.putExtra("screen", "SettingsFragment")
            startActivity(intent)
        }

        binding.rowRate.tap {
            RatingDialog(requireActivity()).apply {
                setOnDismissListener { checkRateVisibility() }
            }.show()
        }

        binding.rowShare.tap {
            requireActivity().shareApp()
        }

        binding.rowPrivacyPolicy.tap {
            requireActivity().policy()
        }

        binding.tvAppVersion.text = getString(R.string.version_plain, BuildConfig.VERSION_NAME)
    }

    override fun bindViewModel() {
    }

    override fun onResume() {
        super.onResume()
        binding.tvCurrentLanguage.text = getCurrentLanguage()
        checkRateVisibility()
    }

    private fun checkRateVisibility() {
        binding.rowRate.visibility =
            if (SharePrefUtils.isRated(requireContext())) View.GONE else View.VISIBLE
    }

    private fun getCurrentLanguage(): String {
        val currentIso = SystemUtil.getPreLanguage(requireContext())
        return DataProject.listLanguage().find { it.isoLanguage == currentIso }?.languageName
            ?: "English (US)"
    }
}
