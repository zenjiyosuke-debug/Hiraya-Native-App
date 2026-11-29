package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val city: String,
    val country: String
)

object LocationHelper {
    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(context: Context): Result<DetectedLocation> = withContext(Dispatchers.IO) {
        runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            var loc = runCatching { client.lastLocation.await() }.getOrNull()
            if (loc == null) {
                val cts = CancellationTokenSource()
                loc = runCatching {
                    client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                }.getOrNull()
            }
            if (loc == null) {
                return@runCatching DetectedLocation(city = "Metro Manila", country = "Philippines")
            }
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(loc.latitude, loc.longitude, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(loc.latitude, loc.longitude, 1).orEmpty()
            }
            val first = addresses.firstOrNull()
            val city = first?.locality
                ?: first?.subAdminArea
                ?: first?.adminArea
                ?: "Metro Manila"
            val country = first?.countryName ?: "Philippines"
            DetectedLocation(city = city, country = country)
        }
    }
}
