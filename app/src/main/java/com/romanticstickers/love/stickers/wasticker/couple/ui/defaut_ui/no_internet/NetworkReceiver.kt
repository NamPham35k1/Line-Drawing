package com.romanticstickers.love.stickers.wasticker.couple.ui.defaut_ui.no_internet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

class NetworkReceiver(private val onNetworkChange: (Boolean) -> Unit) : BroadcastReceiver() {
    override fun onReceive(p0: Context?, p1: Intent?) {
        onNetworkChange.invoke(haveNetworkConnection(p0))
    }

    // Use NetworkCapabilities (covers wifi, mobile, ethernet, vpn...) instead of the
    // deprecated allNetworkInfo, which gave false "offline" results and popped NoInternet.
    private fun haveNetworkConnection(context: Context?): Boolean {
        val cm = context?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        return try {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            true
        }
    }
}
