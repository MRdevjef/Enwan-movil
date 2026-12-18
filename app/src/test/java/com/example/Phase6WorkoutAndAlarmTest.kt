package com.example

import com.example.core.audio.CoachCueBank
import com.example.core.audio.CoachMoment
import com.example.core.audio.NonRepeatingCuePicker
import com.example.domain.model.CameraPosture
import com.example.domain.model.CoachPersonality
import com.example.domain.model.PoseJoint
import com.example.domain.model.PoseTrackingConfig
import com.example.domain.model.TrackingType
import com.example.feature.alarm.ExactAlarmScheduler
import com.example.feature.workout.WorkoutPointsCalculator
import com.example.feature.workout.gym.AntiCheatSetTimer
import com.example.feature.workout.gym.GymLocationVerifier
import com.example.feature.workout.gym.HealthConnectHeartRateReader
import com.example.feature.workout.home.PoseGeometryMath
import com.example.feature.workout.home.PosePoint2D
import com.example.feature.workout.home.PoseRepStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Phase6WorkoutAndAlarmTest {

    @Test
    fun coachCueBankHasAtLeast40PhrasesAndNeverRepeatsConsecutively() {
        assertTrue(
            "Se esperan al menos 40 frases en el banco local, actual: ${CoachCueBank.totalPhraseCount}",
            CoachCueBank.totalPhraseCount >= 40
        )

        val picker = NonRepeatingCuePicker()
        CoachPersonality.entries.forEach { personality ->
            CoachMoment.entries.forEach { moment ->
                val first = picker.nextCue(personality, moment, seedOffset = 0)
                val second = picker.nextCue(personality, moment, seedOffset = 0)
                assertNotEquals(
                    "No debe repetir consecutivamente para $personality / $moment",
                    first,
                    second
                )
            }
        }
    }

    @Test
    fun exactAlarmSchedulerSelectsNextEnabledDayInBitmask() {
        val mondayMorning = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 5, 6, 30, 0) // Lunes
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Lunes (bit 1) y Miércoles (bit 3) a las 07:00 -> mismo Lunes
        val mondayMask = (1 shl 1) or (1 shl 3)
        val sameDayTrigger = ExactAlarmScheduler.computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            daysOfWeekMask = mondayMask,
            nowMillis = mondayMorning
        )
        val sameCal = Calendar.getInstance().apply { timeInMillis = sameDayTrigger }
        assertEquals(Calendar.MONDAY, sameCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(7, sameCal.get(Calendar.HOUR_OF_DAY))

        // Si ya pasaron las 07:00 del lunes (ej. 08:00), salta al Miércoles
        val mondayAfter = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 5, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val wednesdayTrigger = ExactAlarmScheduler.computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            daysOfWeekMask = mondayMask,
            nowMillis = mondayAfter
        )
        val wedCal = Calendar.getInstance().apply { timeInMillis = wednesdayTrigger }
        assertEquals(Calendar.WEDNESDAY, wedCal.get(Calendar.DAY_OF_WEEK))
    }

    @Test
    fun poseGeometryComputesAnglesAndValidatesFullBodyFraming() {
        val angle90 = PoseGeometryMath.calculateAngleDegrees(
            a = PosePoint2D(0f, 100f, 1f),
            b = PosePoint2D(0f, 0f, 1f),
            c = PosePoint2D(100f, 0f, 1f)
        )
        assertEquals(90f, angle90, 0.5f)

        val angle180 = PoseGeometryMath.calculateAngleDegrees(
            a = PosePoint2D(0f, 0f, 1f),
            b = PosePoint2D(50f, 0f, 1f),
            c = PosePoint2D(100f, 0f, 1f)
        )
        assertEquals(180f, angle180, 0.5f)

        val goodFrame = mapOf(
            PoseJoint.LEFT_SHOULDER to PosePoint2D(10f, 10f, 0.92f),
            PoseJoint.RIGHT_SHOULDER to PosePoint2D(20f, 10f, 0.90f),
            PoseJoint.LEFT_HIP to PosePoint2D(10f, 30f, 0.88f),
            PoseJoint.RIGHT_HIP to PosePoint2D(20f, 30f, 0.86f),
            PoseJoint.LEFT_KNEE to PosePoint2D(10f, 50f, 0.82f),
            PoseJoint.RIGHT_KNEE to PosePoint2D(20f, 50f, 0.80f),
            PoseJoint.LEFT_ANKLE to PosePoint2D(10f, 70f, 0.79f),
            PoseJoint.RIGHT_ANKLE to PosePoint2D(20f, 70f, 0.78f)
        )
        assertTrue(PoseGeometryMath.evaluateFullBodyFraming(goodFrame).isAligned)

        val missingLegsFrame = goodFrame.toMutableMap().apply {
            remove(PoseJoint.LEFT_ANKLE)
            remove(PoseJoint.RIGHT_ANKLE)
        }
        assertFalse(PoseGeometryMath.evaluateFullBodyFraming(missingLegsFrame).isAligned)
    }

    @Test
    fun poseRepStateMachineCountsCleanRepsWithHysteresis() {
        val squatConfig = PoseTrackingConfig(
            jointA = PoseJoint.LEFT_HIP,
            jointB = PoseJoint.LEFT_KNEE,
            jointC = PoseJoint.LEFT_ANKLE,
            downAngle = 85,
            upAngle = 165,
            cameraPosture = CameraPosture.SIDE
        )
        val machine = PoseRepStateMachine(
            config = squatConfig,
            trackingType = TrackingType.REPS,
            targetCount = 2
        )

        fun frameAtAngle90() = mapOf(
            PoseJoint.LEFT_HIP to PosePoint2D(0f, 100f, 0.95f),
            PoseJoint.LEFT_KNEE to PosePoint2D(0f, 0f, 0.95f),
            PoseJoint.LEFT_ANKLE to PosePoint2D(100f, 0f, 0.95f)
        )

        fun frameAtAngle175() = mapOf(
            PoseJoint.LEFT_HIP to PosePoint2D(0f, 100f, 0.95f),
            PoseJoint.LEFT_KNEE to PosePoint2D(0f, 0f, 0.95f),
            PoseJoint.LEFT_ANKLE to PosePoint2D(4f, -100f, 0.95f)
        )

        // Arriba -> no cuenta
        assertEquals(0, machine.processFrame(frameAtAngle175(), 100L).repCount)
        // Baja a ~90° -> entra en zona baja (aún 0)
        assertEquals(0, machine.processFrame(frameAtAngle90(), 200L).repCount)
        // Rebote pequeño cerca de 90° -> sigue en 0 por histéresis
        assertEquals(0, machine.processFrame(frameAtAngle90(), 300L).repCount)
        // Sube completo a ~175° -> suma 1 repetición
        val rep1 = machine.processFrame(frameAtAngle175(), 400L)
        assertEquals(1, rep1.repCount)
        assertTrue(rep1.didIncrementRep)
        assertFalse(rep1.isTargetReached)

        // Segunda rep completa -> meta alcanzada
        machine.processFrame(frameAtAngle90(), 500L)
        val rep2 = machine.processFrame(frameAtAngle175(), 600L)
        assertEquals(2, rep2.repCount)
        assertTrue(rep2.isTargetReached)
    }

    @Test
    fun antiCheatTimerEnforces75PercentPhysiologicalMinimum() {
        // 10 reps * 2.5s * 0.75 = 18.75 -> ceil = 19s
        val minSec = AntiCheatSetTimer.computeMinimumSetSeconds(
            trackingType = TrackingType.REPS,
            targetReps = 10,
            targetDurationSec = 30,
            minSecondsPerRep = 2.5
        )
        assertEquals(19, minSec)

        assertFalse(AntiCheatSetTimer.evaluate(10, minSec).isUnlocked)
        assertTrue(AntiCheatSetTimer.evaluate(19, minSec).isUnlocked)
    }

    @Test
    fun gymLocationDistanceAndHeartRateVerificationAndVoltMultipliersWork() {
        // Distancia entre dos puntos cercanos (~28 metros)
        val closeDistance = GymLocationVerifier.distanceMetersBetween(
            lat1 = 19.432608,
            lon1 = -99.133209,
            lat2 = 19.432858,
            lon2 = -99.133209
        )
        assertTrue("Debe estar dentro de 90m: $closeDistance", GymLocationVerifier.isWithinGymRadius(closeDistance, 90))

        val farDistance = GymLocationVerifier.distanceMetersBetween(
            lat1 = 19.432608,
            lon1 = -99.133209,
            lat2 = 19.437608,
            lon2 = -99.133209
        )
        assertFalse(GymLocationVerifier.isWithinGymRadius(farDistance, 90))

        assertTrue(HealthConnectHeartRateReader.isActiveTrainingHeartRate(132))
        assertFalse(HealthConnectHeartRateReader.isActiveTrainingHeartRate(95))

        val basePts = WorkoutPointsCalculator.calculate(
            completedSets = 10,
            totalVolumeKg = 900.0,
            gpsVerified = false,
            heartRateVerified = false,
            planMultiplier = 1.0
        )
        val gpsPts = WorkoutPointsCalculator.calculate(
            completedSets = 10,
            totalVolumeKg = 900.0,
            gpsVerified = true,
            heartRateVerified = false,
            planMultiplier = 1.0
        )
        val rescuePts = WorkoutPointsCalculator.calculate(
            completedSets = 10,
            totalVolumeKg = 900.0,
            gpsVerified = false,
            heartRateVerified = false,
            planMultiplier = 0.40
        )

        assertEquals(200L, basePts.finalPoints)
        assertEquals(300L, gpsPts.finalPoints) // 200 * 1.5
        assertEquals(80L, rescuePts.finalPoints) // 200 * 0.40
    }
}
