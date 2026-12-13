package com.pharmadcr.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

// Holds a single GPS reading captured at the doctor's chamber
data class GpsReading(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?
)

object LocationHelper {

    // Fetches current high-accuracy GPS coordinates; falls back to last known location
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
