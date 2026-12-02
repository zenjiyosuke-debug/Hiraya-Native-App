package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val city: String,
    val country: String,
    val countryCode: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

enum class LocationErrorKind {
    PERMISSION_DENIED,
    SERVICES_DISABLED,
    UNAVAILABLE
}

class LocationDetectionException(
    val kind: LocationErrorKind,
    message: String
) : IllegalStateException(message)

object LocationHelper {
    fun isLocationServicesEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(
        context: Context,
        preferCachedFirst: Boolean = false
    ): Result<DetectedLocation> = withContext(Dispatchers.IO) {
        if (!PermissionUtils.hasLocationPermission(context)) {
            return@withContext Result.failure(
                LocationDetectionException(
                    LocationErrorKind.PERMISSION_DENIED,
                    "Location permission is required for accurate Nearby & Explore matching."
                )
            )
        }
        if (!isLocationServicesEnabled(context)) {
            return@withContext Result.failure(
                LocationDetectionException(
                    LocationErrorKind.SERVICES_DISABLED,
                    "Device Location/GPS is turned off. Enable Location in Android Settings."
                )
            )
        }

        val client = LocationServices.getFusedLocationProviderClient(context)

        var loc: Location? = if (preferCachedFirst) {
            runCatching { withTimeoutOrNull(1_500L) { client.lastLocation.await() } }.getOrNull()
                ?: readSystemLastKnownLocation(context)
        } else {
            null
        }
        if (loc == null) {
            // Prefer fresh high-accuracy fix when user explicitly taps detect or no cached fix exists.
            loc = fetchFreshFusedLocation(client, Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
        }
        if (loc == null) {
            loc = fetchFreshFusedLocation(client, Priority.PRIORITY_BALANCED_POWER_ACCURACY, 3_500L)
        }
        if (loc == null && !preferCachedFirst) {
            loc = runCatching { withTimeoutOrNull(1_800L) { client.lastLocation.await() } }.getOrNull()
        }
        if (loc == null && !preferCachedFirst) {
            loc = readSystemLastKnownLocation(context)
        }

        if (loc == null) {
            return@withContext Result.failure(
                LocationDetectionException(
                    LocationErrorKind.UNAVAILABLE,
                    "Unable to get a GPS fix right now. Move near a window or pick your city below."
                )
            )
        }

        val address = reverseGeocode(context, loc.latitude, loc.longitude)
        val countryCode = address?.countryCode?.trim()?.uppercase(Locale.ROOT).orEmpty()
        val rawCountry = address?.countryName?.trim().orEmpty().ifBlank {
            if (countryCode.isNotBlank()) {
                Locale("", countryCode).getDisplayCountry(Locale.ENGLISH).trim()
            } else {
                ""
            }
        }
        val city = normalizeCityName(address, rawCountry)

        if (city.isBlank() && rawCountry.isBlank()) {
            return@withContext Result.failure(
                LocationDetectionException(
                    LocationErrorKind.UNAVAILABLE,
                    "GPS coordinates acquired, but city lookup failed. Please retry or choose manually."
                )
            )
        }

        Result.success(
            DetectedLocation(
                city = city.ifBlank { rawCountry },
                country = rawCountry.ifBlank { "Philippines" },
                countryCode = countryCode,
                latitude = loc.latitude,
                longitude = loc.longitude
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFreshFusedLocation(
        client: com.google.android.gms.location.FusedLocationProviderClient,
        priority: Int,
        timeoutMs: Long
    ): Location? {
        val cts = CancellationTokenSource()
        return try {
            withTimeoutOrNull(timeoutMs) {
                client.getCurrentLocation(priority, cts.token).await()
            }
        } catch (_: Exception) {
            null
        } finally {
            cts.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    private fun readSystemLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocode(context: Context, lat: Double, lon: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.ENGLISH)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
        }.getOrNull()
    }

    private fun normalizeCityName(address: Address?, country: String): String {
        if (address == null) return ""
        val rawCandidate = listOfNotNull(
            address.locality,
            address.subAdminArea,
            address.adminArea
        ).map { it.trim() }.firstOrNull { it.isNotBlank() }.orEmpty()

        val cleaned = rawCandidate
            .removePrefix("City of ")
            .removePrefix("Municipality of ")
            .trim()

        return when {
            cleaned.equals("National Capital Region", ignoreCase = true) -> "Metro Manila"
            cleaned.equals("NCR", ignoreCase = true) -> "Metro Manila"
            cleaned.isBlank() -> country
            else -> cleaned
        }
    }
}
