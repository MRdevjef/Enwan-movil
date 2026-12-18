package com.example.feature.workout.gym

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.core.location.GymLocationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GymLocationVerificationStatus(
    val isConfigured: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isInsideGeofence: Boolean = false,
    val distanceMeters: Int? = null,
    val radiusMeters: Int = 90,
    val gpsVerified: Boolean = false,
    val statusText: String = "Ubicación del gimnasio sin configurar (1.0x ⚡)"
)

@Singleton
class GymLocationVerifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gymLocationHelper: GymLocationHelper
) {
    fun hasForegroundLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    suspend fun verifyAtGym(
        gymLatitude: Double?,
        gymLongitude: Double?,
        configuredRadiusMeters: Int
    ): GymLocationVerificationStatus {
        val effectiveRadius = configuredRadiusMeters.coerceIn(80, 100)
        if (gymLatitude == null || gymLongitude == null) {
            return GymLocationVerificationStatus(
                isConfigured = false,
                hasLocationPermission = hasForegroundLocationPermission(),
                radiusMeters = effectiveRadius,
                statusText = "Sin ubicación de gimnasio guardada · 1.0x ⚡"
            )
        }

        if (!hasForegroundLocationPermission()) {
            return GymLocationVerificationStatus(
                isConfigured = true,
                hasLocationPermission = false,
                radiusMeters = effectiveRadius,
                statusText = "Activa ubicación para bono GPS 1.5x ⚡"
            )
        }

        val locResult = gymLocationHelper.fetchCurrentLocation()
        val current = locResult.getOrNull()
            ?: return GymLocationVerificationStatus(
                isConfigured = true,
                hasLocationPermission = true,
                radiusMeters = effectiveRadius,
                statusText = "Esperando señal GPS del gimnasio..."
            )

        val distance = distanceMetersBetween(
            lat1 = current.latitude,
            lon1 = current.longitude,
            lat2 = gymLatitude,
            lon2 = gymLongitude
        )
        val roundedMeters = distance.toInt()
        val inside = isWithinGymRadius(distance, effectiveRadius)

        return GymLocationVerificationStatus(
            isConfigured = true,
            hasLocationPermission = true,
            isInsideGeofence = inside,
            distanceMeters = roundedMeters,
            radiusMeters = effectiveRadius,
            gpsVerified = inside,
            statusText = if (inside) {
                "En tu gimnasio (${roundedMeters}m) · Bono 1.5x ⚡ activo"
            } else {
                "A ${roundedMeters}m de tu gimnasio (máx ${effectiveRadius}m)"
            }
        )
    }

    companion object {
        private const val EARTH_RADIUS_METERS = 6_371_000.0

        fun distanceMetersBetween(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return EARTH_RADIUS_METERS * c
        }

        fun isWithinGymRadius(distanceMeters: Double, radiusMeters: Int = 90): Boolean {
            return distanceMeters <= radiusMeters.coerceIn(80, 100).toDouble()
        }
    }
}
