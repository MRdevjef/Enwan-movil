package com.example.core.location

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class GymCoordinates(
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int = 80
)

@Singleton
class GymLocationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): Result<GymCoordinates> = suspendCancellableCoroutine { cont ->
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    if (cont.isActive) {
                        cont.resume(
                            Result.success(
                                GymCoordinates(
                                    latitude = location.latitude,
                                    longitude = location.longitude,
                                    radiusMeters = 80
                                )
                            )
                        )
                    }
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            if (!cont.isActive) return@addOnSuccessListener
                            if (last != null) {
                                cont.resume(
                                    Result.success(
                                        GymCoordinates(
                                            latitude = last.latitude,
                                            longitude = last.longitude,
                                            radiusMeters = 80
                                        )
                                    )
                                )
                            } else {
                                cont.resume(
                                    Result.failure(
                                        IllegalStateException("GPS sin señal reciente. Activa ubicación o ingrésala manualmente.")
                                    )
                                )
                            }
                        }
                        .addOnFailureListener { err ->
                            if (cont.isActive) cont.resume(Result.failure(err))
                        }
                }
            }
            .addOnFailureListener { err ->
                if (cont.isActive) cont.resume(Result.failure(err))
            }
    }
}
