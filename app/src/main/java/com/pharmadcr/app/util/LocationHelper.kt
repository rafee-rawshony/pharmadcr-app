package com.pharmadcr.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

// Holds a single GPS reading captured at the doctor's chamber
data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?
)

// Holds GPS coordinates together with reverse-geocoded area name and capture timestamp
data class CapturedLocationInfo(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val locationName: String,
    val timestamp: String,
    val isoTimestamp: String = LocationHelper.formatIsoTimestamp()
)

object LocationHelper {

    // Fetches high-accuracy coordinates via FusedLocationProviderClient; falls back to last known location.
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): GpsReading? {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()

        val location = try {
            fusedClient
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .await()
                ?: fusedClient.lastLocation.await()
        } catch (_: Exception) {
            null
        }

        return location?.let {
            GpsReading(
                latitude = it.latitude,
                longitude = it.longitude,
                accuracyMeters = if (it.hasAccuracy()) it.accuracy else null
            )
        }
    }

    // Combines FusedLocationProviderClient GPS fix, Android Geocoder area name, and formatted capture timestamp.
    suspend fun getCurrentLocationWithDetails(context: Context): CapturedLocationInfo? {
        val reading = getCurrentLocation(context) ?: return null
        val locationName = reverseGeocodeLocation(context, reading.latitude, reading.longitude)
        val nowMillis = System.currentTimeMillis()
        return CapturedLocationInfo(
            latitude = reading.latitude,
            longitude = reading.longitude,
            accuracyMeters = reading.accuracyMeters,
            locationName = locationName,
            timestamp = formatCaptureTimestamp(nowMillis),
            isoTimestamp = formatIsoTimestamp(nowMillis)
        )
    }

    // Reverse-geocodes (lat, lng) into a readable place name via Geocoder (API 33+ async & legacy sync), falling back to coordinates when offline.
    suspend fun reverseGeocodeLocation(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        val fallback = String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
        if (!Geocoder.isPresent()) return fallback

        val address = runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(5_000L) {
                    suspendCancellableCoroutine<Address?> { cont ->
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            }
                        )
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }
        }.getOrNull() ?: return fallback

        val parts = listOfNotNull(
            address.subLocality?.takeIf { it.isNotBlank() },
            address.locality?.takeIf { it.isNotBlank() },
            (address.subAdminArea ?: address.adminArea)?.takeIf { it.isNotBlank() }
        ).distinct()

        return parts.joinToString(", ").ifBlank {
            address.getAddressLine(0)?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    // Formats GPS capture time as dd-MM-yyyy, hh:mm a (e.g., 19-12-2026, 04:15 AM) for UI display.
    fun formatCaptureTimestamp(timeMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("dd-MM-yyyy, hh:mm a", Locale.US).format(Date(timeMillis))
    }

    // Formats capture time as ISO-8601 with local timezone offset for backend API date parsing.
    fun formatIsoTimestamp(timeMillis: Long = System.currentTimeMillis()): String {
        return OffsetDateTime.ofInstant(
            Instant.ofEpochMilli(timeMillis),
            ZoneId.systemDefault()
        ).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }

    // Calculates real-world distance in meters between MPO and chamber GPS pin
    fun calculateDistanceMeters(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double
    ): Double {
        val results = FloatArray(1)
        Location.distanceBetween(startLat, startLng, endLat, endLng, results)
        return results[0].toDouble()
    }
}
