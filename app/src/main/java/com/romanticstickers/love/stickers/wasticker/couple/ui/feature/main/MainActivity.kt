package com.romanticstickers.love.stickers.wasticker.couple.ui.feature.main

import android.content.Intent
import android.view.View
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.romanticstickers.love.stickers.wasticker.couple.base.BaseActivity
import com.romanticstickers.love.stickers.wasticker.couple.custome_view.LoveGradientTextView
import com.romanticstickers.love.stickers.wasticker.couple.R
import com.romanticstickers.love.stickers.wasticker.couple.databinding.ActivityMainBinding
import com.romanticstickers.love.stickers.wasticker.couple.ads.AdsHelper
import com.romanticstickers.love.stickers.wasticker.couple.utils.Constants
import com.vifarmer.ads.lib.ads.collapse_banner_ads.CollapseBannerManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : BaseActivity<MainActivityVM, ActivityMainBinding>() {

    private lateinit var navController: NavController
    private var currentDestinationId: Int = R.id.illustrationFragment
    private var collapseBanner: CollapseBannerManager? = null

    override fun createViewModel(): Class<MainActivityVM> = MainActivityVM::class.java
    override fun getViewDataBinding(): ActivityMainBinding = ActivityMainBinding.inflate(layoutInflater)

    override fun initView() {
        // TEMP: home now opens the rope game instead of the old sticker UI.
        // Remove these lines (startActivity..return) to bring the sticker home back.
        startActivity(Intent(this, com.romanticstickers.love.stickers.wasticker.couple.ui.rope_game.GameActivity::class.java))
        finish()
        if (true) return

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.fragment_container) as NavHostFragment
        navController = navHostFragment.navController

        binding.tabIllustration.setOnClickListener { navigateToTab(R.id.illustrationFragment) }
        binding.tabPicture.setOnClickListener { navigateToTab(R.id.pictureFragment) }
        binding.tabFavorite.setOnClickListener { navigateToTab(R.id.favoriteFragment) }
        binding.tabSettings.setOnClickListener { navigateToTab(R.id.settingsFragment) }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val isTabChanged = currentDestinationId != destination.id
            currentDestinationId = destination.id
            if (isTabChanged) collapseBanner?.reloadAdNow()
            updateBottomNavSelection(destination.id)
        }

        updateBottomNavSelection(navController.currentDestination?.id ?: R.id.illustrationFragment)

        collapseBanner = AdsHelper.loadCollapseBanner(
            activity = this,
            lifecycleOwner = this,
            adsKey = Constants.AdsKey.collap_home,
            remoteKey = Constants.RemoteKeys.collap_home,
            frAds = binding.flAdBanner
        )
        binding.flAdBanner.visibility = if (collapseBanner != null) View.VISIBLE else View.GONE
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SELECT_HOME, false)) {
            navigateToTab(R.id.illustrationFragment)
        }
    }

    override fun bindViewModel() {
    }

    private fun navigateToTab(destinationId: Int) {
        if (currentDestinationId == destinationId) return
        val navOptions = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setRestoreState(true)
            .setPopUpTo(navController.graph.startDestinationId, inclusive = false, saveState = true)
            .build()
        navController.navigate(destinationId, null, navOptions)
    }

    private fun updateBottomNavSelection(destinationId: Int) {
        val fontSelected = ResourcesCompat.getFont(this, R.font.poppins_semi_bold)
        val fontUnselected = ResourcesCompat.getFont(this, R.font.poppins_regular)
        val colorSelected = ContextCompat.getColor(this, R.color.love_pink_start)
        val colorUnselected = ContextCompat.getColor(this, R.color.love_nav_unselected)

        fun applyTab(
            isSelected: Boolean,
            iconView: ImageView,
            labelView: LoveGradientTextView,
            onIcon: Int,
            offIcon: Int
        ) {
            iconView.setImageResource(if (isSelected) onIcon else offIcon)
            labelView.typeface = if (isSelected) fontSelected else fontUnselected
            labelView.setTextColor(if (isSelected) colorSelected else colorUnselected)
            labelView.gradientEnabled = isSelected
        }

        applyTab(
            destinationId == R.id.illustrationFragment,
            binding.ivNavIllustration,
            binding.tvNavIllustration,
            R.drawable.ic_nav_illustration_on,
            R.drawable.ic_nav_illustration_off
        )
        applyTab(
            destinationId == R.id.pictureFragment,
            binding.ivNavPicture,
            binding.tvNavPicture,
            R.drawable.ic_nav_picture_on,
            R.drawable.ic_nav_picture_off
        )
        applyTab(
            destinationId == R.id.favoriteFragment,
            binding.ivNavFavorite,
            binding.tvNavFavorite,
            R.drawable.ic_nav_favorite_on,
            R.drawable.ic_nav_favorite_off
        )
        applyTab(
            destinationId == R.id.settingsFragment,
            binding.ivNavSettings,
            binding.tvNavSettings,
            R.drawable.ic_nav_settings_on,
            R.drawable.ic_nav_settings_off
        )
    }

    companion object {
        const val EXTRA_SELECT_HOME = "extra_select_home"
    }
}
