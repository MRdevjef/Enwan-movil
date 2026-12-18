package com.example.domain.gamification

import com.example.domain.model.TrainingEnvironment
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

enum class VerificationTier(
    val multiplier: Double,
    val labelEs: String,
    val shortBadge: String
) {
    MANUAL_TIMER(
        multiplier = 1.0,
        labelEs = "Registro manual con cronómetro (1.0x)",
        shortBadge = "Manual 1.0x"
    ),
    GYM_GPS(
        multiplier = 1.5,
        labelEs = "Gimnasio verificado con GPS + tiempos fisiológicos (1.5x)",
        shortBadge = "GPS 1.5x"
    ),
    CAMERA_OR_HEART_RATE(
        multiplier = 2.0,
        labelEs = "Verificación biométrica / ML Kit Pose (2.0x)",
        shortBadge = "Verificado 2.0x"
    )
}

enum class PercanceReason(
    val key: String,
    val labelEs: String,
    val supportiveMessageEs: String
) {
    ENFERMEDAD(
        key = "ENFERMEDAD",
        labelEs = "Enfermedad",
        supportiveMessageEs = "Descansa y recupérate al 100%. Tu racha queda congelada 24 horas."
    ),
    DESCANSO_MEDICO(
        key = "DESCANSO_MEDICO",
        labelEs = "Descanso médico",
        supportiveMessageEs = "La salud siempre manda. Escudo activado por 24 horas."
    ),
    IMPREVISTO(
        key = "IMPREVISTO",
        labelEs = "Imprevisto",
        supportiveMessageEs = "La vida pasa. Tu racha sigue intacta y mañana volvemos con todo."
    );

    companion object {
        fun fromKey(raw: String?): PercanceReason =
            entries.firstOrNull { it.key == raw } ?: IMPREVISTO
    }
}

data class SessionPointsInput(
    val warmupExercisesCompleted: Int,
    val mainExercisesCompleted: Int,
    val cooldownExercisesCompleted: Int,
    val fullSessionCompleted: Boolean,
    val environment: TrainingEnvironment,
    val cameraPoseVerified: Boolean,
    val gpsVerified: Boolean,
    val heartRateVerified: Boolean,
    val currentStreakDays: Int,
    val planMultiplier: Double = 1.0
)

data class GamifiedPointsBreakdown(
    val warmupPoints: Long,
    val mainPoints: Long,
    val cooldownPoints: Long,
    val completionBonusPoints: Long,
    val basePhasePoints: Long,
    val verificationTier: VerificationTier,
    val verificationMultiplier: Double,
    val streakBonusPoints: Long,
    val planMultiplier: Double,
    val totalPoints: Long
)

/**
 * Motor determinista de Puntos Rayo (⚡), multiplicadores de verificación,
 * bonos de racha y recarga mensual de Escudos de Percance (2 gratis cada día 1).
 */
object GamificationEngine {

    const val POINTS_PER_WARMUP_EXERCISE = 15L
    const val POINTS_PER_MAIN_EXERCISE = 10L
    const val POINTS_PER_COOLDOWN_EXERCISE = 15L
    const val FULL_SESSION_BONUS_POINTS = 30L
    const val STREAK_BONUS_PER_DAY = 5L
    const val STREAK_BONUS_CAP = 50L
    const val MONTHLY_FREE_SHIELDS = 2

    fun resolveVerificationTier(
        environment: TrainingEnvironment,
        cameraPoseVerified: Boolean,
        gpsVerified: Boolean,
        heartRateVerified: Boolean
    ): VerificationTier {
        return when {
            environment == TrainingEnvironment.CASA && cameraPoseVerified -> VerificationTier.CAMERA_OR_HEART_RATE
            environment == TrainingEnvironment.GIMNASIO && heartRateVerified -> VerificationTier.CAMERA_OR_HEART_RATE
            environment == TrainingEnvironment.GIMNASIO && gpsVerified -> VerificationTier.GYM_GPS
            else -> VerificationTier.MANUAL_TIMER
        }
    }

    fun calculateSessionPoints(input: SessionPointsInput): GamifiedPointsBreakdown {
        val warmupPts = input.warmupExercisesCompleted.coerceAtLeast(0) * POINTS_PER_WARMUP_EXERCISE
        val mainPts = input.mainExercisesCompleted.coerceAtLeast(0) * POINTS_PER_MAIN_EXERCISE
        val cooldownPts = input.cooldownExercisesCompleted.coerceAtLeast(0) * POINTS_PER_COOLDOWN_EXERCISE
        val completionBonus = if (input.fullSessionCompleted) FULL_SESSION_BONUS_POINTS else 0L

        val basePhase = warmupPts + mainPts + cooldownPts + completionBonus
        val tier = resolveVerificationTier(
            environment = input.environment,
            cameraPoseVerified = input.cameraPoseVerified,
            gpsVerified = input.gpsVerified,
            heartRateVerified = input.heartRateVerified
        )
        val safePlanMult = input.planMultiplier.coerceIn(0.25, 2.0)
        val streakBonus = (input.currentStreakDays.coerceAtLeast(0) * STREAK_BONUS_PER_DAY)
            .coerceAtMost(STREAK_BONUS_CAP)

        val scaledPhasePoints = (basePhase * tier.multiplier * safePlanMult).roundToLong()
        val finalTotal = (scaledPhasePoints + streakBonus).coerceIn(10L, 15_000L)

        return GamifiedPointsBreakdown(
            warmupPoints = warmupPts,
            mainPoints = mainPts,
            cooldownPoints = cooldownPts,
            completionBonusPoints = completionBonus,
            basePhasePoints = basePhase,
            verificationTier = tier,
            verificationMultiplier = tier.multiplier,
            streakBonusPoints = streakBonus,
            planMultiplier = safePlanMult,
            totalPoints = finalTotal
        )
    }

    fun currentYearMonthKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    /**
     * Garantiza la recarga gratuita de 2 Escudos el día 1 de cada mes (recargando hasta 2 si gastó sus escudos).
     */
    fun computeRefilledShieldCount(
        currentShields: Int,
        lastGrantYearMonth: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Int, Boolean> {
        val currentYm = currentYearMonthKey(nowMillis)
        return if (lastGrantYearMonth != currentYm) {
            maxOf(currentShields.coerceAtLeast(0), MONTHLY_FREE_SHIELDS) to true
        } else {
            currentShields.coerceAtLeast(0) to false
        }
    }
}
