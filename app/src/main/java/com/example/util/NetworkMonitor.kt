package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {
  private val connectivityManager =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  private val callback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      _isOnline.value = checkCurrentlyOnline()
    }

    override fun onLost(network: Network) {
      _isOnline.value = checkCurrentlyOnline()
    }

    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
      _isOnline.value = checkCurrentlyOnline()
    }
  }

  init {
    try {
      connectivityManager?.registerDefaultNetworkCallback(callback)
    } catch (_: Exception) {
      // Fallback safely if network callback registration isn't supported in test environment
    }
  }

  private fun checkCurrentlyOnline(): Boolean {
    val cm = connectivityManager ?: return false
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  fun unregister() {
    try {
      connectivityManager?.unregisterNetworkCallback(callback)
    } catch (_: Exception) {
    }
  }
}
