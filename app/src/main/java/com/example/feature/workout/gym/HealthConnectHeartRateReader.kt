package com.example.feature.workout.gym

import android.content.Context
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class HeartRateVerificationResult(
    val isSupportedOnDevice: Boolean = false,
    val hasPermission: Boolean = false,
    val averageBpm: Int? = null,
    val sampleCount: Int = 0,
    val heartRateVerified: Boolean = false,
    val statusText: String = "Pulso Health Connect opcional (2.0x ⚡)"
)

@Singleton
class HealthConnectHeartRateReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun getRequiredPermissions(): Set<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setOf(HealthPermission.getReadPermission(HeartRateRecord::class))
        } else {
            emptySet()
        }
    }

    fun isAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)
    }

    suspend fun hasHeartRatePermission(): Boolean {
        if (!isAvailable() || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(getRequiredPermissions())
        }.getOrDefault(false)
    }

    suspend fun verifyWorkoutHeartRate(
        windowStartMillis: Long,
        windowEndMillis: Long
    ): HeartRateVerificationResult {
        if (!isAvailable() || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HeartRateVerificationResult(
                isSupportedOnDevice = false,
                statusText = "Health Connect no disponible en este dispositivo"
            )
        }

        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            val required = getRequiredPermissions()
            if (!granted.containsAll(required)) {
                return HeartRateVerificationResult(
                    isSupportedOnDevice = true,
                    hasPermission = false,
                    statusText = "Conecta Health Connect para bono de pulso 2.0x ⚡"
                )
            }

            val safeStart = Instant.ofEpochMilli(windowStartMillis.coerceAtMost(windowEndMillis - 10_000L))
            val safeEnd = Instant.ofEpochMilli(windowEndMillis)
            val request = ReadRecordsRequest(
                recordType = HeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(safeStart, safeEnd)
            )
            val response = client.readRecords(request)
            val samples = response.records.flatMap { it.samples }.map { it.beatsPerMinute }

            if (samples.isEmpty()) {
                return HeartRateVerificationResult(
                    isSupportedOnDevice = true,
                    hasPermission = true,
                    sampleCount = 0,
                    statusText = "Sin lecturas de pulso aún en esta ventana"
                )
            }

            val avgBpm = samples.average().roundToInt()
            val verified = isActiveTrainingHeartRate(avgBpm)
            HeartRateVerificationResult(
                isSupportedOnDevice = true,
                hasPermission = true,
                averageBpm = avgBpm,
                sampleCount = samples.size,
                heartRateVerified = verified,
                statusText = if (verified) {
                    "Pulso activo: $avgBpm bpm · Bono 2.0x ⚡ desbloqueado"
                } else {
                    "Pulso promedio: $avgBpm bpm (zona activa > ${MIN_ACTIVE_HEART_RATE_BPM} bpm)"
                }
            )
        }.getOrElse {
            HeartRateVerificationResult(
                isSupportedOnDevice = false,
                statusText = "Health Connect sin acceso activo"
            )
        }
    }

    companion object {
        const val MIN_ACTIVE_HEART_RATE_BPM = 105

        fun isActiveTrainingHeartRate(averageBpm: Int?): Boolean {
            return averageBpm != null && averageBpm > MIN_ACTIVE_HEART_RATE_BPM
        }
    }
}
