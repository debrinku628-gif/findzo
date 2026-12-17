package com.example.data.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

data class AreaPreset(
    val label: String,
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {
    val areaPresets: List<AreaPreset> = listOf(
        AreaPreset("Central Market Area", 22.5726, 88.3639),
        AreaPreset("Salt Lake Sector V", 22.5735, 88.4331),
        AreaPreset("Park Street & Camac", 22.5519, 88.3532),
        AreaPreset("Gariahat & Ballygunge", 22.5190, 88.3653),
        AreaPreset("Indiranagar High Street", 12.9784, 77.6408),
        AreaPreset("Connaught Place", 28.6315, 77.2167)
    )

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): AreaPreset? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val tokenSource = CancellationTokenSource()
            val location = client.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).await() ?: client.lastLocation.await() ?: return null

            val label = reverseGeocodeLabel(context, location.latitude, location.longitude)
                ?: "Current GPS (${String.format(Locale.US, "%.3f, %.3f", location.latitude, location.longitude)})"
            AreaPreset(label, location.latitude, location.longitude)
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeLabel(
        context: Context,
        lat: Double,
        lon: Double
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull() ?: return@withContext null
            listOfNotNull(addr.subLocality, addr.locality)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { addr.featureName }
        } catch (_: Exception) {
            null
        }
    }
}
