package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

enum class NetworkKind {
    WIFI,
    CELLULAR,
    ETHERNET,
    OFFLINE
}

data class NetworkSignalInfo(
    val kind: NetworkKind = NetworkKind.OFFLINE,
    val networkLabel: String = "Offline",
    val bars: Int = 0, // 0..4
    val statusLabel: String = "Offline",
    val detailLabel: String = "No active connection"
) {
    val isOffline: Boolean
        get() = kind == NetworkKind.OFFLINE || bars <= 0

    /** Weak 1-bar or completely offline connection where requests/streams are likely to stall. */
    val isUnstable: Boolean
        get() = isOffline || bars <= 1

    /** Good or excellent connection (3–4 bars) where cached/fast pages should render seamlessly. */
    val isFastAndStable: Boolean
        get() = !isOffline && bars >= 3

    /**
     * Real-latency grace window before showing a blurred loading veil for in-flight network work:
     * - Offline / weak (0–1 bar): 0 ms (blur immediately while waiting)
     * - Fair (2 bars): 140 ms (skips flicker on fast responses, blurs quickly on slow ones)
     * - Good / Excellent (3–4 bars): 260 ms (fast internet flows continuously with zero loading flash)
     */
    val loadingOverlayGraceMs: Long
        get() = when {
            isUnstable -> 0L
            bars == 2 -> 140L
            else -> 260L
        }
}

object NetworkLoadingPolicy {
    fun graceDelayMs(signalInfo: NetworkSignalInfo): Long = signalInfo.loadingOverlayGraceMs

    fun shouldShowBlurredLoading(
        isPendingNetworkWork: Boolean,
        hasLocalContentReady: Boolean,
        isLocalOrOfflinePreview: Boolean,
        signalInfo: NetworkSignalInfo,
        graceWindowElapsed: Boolean
    ): Boolean {
        if (isLocalOrOfflinePreview) return false
        if (!isPendingNetworkWork || hasLocalContentReady) return false
        return signalInfo.isUnstable || graceWindowElapsed
    }

    fun loadingStatusLabel(
        signalInfo: NetworkSignalInfo,
        isReconnecting: Boolean = false
    ): String = when {
        signalInfo.isOffline -> "No internet · Reconnecting..."
        isReconnecting -> "Unstable connection · Reconnecting..."
        signalInfo.isUnstable -> "Weak connection · Loading..."
        else -> "Loading..."
    }
}

@Suppress("DEPRECATION")
fun readNetworkSignalInfo(context: Context): NetworkSignalInfo {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return NetworkSignalInfo()
    val activeNetwork = cm.activeNetwork ?: return NetworkSignalInfo()
    val caps = cm.getNetworkCapabilities(activeNetwork) ?: return NetworkSignalInfo()

    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    if (!hasInternet) return NetworkSignalInfo()

    val kind = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.CELLULAR
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
        else -> NetworkKind.CELLULAR
    }

    val downKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0)
    var signalDbm: Int? = null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val strength = caps.signalStrength
        if (strength != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
            signalDbm = strength
        }
    }

    if (kind == NetworkKind.WIFI && signalDbm == null) {
        signalDbm = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val rssi = wm?.connectionInfo?.rssi ?: -127
            if (rssi in -120..-1) rssi else null
        }.getOrNull()
    }

    val bars = when {
        kind == NetworkKind.ETHERNET -> 4
        signalDbm != null && kind == NetworkKind.WIFI -> when {
            signalDbm >= -55 -> 4
            signalDbm >= -67 -> 3
            signalDbm >= -78 -> 2
            else -> 1
        }
        signalDbm != null -> when {
            signalDbm >= -85 -> 4
            signalDbm >= -95 -> 3
            signalDbm >= -105 -> 2
            else -> 1
        }
        downKbps >= 25_000 -> 4
        downKbps >= 8_000 -> 3
        downKbps >= 1_500 -> 2
        downKbps > 0 -> 1
        else -> 3
    }

    val networkLabel = when (kind) {
        NetworkKind.WIFI -> "Wi-Fi"
        NetworkKind.CELLULAR -> "Mobile Data"
        NetworkKind.ETHERNET -> "Ethernet"
        NetworkKind.OFFLINE -> "Offline"
    }

    val statusLabel = when (bars) {
        4 -> "Excellent"
        3 -> "Good"
        2 -> "Fair"
        1 -> "Weak"
        else -> "Offline"
    }

    val detailParts = buildList {
        add("$bars/4 bars")
        if (signalDbm != null) {
            add("$signalDbm dBm")
        } else if (downKbps > 0) {
            val mbps = downKbps / 1000
            add(if (mbps > 0) "~$mbps Mbps" else "$downKbps Kbps")
        }
    }

    return NetworkSignalInfo(
        kind = kind,
        networkLabel = networkLabel,
        bars = bars,
        statusLabel = statusLabel,
        detailLabel = detailParts.joinToString(" · ")
    )
}

@Composable
fun rememberNetworkSignalInfo(): NetworkSignalInfo {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    var info by remember(appContext) { mutableStateOf(readNetworkSignalInfo(appContext)) }

    DisposableEffect(appContext) {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                info = readNetworkSignalInfo(appContext)
            }

            override fun onLost(network: Network) {
                info = readNetworkSignalInfo(appContext)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                info = readNetworkSignalInfo(appContext)
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { cm?.unregisterNetworkCallback(callback) }
        }
    }

    // API 29+ reports link bandwidth & signalStrength via NetworkCallback.onCapabilitiesChanged;
    // only legacy pre-Q devices lack signal callbacks for Wi-Fi RSSI changes.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        LaunchedEffect(appContext, info.kind) {
            if (info.kind == NetworkKind.WIFI) {
                while (true) {
                    delay(10_000L)
                    info = readNetworkSignalInfo(appContext)
                }
            }
        }
    }

    return info
}

/**
 * Computes whether a screen/media surface should currently display a blurred loading veil based
 * strictly on real pending network state and connection quality. Fast & stable connections skip
 * the veil completely when data arrives before [NetworkLoadingPolicy.graceDelayMs].
 */
@Composable
fun rememberDebouncedBlurredLoading(
    isPendingNetworkWork: Boolean,
    hasLocalContentReady: Boolean,
    signalInfo: NetworkSignalInfo,
    isLocalOrOfflinePreview: Boolean = false,
    key: Any? = Unit
): Boolean {
    var graceElapsed by remember(key) { mutableStateOf(false) }

    LaunchedEffect(key, isPendingNetworkWork, hasLocalContentReady, isLocalOrOfflinePreview, signalInfo.loadingOverlayGraceMs) {
        if (isLocalOrOfflinePreview || !isPendingNetworkWork || hasLocalContentReady) {
            graceElapsed = false
            return@LaunchedEffect
        }
        val graceMs = NetworkLoadingPolicy.graceDelayMs(signalInfo)
        if (graceMs <= 0L) {
            graceElapsed = true
        } else {
            graceElapsed = false
            delay(graceMs)
            graceElapsed = true
        }
    }

    return NetworkLoadingPolicy.shouldShowBlurredLoading(
        isPendingNetworkWork = isPendingNetworkWork,
        hasLocalContentReady = hasLocalContentReady,
        isLocalOrOfflinePreview = isLocalOrOfflinePreview,
        signalInfo = signalInfo,
        graceWindowElapsed = graceElapsed
    )
}

