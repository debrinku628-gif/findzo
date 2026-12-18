package com.example.data.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class AreaPreset(
    val label: String,
    val latitude: Double,
    val longitude: Double
)

sealed class GpsFetchResult {
    data class Success(val preset: AreaPreset) : GpsFetchResult()
    data object PermissionDenied : GpsFetchResult()
    data object LocationServicesDisabled : GpsFetchResult()
    data class Error(val message: String) : GpsFetchResult()
}

object LocationHelper {
    val areaPresets: List<AreaPreset> = listOf(
        AreaPreset("Central Market Area", 22.5726, 88.3639),
        AreaPreset("Salt Lake Sector V", 22.5735, 88.4331),
        AreaPreset("Park Street & Camac", 22.5519, 88.3532),
        AreaPreset("Gariahat & Ballygunge", 22.5190, 88.3653),
        AreaPreset("Indiranagar High Street", 12.9784, 77.6408),
        AreaPreset("Connaught Place", 28.6315, 77.2167)
    )

    fun hasLocationPermission(context: Context): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    suspend fun checkLocationSettingsResolution(context: Context): IntentSenderRequest? {
        return try {
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                5_000L
            ).build()
            val settingsRequest = LocationSettingsRequest.Builder()
                .addLocationRequest(locationRequest)
                .setAlwaysShow(true)
                .build()
            LocationServices.getSettingsClient(context)
                .checkLocationSettings(settingsRequest)
                .await()
            null
        } catch (e: ResolvableApiException) {
            IntentSenderRequest.Builder(e.resolution).build()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchCurrentLocation(context: Context): AreaPreset? {
        return (fetchCurrentLocationResult(context) as? GpsFetchResult.Success)?.preset
    }

    /**
     * Fast, parallel GPS resolver:
     * 1. Races Fused High-Accuracy getCurrentLocation, active single LocationCallback, and Android LocationManager in parallel (max 6s total).
     * 2. Immediately falls back to Fused lastLocation / LocationManager lastKnownLocation if fresh satellites are slow indoors.
     * 3. Reverse geocodes cleanly within 3s so the user always sees their current neighborhood/city name promptly.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocationResult(context: Context): GpsFetchResult {
        if (!hasLocationPermission(context)) {
            return GpsFetchResult.PermissionDenied
        }
        if (!isLocationEnabled(context)) {
            return GpsFetchResult.LocationServicesDisabled
        }

        val appContext = context.applicationContext

        // Race fresh GPS providers in parallel for fast response (~1-3s typical, 6s cap)
        val freshLocation: Location? = raceFreshLocationProviders(appContext, 6_000L)
        val resolvedLocation = freshLocation
            ?: requestFusedLastLocation(appContext)
            ?: requestPlatformLastKnownLocation(appContext)

        if (resolvedLocation == null) {
            return GpsFetchResult.Error(
                "Couldn't lock onto a GPS signal right now. Make sure Location Accuracy is on or step near a window and tap Refresh."
            )
        }

        val label = reverseGeocodeLabel(appContext, resolvedLocation.latitude, resolvedLocation.longitude)
            ?: "Current Location (${String.format(Locale.US, "%.4f, %.4f", resolvedLocation.latitude, resolvedLocation.longitude)})"

        return GpsFetchResult.Success(
            AreaPreset(
                label = label,
                latitude = resolvedLocation.latitude,
                longitude = resolvedLocation.longitude
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun raceFreshLocationProviders(
        context: Context,
        totalTimeoutMs: Long
    ): Location? = withTimeoutOrNull(totalTimeoutMs) {
        coroutineScope {
            val channel = Channel<Location>(Channel.UNLIMITED)
            val jobs = listOf(
                launch {
                    requestFusedCurrentLocation(context, Priority.PRIORITY_HIGH_ACCURACY, totalTimeoutMs - 500L)
                        ?.let { channel.trySend(it) }
                },
                launch {
                    requestActiveFusedSingleUpdate(context, totalTimeoutMs - 500L)
                        ?.let { channel.trySend(it) }
                },
                launch {
                    requestPlatformLocationManagerCurrent(context, totalTimeoutMs - 500L)
                        ?.let { channel.trySend(it) }
                }
            )
            // If all three finish without emitting, close channel so receiveCatching returns null immediately
            launch {
                jobs.forEach { it.join() }
                channel.close()
            }
            val winner = channel.receiveCatching().getOrNull()
            jobs.forEach { it.cancel() }
            channel.close()
            winner
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFusedCurrentLocation(
        context: Context,
        priority: Int,
        timeoutMs: Long
    ): Location? {
        val tokenSource = CancellationTokenSource()
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val request = CurrentLocationRequest.Builder()
                .setPriority(priority)
                .setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
                .setDurationMillis(timeoutMs.coerceAtLeast(1_500L))
                .setMaxUpdateAgeMillis(60_000L)
                .build()
            withTimeoutOrNull(timeoutMs) {
                client.getCurrentLocation(request, tokenSource.token).await()
            }?.takeIf { isValidCoordinate(it) }
        } catch (_: Exception) {
            null
        } finally {
            tokenSource.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestActiveFusedSingleUpdate(
        context: Context,
        timeoutMs: Long
    ): Location? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
                .setMinUpdateIntervalMillis(500L)
                .setMaxUpdates(1)
                .setDurationMillis(timeoutMs.coerceAtLeast(1_500L))
                .build()

            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val callback = object : LocationCallback() {
                        override fun onLocationResult(result: LocationResult) {
                            client.removeLocationUpdates(this)
                            val loc = result.lastLocation ?: result.locations.lastOrNull()
                            if (cont.isActive) {
                                cont.resume(loc)
                            }
                        }
                    }
                    client.requestLocationUpdates(request, callback, Looper.getMainLooper())
                        .addOnFailureListener {
                            client.removeLocationUpdates(callback)
                            if (cont.isActive) cont.resume(null)
                        }
                    cont.invokeOnCancellation {
                        client.removeLocationUpdates(callback)
                    }
                }
            }?.takeIf { isValidCoordinate(it) }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFusedLastLocation(context: Context): Location? {
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            withTimeoutOrNull(1_500L) {
                client.lastLocation.await()
            }?.takeIf { isValidCoordinate(it) }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestPlatformLocationManagerCurrent(
        context: Context,
        timeoutMs: Long
    ): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }.filter { provider ->
            try {
                manager.isProviderEnabled(provider)
            } catch (_: Exception) {
                false
            }
        }

        val perProviderTimeout = (timeoutMs / candidateProviders.size.coerceAtLeast(1)).coerceAtLeast(2_000L)
        for (provider in candidateProviders) {
            val signal = CancellationSignal()
            val location = try {
                withTimeoutOrNull(perProviderTimeout) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        cont.invokeOnCancellation { signal.cancel() }
                        LocationManagerCompat.getCurrentLocation(
                            manager,
                            provider,
                            signal,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }
                }
            } catch (_: Exception) {
                null
            } finally {
                signal.cancel()
            }
            if (location != null && isValidCoordinate(location)) {
                return location
            }
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun requestPlatformLastKnownLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        return providers.mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: Exception) {
                null
            }
        }.filter { isValidCoordinate(it) }
            .maxByOrNull { it.time }
    }

    private fun isValidCoordinate(location: Location): Boolean {
        val lat = location.latitude
        val lon = location.longitude
        if (lat.isNaN() || lon.isNaN()) return false
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return false
        return !(lat == 0.0 && lon == 0.0)
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeLabel(
        context: Context,
        lat: Double,
        lon: Double
    ): String? = withTimeoutOrNull(3_000L) {
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) return@withContext null
                val geocoder = Geocoder(context, Locale.getDefault())
                val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                } else {
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
                address?.let { formatAddressLabel(it) }
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun formatAddressLabel(addr: Address): String? {
        val primary = listOfNotNull(addr.subLocality, addr.locality)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
        if (primary.isNotEmpty()) return primary.take(80)

        val secondary = listOfNotNull(addr.subAdminArea, addr.adminArea)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
        if (secondary.isNotEmpty()) return secondary.take(80)

        val line = addr.getAddressLine(0)?.trim()
        if (!line.isNullOrEmpty()) return line.take(80)

        return addr.featureName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
    }
}
