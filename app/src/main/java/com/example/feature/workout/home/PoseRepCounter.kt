package com.example.feature.workout.home

import com.example.domain.model.PoseJoint
import com.example.domain.model.PoseTrackingConfig
import com.example.domain.model.TrackingType
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

data class PosePoint2D(
    val x: Float,
    val y: Float,
    val inFrameLikelihood: Float
)

data class FramingCheckResult(
    val isAligned: Boolean,
    val visibleCoreJoints: Int,
    val totalCoreJoints: Int,
    val statusMessage: String
)

enum class RepPhase {
    WAITING_START,
    IN_BOTTOM_ZONE,
    HOLDING_TARGET
}

data class PoseFrameEvaluation(
    val repCount: Int,
    val activeHoldSeconds: Int,
    val currentAngleDeg: Float?,
    val phase: RepPhase,
    val didIncrementRep: Boolean,
    val isTargetReached: Boolean
)

/**
 * Geometría vectorial pura + máquina de estados con histéresis para ML Kit Pose Detection.
 * 100% local en dispositivo y completamente testeable en JVM sin dependencias Android.
 */
object PoseGeometryMath {

    private val coreFramingJoints = listOf(
        PoseJoint.LEFT_SHOULDER,
        PoseJoint.RIGHT_SHOULDER,
        PoseJoint.LEFT_HIP,
        PoseJoint.RIGHT_HIP,
        PoseJoint.LEFT_KNEE,
        PoseJoint.RIGHT_KNEE,
        PoseJoint.LEFT_ANKLE,
        PoseJoint.RIGHT_ANKLE
    )

    fun calculateAngleDegrees(
        a: PosePoint2D,
        b: PosePoint2D,
        c: PosePoint2D
    ): Float {
        val radians = atan2((c.y - b.y).toDouble(), (c.x - b.x).toDouble()) -
            atan2((a.y - b.y).toDouble(), (a.x - b.x).toDouble())
        var angle = abs(radians * 180.0 / PI).toFloat()
        if (angle > 180f) {
            angle = 360f - angle
        }
        return angle.coerceIn(0f, 180f)
    }

    fun evaluateFullBodyFraming(
        points: Map<PoseJoint, PosePoint2D>,
        likelihoodThreshold: Float = 0.75f
    ): FramingCheckResult {
        val visibleCore = coreFramingJoints.count { joint ->
            (points[joint]?.inFrameLikelihood ?: 0f) > likelihoodThreshold
        }
        val hasShoulders = ((points[PoseJoint.LEFT_SHOULDER]?.inFrameLikelihood ?: 0f) > likelihoodThreshold) ||
            ((points[PoseJoint.RIGHT_SHOULDER]?.inFrameLikelihood ?: 0f) > likelihoodThreshold)
        val hasHips = ((points[PoseJoint.LEFT_HIP]?.inFrameLikelihood ?: 0f) > likelihoodThreshold) ||
            ((points[PoseJoint.RIGHT_HIP]?.inFrameLikelihood ?: 0f) > likelihoodThreshold)
        val hasKnees = ((points[PoseJoint.LEFT_KNEE]?.inFrameLikelihood ?: 0f) > likelihoodThreshold) ||
            ((points[PoseJoint.RIGHT_KNEE]?.inFrameLikelihood ?: 0f) > likelihoodThreshold)
        val hasAnkles = ((points[PoseJoint.LEFT_ANKLE]?.inFrameLikelihood ?: 0f) > likelihoodThreshold) ||
            ((points[PoseJoint.RIGHT_ANKLE]?.inFrameLikelihood ?: 0f) > likelihoodThreshold)

        val allFourBandsVisible = hasShoulders && hasHips && hasKnees && hasAnkles && visibleCore >= 4
        val msg = when {
            allFourBandsVisible -> "Encuadre detectado: mantente estable"
            !hasShoulders -> "Aléjate un poco: falta ver tus hombros"
            !hasAnkles || !hasKnees -> "Ajusta la cámara para ver piernas y tobillos"
            else -> "Centra tu cuerpo dentro de la silueta Volt"
        }
        return FramingCheckResult(
            isAligned = allFourBandsVisible,
            visibleCoreJoints = visibleCore,
            totalCoreJoints = coreFramingJoints.size,
            statusMessage = msg
        )
    }

    fun extractPosePoints(pose: Pose): Map<PoseJoint, PosePoint2D> {
        val result = mutableMapOf<PoseJoint, PosePoint2D>()
        PoseJoint.entries.forEach { joint ->
            val landmarkId = toMlKitLandmark(joint)
            pose.getPoseLandmark(landmarkId)?.let { lm ->
                result[joint] = PosePoint2D(
                    x = lm.position.x,
                    y = lm.position.y,
                    inFrameLikelihood = lm.inFrameLikelihood
                )
            }
        }
        return result
    }

    private fun toMlKitLandmark(joint: PoseJoint): Int = when (joint) {
        PoseJoint.NOSE -> PoseLandmark.NOSE
        PoseJoint.LEFT_EAR -> PoseLandmark.LEFT_EAR
        PoseJoint.RIGHT_EAR -> PoseLandmark.RIGHT_EAR
        PoseJoint.LEFT_SHOULDER -> PoseLandmark.LEFT_SHOULDER
        PoseJoint.RIGHT_SHOULDER -> PoseLandmark.RIGHT_SHOULDER
        PoseJoint.LEFT_ELBOW -> PoseLandmark.LEFT_ELBOW
        PoseJoint.RIGHT_ELBOW -> PoseLandmark.RIGHT_ELBOW
        PoseJoint.LEFT_WRIST -> PoseLandmark.LEFT_WRIST
        PoseJoint.RIGHT_WRIST -> PoseLandmark.RIGHT_WRIST
        PoseJoint.LEFT_HIP -> PoseLandmark.LEFT_HIP
        PoseJoint.RIGHT_HIP -> PoseLandmark.RIGHT_HIP
        PoseJoint.LEFT_KNEE -> PoseLandmark.LEFT_KNEE
        PoseJoint.RIGHT_KNEE -> PoseLandmark.RIGHT_KNEE
        PoseJoint.LEFT_ANKLE -> PoseLandmark.LEFT_ANKLE
        PoseJoint.RIGHT_ANKLE -> PoseLandmark.RIGHT_ANKLE
    }
}

class PoseRepStateMachine(
    private val config: PoseTrackingConfig,
    private val trackingType: TrackingType,
    private val targetCount: Int,
    private val minLikelihood: Float = 0.65f
) {
    var repCount: Int = 0
        private set

    var phase: RepPhase = RepPhase.WAITING_START
        private set

    private var accumulatedHoldMillis: Long = 0L
    private var lastFrameTimestampMillis: Long? = null
    private var lastAngle: Float? = null

    fun processFrame(
        points: Map<PoseJoint, PosePoint2D>,
        timestampMillis: Long
    ): PoseFrameEvaluation {
        val pA = points[config.jointA]
        val pB = points[config.jointB]
        val pC = points[config.jointC]

        if (pA == null || pB == null || pC == null ||
            pA.inFrameLikelihood < minLikelihood ||
            pB.inFrameLikelihood < minLikelihood ||
            pC.inFrameLikelihood < minLikelihood
        ) {
            lastFrameTimestampMillis = timestampMillis
            return PoseFrameEvaluation(
                repCount = repCount,
                activeHoldSeconds = (accumulatedHoldMillis / 1000L).toInt(),
                currentAngleDeg = lastAngle,
                phase = phase,
                didIncrementRep = false,
                isTargetReached = isReached()
            )
        }

        val angle = PoseGeometryMath.calculateAngleDegrees(pA, pB, pC)
        lastAngle = angle

        if (trackingType == TrackingType.DURATION_SEC) {
            val minValid = minOf(config.downAngle, config.upAngle).toFloat() - 22f
            val maxValid = maxOf(config.downAngle, config.upAngle).toFloat() + 22f
            val inHoldZone = angle in minValid..maxValid
            val prevTs = lastFrameTimestampMillis
            if (inHoldZone && prevTs != null && timestampMillis > prevTs) {
                val delta = (timestampMillis - prevTs).coerceAtMost(500L)
                accumulatedHoldMillis += delta
                phase = RepPhase.HOLDING_TARGET
            } else {
                phase = RepPhase.WAITING_START
            }
            lastFrameTimestampMillis = timestampMillis
            return PoseFrameEvaluation(
                repCount = repCount,
                activeHoldSeconds = (accumulatedHoldMillis / 1000L).toInt(),
                currentAngleDeg = angle,
                phase = phase,
                didIncrementRep = false,
                isTargetReached = isReached()
            )
        }

        // Modo REPETICIONES con histéresis para evitar rebotes
        val span = abs(config.upAngle - config.downAngle).coerceAtLeast(15)
        val hysteresis = (span * 0.16f).coerceIn(5f, 14f)
        val flexionPattern = config.downAngle < config.upAngle

        var incremented = false
        if (flexionPattern) {
            val downTrigger = config.downAngle.toFloat() + hysteresis
            val upTrigger = config.upAngle.toFloat() - hysteresis
            when (phase) {
                RepPhase.WAITING_START -> {
                    if (angle <= downTrigger) {
                        phase = RepPhase.IN_BOTTOM_ZONE
                    }
                }
                RepPhase.IN_BOTTOM_ZONE -> {
                    if (angle >= upTrigger) {
                        repCount += 1
                        phase = RepPhase.WAITING_START
                        incremented = true
                    }
                }
                RepPhase.HOLDING_TARGET -> phase = RepPhase.WAITING_START
            }
        } else {
            // Ejercicios de extensión o elevación donde downAngle > upAngle (ej. hip bridge / raise)
            val peakTrigger = config.upAngle.toFloat() + hysteresis
            val restTrigger = config.downAngle.toFloat() - hysteresis
            when (phase) {
                RepPhase.WAITING_START -> {
                    if (angle <= peakTrigger) {
                        phase = RepPhase.IN_BOTTOM_ZONE
                    }
                }
                RepPhase.IN_BOTTOM_ZONE -> {
                    if (angle >= restTrigger) {
                        repCount += 1
                        phase = RepPhase.WAITING_START
                        incremented = true
                    }
                }
                RepPhase.HOLDING_TARGET -> phase = RepPhase.WAITING_START
            }
        }

        lastFrameTimestampMillis = timestampMillis
        return PoseFrameEvaluation(
            repCount = repCount,
            activeHoldSeconds = (accumulatedHoldMillis / 1000L).toInt(),
            currentAngleDeg = angle,
            phase = phase,
            didIncrementRep = incremented,
            isTargetReached = isReached()
        )
    }

    private fun isReached(): Boolean {
        return when (trackingType) {
            TrackingType.REPS -> repCount >= targetCount
            TrackingType.DURATION_SEC -> (accumulatedHoldMillis / 1000L) >= targetCount
        }
    }
}
