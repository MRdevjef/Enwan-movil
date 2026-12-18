package com.example

import com.example.data.local.entity.ExerciseEntity
import com.example.domain.model.EquipmentType
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExercisePhase
import com.example.domain.model.MovementPattern
import com.example.domain.model.MuscleGroup
import com.example.domain.model.TrackingType
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciseCatalogTest {

    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    private fun loadAssetFile(fileName: String): File {
        val candidates = listOf(
            File("src/main/assets/$fileName"),
            File("app/src/main/assets/$fileName")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $fileName from ${File(".").absolutePath}")
    }

    @Test
    fun homeCatalogHasExact60ExercisesAndValidStructure() {
        val raw = loadAssetFile("exercises_home.json").readText(Charsets.UTF_8)
        val exercises = json.decodeFromString<List<ExerciseModel>>(raw)

        assertEquals("Home catalog must contain exactly 60 exercises", 60, exercises.size)
        assertEquals("All home exercise IDs must be unique", 60, exercises.map { it.id }.toSet().size)
        assertTrue(exercises.all { it.environment == ExerciseEnvironment.HOME })

        val warmups = exercises.filter { it.phase == ExercisePhase.WARMUP && it.movementPattern == MovementPattern.MOBILITY }
        val upperPush = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.movementPattern in setOf(MovementPattern.HORIZONTAL_PUSH, MovementPattern.VERTICAL_PUSH)
        }
        val upperPull = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.movementPattern in setOf(MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL)
        }
        val lowerBody = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.muscleGroup in setOf(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES) &&
                it.movementPattern in setOf(MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.LUNGE)
        }
        val core = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.muscleGroup == MuscleGroup.CORE &&
                it.movementPattern in setOf(MovementPattern.CORE_STABILITY, MovementPattern.CORE_FLEXION)
        }
        val metabolic = exercises.filter {
            it.phase == ExercisePhase.METABOLIC && it.movementPattern == MovementPattern.CARDIO_METABOLIC
        }
        val cooldown = exercises.filter {
            it.phase == ExercisePhase.COOLDOWN && it.movementPattern == MovementPattern.STRETCH
        }

        assertEquals("Home warmup mobility count", 8, warmups.size)
        assertEquals("Home upper push count", 10, upperPush.size)
        assertEquals("Home upper pull/biceps count", 8, upperPull.size)
        assertEquals("Home lower body count", 14, lowerBody.size)
        assertEquals("Home core count", 8, core.size)
        assertEquals("Home metabolic count", 6, metabolic.size)
        assertEquals("Home cooldown stretch count", 6, cooldown.size)

        val pushupChain = exercises
            .filter { it.progressionGroupId == "home_pushup_chain" }
            .sortedBy { it.progressionOrder }
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), pushupChain.map { it.progressionOrder })

        val squatChain = exercises
            .filter { it.progressionGroupId == "home_squat_chain" }
            .sortedBy { it.progressionOrder }
        assertEquals(listOf(1, 2, 3, 4, 5), squatChain.map { it.progressionOrder })

        assertCommonFieldInvariants(exercises)
        assertEntityRoundTrip(exercises)
    }

    @Test
    fun gymCatalogHasExact60ExercisesUniversalEquipmentAndValidMetrics() {
        val raw = loadAssetFile("exercises_gym.json").readText(Charsets.UTF_8)
        val exercises = json.decodeFromString<List<ExerciseModel>>(raw)

        assertEquals("Gym catalog must contain exactly 60 exercises", 60, exercises.size)
        assertEquals("All gym exercise IDs must be unique", 60, exercises.map { it.id }.toSet().size)
        assertTrue(exercises.all { it.environment == ExerciseEnvironment.GYM })

        val allowedUniversalGymEquipment = setOf(
            EquipmentType.BARBELL,
            EquipmentType.DUMBBELLS,
            EquipmentType.BENCH,
            EquipmentType.SQUAT_RACK,
            EquipmentType.LEG_PRESS,
            EquipmentType.LEG_EXTENSION,
            EquipmentType.LEG_CURL,
            EquipmentType.CABLE_MACHINE,
            EquipmentType.PEC_DECK,
            EquipmentType.PULL_UP_DIP_STATION,
            EquipmentType.CALF_MACHINE,
            EquipmentType.SMITH_MACHINE,
            EquipmentType.BODYWEIGHT,
            EquipmentType.FLOOR_MAT
        )

        val warmups = exercises.filter { it.phase == ExercisePhase.WARMUP && it.movementPattern == MovementPattern.MOBILITY }
        val upperPush = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.movementPattern in setOf(MovementPattern.HORIZONTAL_PUSH, MovementPattern.VERTICAL_PUSH)
        }
        val upperPull = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.movementPattern in setOf(MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL)
        }
        val lowerBody = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.muscleGroup in setOf(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES) &&
                it.movementPattern in setOf(MovementPattern.SQUAT, MovementPattern.HINGE, MovementPattern.LUNGE)
        }
        val core = exercises.filter {
            it.phase == ExercisePhase.MAIN &&
                it.muscleGroup == MuscleGroup.CORE &&
                it.movementPattern in setOf(MovementPattern.CORE_STABILITY, MovementPattern.CORE_FLEXION)
        }
        val cooldown = exercises.filter {
            it.phase == ExercisePhase.COOLDOWN && it.movementPattern == MovementPattern.STRETCH
        }

        assertEquals("Gym warmup mobility count", 6, warmups.size)
        assertEquals("Gym upper push count", 12, upperPush.size)
        assertEquals("Gym upper pull/biceps count", 12, upperPull.size)
        assertEquals("Gym lower body count", 14, lowerBody.size)
        assertEquals("Gym core count", 8, core.size)
        assertEquals("Gym cooldown stretch count", 8, cooldown.size)
        assertEquals(60, warmups.size + upperPush.size + upperPull.size + lowerBody.size + core.size + cooldown.size)

        exercises.forEach { ex ->
            assertTrue(
                "${ex.id} uses disallowed non-universal equipment: ${ex.equipmentRequired}",
                ex.equipmentRequired.all { it in allowedUniversalGymEquipment }
            )
            val maleRatio = ex.baseStrengthRatioMale
            val femaleRatio = ex.baseStrengthRatioFemale
            val minWeight = ex.minStartWeightKg
            val increment = ex.weightIncrementKg
            val minSec = ex.minSecondsPerRep

            assertNotNull("${ex.id} missing baseStrengthRatioMale", maleRatio)
            assertNotNull("${ex.id} missing baseStrengthRatioFemale", femaleRatio)
            assertNotNull("${ex.id} missing minStartWeightKg", minWeight)
            assertNotNull("${ex.id} missing weightIncrementKg", increment)
            assertNotNull("${ex.id} missing minSecondsPerRep", minSec)

            assertTrue("${ex.id} invalid male ratio", maleRatio!! >= 0.0)
            assertTrue("${ex.id} invalid female ratio", femaleRatio!! >= 0.0)
            assertTrue("${ex.id} female ratio > male ratio", femaleRatio <= maleRatio)
            assertTrue("${ex.id} invalid minStartWeightKg", minWeight!! >= 0.0)
            assertTrue("${ex.id} invalid weightIncrementKg", increment!! >= 0.0)

            if (ex.trackingType == TrackingType.REPS) {
                assertTrue("${ex.id} minSecondsPerRep too fast for anti-cheat: $minSec", minSec!! in 2.5..4.0)
            } else {
                assertTrue("${ex.id} minSecondsPerRep for duration must be >= 1.0", minSec!! >= 1.0)
            }
        }

        assertCommonFieldInvariants(exercises)
        assertEntityRoundTrip(exercises)
    }

    private fun assertCommonFieldInvariants(exercises: List<ExerciseModel>) {
        exercises.forEach { ex ->
            assertTrue("${ex.id} name blank", ex.name.isNotBlank())
            assertTrue("${ex.id} difficulty", ex.difficulty in 1..3)
            assertTrue("${ex.id} equipment empty", ex.equipmentRequired.isNotEmpty())
            assertTrue("${ex.id} progressionGroupId blank", ex.progressionGroupId.isNotBlank())
            assertTrue("${ex.id} progressionOrder <= 0", ex.progressionOrder >= 1)
            assertTrue("${ex.id} swapGroup blank", ex.swapGroup.isNotBlank())
            assertTrue("${ex.id} metValue out of bounds: ${ex.metValue}", ex.metValue in 2.0..12.0)
            assertTrue("${ex.id} animationTemplateId blank", ex.animationTemplateId.isNotBlank())
            assertTrue("${ex.id} shortInstruction blank", ex.shortInstruction.isNotBlank())
            assertTrue(
                "${ex.id} jointB must differ from jointA/C",
                ex.mlKitConfig.jointA != ex.mlKitConfig.jointB &&
                    ex.mlKitConfig.jointB != ex.mlKitConfig.jointC
            )
            assertTrue("${ex.id} downAngle", ex.mlKitConfig.downAngle in 0..180)
            assertTrue("${ex.id} upAngle", ex.mlKitConfig.upAngle in 0..180)
        }
    }

    private fun assertEntityRoundTrip(exercises: List<ExerciseModel>) {
        exercises.forEach { ex ->
            val roundTripped = ExerciseEntity.fromModel(ex).toModel()
            assertEquals("Room entity round-trip mismatch for ${ex.id}", ex, roundTripped)
        }
    }
}
