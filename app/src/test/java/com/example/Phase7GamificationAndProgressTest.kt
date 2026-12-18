package com.example

import com.example.data.local.entity.ShieldUsageEntity
import com.example.data.local.entity.WorkoutSessionEntity
import com.example.domain.gamification.GamificationEngine
import com.example.domain.gamification.PercanceReason
import com.example.domain.gamification.SessionPointsInput
import com.example.domain.gamification.VerificationTier
import com.example.domain.math.MetExerciseSegment
import com.example.domain.math.WeightProjectionCalculator
import com.example.domain.math.WeightProjectionResult
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import com.example.ui.progress.HeatmapCalendarBuilder
import com.example.ui.progress.HeatmapDayStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class Phase7GamificationAndProgressTest {

    @Test
    fun `gamification awards phase points multipliers and capped streak bonus`() {
        val manual = GamificationEngine.calculateSessionPoints(
            SessionPointsInput(
                warmupExercisesCompleted = 2, // 30
                mainExercisesCompleted = 4, // 40
                cooldownExercisesCompleted = 2, // 30
                fullSessionCompleted = true, // +30 => base 130
                environment = TrainingEnvironment.CASA,
                cameraPoseVerified = false,
                gpsVerified = false,
                heartRateVerified = false,
                currentStreakDays = 4, // +20
                planMultiplier = 1.0
            )
        )
        assertEquals(130L, manual.basePhasePoints)
        assertEquals(VerificationTier.MANUAL_TIMER, manual.verificationTier)
        assertEquals(1.0, manual.verificationMultiplier, 0.001)
        assertEquals(150L, manual.totalPoints)

        val poseVerified = GamificationEngine.calculateSessionPoints(
            SessionPointsInput(
                warmupExercisesCompleted = 2,
                mainExercisesCompleted = 4,
                cooldownExercisesCompleted = 2,
                fullSessionCompleted = true,
                environment = TrainingEnvironment.CASA,
                cameraPoseVerified = true,
                gpsVerified = false,
                heartRateVerified = false,
                currentStreakDays = 15, // capped at +50
                planMultiplier = 1.0
            )
        )
        assertEquals(VerificationTier.CAMERA_OR_HEART_RATE, poseVerified.verificationTier)
        assertEquals(2.0, poseVerified.verificationMultiplier, 0.001)
        assertEquals(50L, poseVerified.streakBonusPoints)
        assertEquals(310L, poseVerified.totalPoints) // (130 * 2.0) + 50 = 310

        val gymGps = GamificationEngine.calculateSessionPoints(
            SessionPointsInput(
                warmupExercisesCompleted = 1, // 15
                mainExercisesCompleted = 4, // 40
                cooldownExercisesCompleted = 1, // 15
                fullSessionCompleted = true, // 30 => base 100
                environment = TrainingEnvironment.GIMNASIO,
                cameraPoseVerified = false,
                gpsVerified = true,
                heartRateVerified = false,
                currentStreakDays = 0,
                planMultiplier = 1.0
            )
        )
        assertEquals(VerificationTier.GYM_GPS, gymGps.verificationTier)
        assertEquals(150L, gymGps.totalPoints)
    }

    @Test
    fun `monthly shield refill grants 2 free shields on new month and avoids duplicate refill`() {
        val jan = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 15) }.timeInMillis
        val feb = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 1) }.timeInMillis

        val (refilled, didRefill) = GamificationEngine.computeRefilledShieldCount(
            currentShields = 0,
            lastGrantYearMonth = "2026-01",
            nowMillis = feb
        )
        assertTrue(didRefill)
        assertEquals(2, refilled)

        val (sameMonthCount, didRefillSame) = GamificationEngine.computeRefilledShieldCount(
            currentShields = 1,
            lastGrantYearMonth = "2026-01",
            nowMillis = jan
        )
        assertFalse(didRefillSame)
        assertEquals(1, sameMonthCount)
    }

    @Test
    fun `met formula calculates exact calories and projections include medical disclaimer`() {
        // MET 6.0 * 75 kg * (1800s / 3600) = 225.0 kcal
        val kcal = WeightProjectionCalculator.calculateSessionKcal(
            segments = listOf(MetExerciseSegment(metValue = 6.0, durationSeconds = 1800)),
            userWeightKg = 75.0
        )
        assertEquals(225.0, kcal, 0.1)

        val lossProj = WeightProjectionCalculator.projectThreeMonths(
            goal = TrainingGoal.PERDER_PESO,
            experienceLevel = ExperienceLevel.INTERMEDIO,
            currentWeightKg = 84.0,
            weeklyTargetDays = 4,
            recentSessionTimestamps = emptyList(),
            recentSessionVolumesKg = emptyList()
        )
        assertTrue(lossProj.projected3MonthMaxKg < 84.0)
        assertEquals(WeightProjectionResult.MEDICAL_DISCLAIMER, lossProj.disclaimerText)
        assertTrue(lossProj.headlineText.contains("en 3 meses"))
    }

    @Test
    fun `heatmap builder classifies rest shield rescue and full workout days accurately`() {
        val now = TimeUnit.DAYS.toMillis(20_000L) + TimeUnit.HOURS.toMillis(12)
        val today = 20_000L

        val sessions = listOf(
            WorkoutSessionEntity(
                sessionId = "s_full",
                userId = "u1",
                routineTitle = "Torso A",
                durationMinutes = 45,
                totalVolumeKg = 3500.0,
                completedSets = 16,
                voltPointsEarned = 260,
                caloriesBurnedKcal = 310.0,
                isRescueSession = false,
                completedAtMillis = TimeUnit.DAYS.toMillis(today) + 1000L
            ),
            WorkoutSessionEntity(
                sessionId = "s_rescue",
                userId = "u1",
                routineTitle = "Rescate 10m",
                durationMinutes = 10,
                totalVolumeKg = 0.0,
                completedSets = 6,
                voltPointsEarned = 48,
                caloriesBurnedKcal = 72.0,
                isRescueSession = true,
                completedAtMillis = TimeUnit.DAYS.toMillis(today - 1L) + 1000L
            )
        )
        val shields = listOf(
            ShieldUsageEntity(
                usageId = "u1_${today - 2L}",
                userId = "u1",
                epochDay = today - 2L,
                reasonKey = PercanceReason.ENFERMEDAD.key
            )
        )

        val cells = HeatmapCalendarBuilder.buildLastDays(
            totalDays = 5,
            sessions = sessions,
            shieldUsages = shields,
            nowMillis = now
        )
        assertEquals(5, cells.size)
        assertEquals(HeatmapDayStatus.REST, cells[0].status)
        assertEquals(HeatmapDayStatus.REST, cells[1].status)
        assertEquals(HeatmapDayStatus.SHIELD, cells[2].status)
        assertEquals(HeatmapDayStatus.RESCUE_10M, cells[3].status)
        assertEquals(HeatmapDayStatus.FULL_WORKOUT, cells[4].status)
    }
}
