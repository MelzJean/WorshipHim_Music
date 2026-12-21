package com.casipong.worshiphim.music.core.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.casipong.worshiphim.music.core.datastore.SettingsRepository
import com.casipong.worshiphim.music.core.domain.model.UserSettings
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class ActiveNetworkType {
    WIFI,
    CELLULAR,
    OFFLINE
}

data class ResolvedStream(
    val url: String,
    val qualityLabel: String,
    val networkType: ActiveNetworkType
)

class NetworkQualityResolver(
    context: Context,
    private val settingsRepository: SettingsRepository
) {
    companion object {
        const val SAMPLE_GOSPEL_STREAM_URL = "https://radio.gotright.net/radio/8000/radio.mp3"
    }

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _networkType = MutableStateFlow(readCurrentNetworkType())
    val networkType: StateFlow<ActiveNetworkType> = _networkType.asStateFlow()

    @Volatile
    private var latestSettings = UserSettings()

    init {
        scope.launch {
            settingsRepository.settingsFlow.collectLatest { latestSettings = it }
        }
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _networkType.value = readCurrentNetworkType()
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    _networkType.value = readCurrentNetworkType()
                }

                override fun onLost(network: Network) {
                    _networkType.value = readCurrentNetworkType()
                }
            })
        }
    }

    fun isOffline(): Boolean = _networkType.value == ActiveNetworkType.OFFLINE

    private fun readCurrentNetworkType(): ActiveNetworkType {
        val cm = connectivityManager ?: return ActiveNetworkType.OFFLINE
        val network = cm.activeNetwork ?: return ActiveNetworkType.OFFLINE
        val caps = cm.getNetworkCapabilities(network) ?: return ActiveNetworkType.OFFLINE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return ActiveNetworkType.OFFLINE
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        ) return ActiveNetworkType.WIFI
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return ActiveNetworkType.CELLULAR
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
            val underlyingCaps = runCatching {
                cm.allNetworks.asSequence()
                    .filter { it != network }
                    .mapNotNull { cm.getNetworkCapabilities(it) }
                    .filter { it.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && !it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) }
                    .toList()
            }.getOrDefault(emptyList())
            if (underlyingCaps.any { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) }) {
                return ActiveNetworkType.WIFI
            }
            if (underlyingCaps.any { it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) }) {
                return ActiveNetworkType.CELLULAR
            }
        }
        return if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
            ActiveNetworkType.WIFI
        } else {
            ActiveNetworkType.CELLULAR
        }
    }

    fun resolveStream(track: WorshipTrack, settings: UserSettings = latestSettings): ResolvedStream {
        val network = _networkType.value
        val preferLow = when (network) {
            ActiveNetworkType.WIFI -> settings.wifiQualityIndex >= 2
            ActiveNetworkType.CELLULAR -> settings.mobileQualityIndex == 0 || settings.autoAdjustWeakSignal
            ActiveNetworkType.OFFLINE -> false
        }
        val baseUrl = track.streamUrl.trim()
        val selectedUrl = when {
            preferLow && track.lowBitrateUrl.isNotBlank() -> track.lowBitrateUrl.trim()
            baseUrl.isNotBlank() -> baseUrl
            else -> ""
        }
        val qualityLabel = when {
            track.isLocal -> "Local • ${track.bitrateKbps} kbps"
            network == ActiveNetworkType.WIFI -> when (settings.wifiQualityIndex) {
                0 -> "Wi-Fi • Hi-Res"
                1 -> "Wi-Fi • 320 kbps"
                else -> "Wi-Fi • 160 kbps"
            }
            network == ActiveNetworkType.CELLULAR -> when (settings.mobileQualityIndex) {
                0 -> "Mobile • 96 kbps"
                1 -> "Mobile • 160 kbps"
                2 -> "Mobile • 320 kbps"
                else -> "Mobile • Lossless"
            }
            else -> "Offline"
        }
        return ResolvedStream(url = selectedUrl, qualityLabel = qualityLabel, networkType = network)
    }
}
