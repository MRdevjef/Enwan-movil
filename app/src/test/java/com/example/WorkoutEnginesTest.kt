package com.example

import com.example.domain.engine.EngineUserProfile
import com.example.domain.engine.ExerciseProgressState
import com.example.domain.engine.ExerciseSwapEngine
import com.example.domain.engine.OverloadActionType
import com.example.domain.engine.ProgressiveOverloadEngine
import com.example.domain.engine.SplitType
import com.example.domain.engine.StartingWeightCalculator
import com.example.domain.engine.WorkoutPlanGenerator
import com.example.domain.model.BiologicalSex
import com.example.domain.model.EquipmentType
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.HomeEquipmentItem
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class WorkoutEnginesTest {

    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    private lateinit var homeCatalog: List<ExerciseModel>
    private lateinit var gymCatalog: List<ExerciseModel>
    private lateinit var fullCatalog: List<ExerciseModel>

    private val weightCalculator = StartingWeightCalculator()
    private val planGenerator = WorkoutPlanGenerator(weightCalculator)
    private val overloadEngine = ProgressiveOverloadEngine()
    private val swapEngine = ExerciseSwapEngine()

    private fun loadAssetFile(fileName: String): File {
        val candidates = listOf(
            File("src/main/assets/$fileName"),
            File("app/src/main/assets/$fileName")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $fileName from ${File(".").absolutePath}")
    }

    @Before
    fun setUp() {
        homeCatalog = json.decodeFromString(loadAssetFile("exercises_home.json").readText(Charsets.UTF_8))
        gymCatalog = json.decodeFromString(loadAssetFile("exercises_gym.json").readText(Charsets.UTF_8))
        fullCatalog = homeCatalog + gymCatalog
    }

    @Test
    fun splitSelectionFollowsScientificRules() {
        val beginner3d = baseGymProfile(days = 3, level = ExperienceLevel.PRINCIPIANTE, goal = TrainingGoal.GANAR_MASA)
        assertEquals(SplitType.FULL_BODY_ABC, planGenerator.selectScientificSplit(beginner3d))

        val weightLoss4d = baseGymProfile(days = 4, level = ExperienceLevel.INTERMEDIO, goal = TrainingGoal.PERDER_PESO)
        assertEquals(SplitType.FULL_BODY_ABC, planGenerator.selectScientificSplit(weightLoss4d))

        val intermediate4d = baseGymProfile(days = 4, level = ExperienceLevel.INTERMEDIO, goal = TrainingGoal.GANAR_MASA)
        assertEquals(SplitType.UPPER_LOWER, planGenerator.selectScientificSplit(intermediate4d))

        val advanced5d = baseGymProfile(days = 5, level = ExperienceLevel.AVANZADO, goal = TrainingGoal.GANAR_MASA)
        assertEquals(SplitType.PPL_HYBRID, planGenerator.selectScientificSplit(advanced5d))

        val plan5d = planGenerator.generateWeeklyPlan(advanced5d, fullCatalog)
        assertEquals(5, plan5d.trainingDays.size)
        assertEquals(2, plan5d.activeRecoveryDaysCount)
        assertTrue(plan5d.trainingDays[0].dayTitle.startsWith("Push"))
        assertTrue(plan5d.trainingDays[1].dayTitle.startsWith("Pull"))
        assertTrue(plan5d.trainingDays[2].dayTitle.startsWith("Legs"))
        assertTrue(plan5d.trainingDays[3].dayTitle.startsWith("Upper"))
        assertTrue(plan5d.trainingDays[4].dayTitle.startsWith("Lower"))
    }

    @Test
    fun sessionTimeBudgetsMatchConfigured20_30_45_60Minutes() {
        val plan20 = planGenerator.generateWeeklyPlan(baseGymProfile(minutes = 20), fullCatalog).trainingDays.first()
        assertEquals(20, plan20.totalMinutes)
        assertEquals(3, plan20.warmupMinutes)
        assertEquals(3, plan20.mainBlock.size)
        assertEquals(3, plan20.mainBlock.first().sets)
        assertEquals(45, plan20.mainBlock.first().restSeconds)
        assertEquals(2, plan20.cooldownMinutes)

        val plan30 = planGenerator.generateWeeklyPlan(baseGymProfile(minutes = 30), fullCatalog).trainingDays.first()
        assertEquals(30, plan30.totalMinutes)
        assertEquals(4, plan30.warmupMinutes)
        assertEquals(4, plan30.mainBlock.size)
        assertEquals(3, plan30.cooldownMinutes)

        val plan45Loss = planGenerator.generateWeeklyPlan(
            baseGymProfile(minutes = 45, goal = TrainingGoal.PERDER_PESO),
            fullCatalog
        ).trainingDays.first()
        assertEquals(45, plan45Loss.totalMinutes)
        assertEquals(5, plan45Loss.warmupMinutes)
        assertEquals(5, plan45Loss.mainBlock.size)
        assertEquals(4, plan45Loss.metabolicMinutes)
        assertTrue(plan45Loss.metabolicBlock.isNotEmpty())
        assertEquals(4, plan45Loss.cooldownMinutes)

        val plan60Adv = planGenerator.generateWeeklyPlan(
            baseGymProfile(minutes = 60, level = ExperienceLevel.AVANZADO),
            fullCatalog
        ).trainingDays.first()
        assertEquals(60, plan60Adv.totalMinutes)
        assertEquals(7, plan60Adv.warmupMinutes)
        assertTrue(plan60Adv.mainBlock.size in 6..7)
        assertEquals(4, plan60Adv.mainBlock.first().sets)
        assertEquals(5, plan60Adv.metabolicMinutes)
        assertEquals(6, plan60Adv.cooldownMinutes)
    }

    @Test
    fun homePlanRespectsAvailableEquipmentAndRescueModeIsExact10Min() {
        val bodyweightOnlyProfile = EngineUserProfile(
            biologicalSex = BiologicalSex.FEMENINO,
            ageYears = 29,
            bodyWeightKg = 60.0,
            goal = TrainingGoal.MANTENER_SALUD,
            experienceLevel = ExperienceLevel.PRINCIPIANTE,
            environment = TrainingEnvironment.CASA,
            availableHomeEquipment = setOf(HomeEquipmentItem.PESO_CORPORAL),
            daysPerWeek = 3,
            sessionMinutes = 30
        )

        val homePlan = planGenerator.generateWeeklyPlan(bodyweightOnlyProfile, fullCatalog)
        homePlan.trainingDays.forEach { day ->
            val allExercises = (day.warmup + day.mainBlock + day.metabolicBlock + day.cooldown).map { it.exercise }
            assertTrue(allExercises.all { it.canPerformAtHome(bodyweightOnlyProfile.availableHomeEquipment) })
        }

        val rescue = planGenerator.generateTenMinuteRescueWorkout(bodyweightOnlyProfile, fullCatalog)
        assertEquals(SplitType.EXPRESS_RESCUE_10, rescue.splitType)
        assertEquals(10, rescue.totalMinutes)
        assertEquals(2, rescue.warmupMinutes)
        assertEquals(6, rescue.mainMinutes)
        assertEquals(2, rescue.cooldownMinutes)
        assertEquals(3, rescue.mainBlock.size)
        assertEquals(0.40, rescue.voltPointsMultiplier, 0.0001)
        assertTrue(rescue.preservesStreakWithoutShield)
        assertTrue(rescue.mainBlock.all {
            it.exercise.equipmentRequired.all { eq -> eq == EquipmentType.BODYWEIGHT || eq == EquipmentType.FLOOR_MAT }
        })
    }

    @Test
    fun startingWeightCalculatorAppliesLevelSexAgeFloorAndManualBaseline() {
        val benchPress = gymCatalog.first { it.id == "gym_push_01" } // male 0.50, female 0.30, min 20.0, inc 2.5

        val youngBeginnerMale = baseGymProfile(
            sex = BiologicalSex.MASCULINO,
            age = 25,
            weight = 80.0,
            level = ExperienceLevel.PRINCIPIANTE
        )
        // 80 * 0.50 * 0.60 * 1.0 = 24.0 -> rounded to 2.5 multiple = 25.0 kg
        assertEquals(25.0, weightCalculator.calculateInitialWeightKg(benchPress, youngBeginnerMale), 0.01)

        val olderMale55 = youngBeginnerMale.copy(
            ageYears = 55,
            experienceLevel = ExperienceLevel.INTERMEDIO
        )
        // Age 55 => (55-40)/5 = 3 brackets => 1.0 - 0.15 = 0.85
        assertEquals(0.85, weightCalculator.ageAdjustmentFactor(55), 0.001)
        assertEquals(0.65, weightCalculator.ageAdjustmentFactor(85), 0.001) // floor 0.65
        // 80 * 0.50 * 0.85 * 0.85 = 28.9 -> 30.0 kg
        assertEquals(30.0, weightCalculator.calculateInitialWeightKg(benchPress, olderMale55), 0.01)

        val lightFemaleBeginner = baseGymProfile(
            sex = BiologicalSex.FEMENINO,
            age = 24,
            weight = 52.0,
            level = ExperienceLevel.PRINCIPIANTE
        )
        // 52 * 0.30 * 0.60 = 9.36 -> never below minStartWeightKg (20.0 kg)
        assertEquals(20.0, weightCalculator.calculateInitialWeightKg(benchPress, lightFemaleBeginner), 0.01)

        val baselineSaved = weightCalculator.recordManualBaseline(null, benchPress, 43.0)
        // 43.0 -> rounded to 42.5 kg and saved as manualBaselineWeightKg
        assertEquals(42.5, baselineSaved.manualBaselineWeightKg!!, 0.01)
        assertEquals(
            42.5,
            weightCalculator.calculateInitialWeightKg(benchPress, youngBeginnerMale, baselineSaved.manualBaselineWeightKg),
            0.01
        )
    }

    @Test
    fun progressiveOverloadEngineHandlesGymDoubleProgressionAccelerationAndDeload() {
        val benchPress = gymCatalog.first { it.id == "gym_push_01" } // inc 2.5

        // 1. Hit 12 reps at top of 8..12 range with fatigue 3 -> +2.5 kg & reset to 8 reps
        val atTopReps = ExerciseProgressState(
            exerciseId = benchPress.id,
            currentWeightKg = 40.0,
            targetReps = 12,
            targetSets = 3
        )
        val topDecision = overloadEngine.evaluateSession(
            exercise = benchPress,
            currentState = atTopReps,
            completedSets = 3,
            completedRepsPerSet = listOf(12, 12, 12),
            fatigueRating = 3,
            repRangeMin = 8,
            repRangeMax = 12
        )
        assertEquals(OverloadActionType.WEIGHT_INCREASE_DOUBLE_PROGRESSION, topDecision.actionType)
        assertEquals(42.5, topDecision.updatedState.currentWeightKg, 0.01)
        assertEquals(8, topDecision.updatedState.targetReps)

        // 2. Two consecutive low-fatigue sessions (fatigue 1-2) -> accelerated weight increase
        val firstEasy = overloadEngine.evaluateSession(
            exercise = benchPress,
            currentState = ExerciseProgressState(benchPress.id, currentWeightKg = 42.5, targetReps = 8, targetSets = 3),
            completedSets = 3,
            completedRepsPerSet = listOf(8, 8, 8),
            fatigueRating = 2
        )
        assertEquals(1, firstEasy.updatedState.consecutiveLowFatigueCount)

        val secondEasy = overloadEngine.evaluateSession(
            exercise = benchPress,
            currentState = firstEasy.updatedState,
            completedSets = 3,
            completedRepsPerSet = listOf(10, 10, 10),
            fatigueRating = 1
        )
        assertEquals(OverloadActionType.ACCELERATED_WEIGHT_INCREASE, secondEasy.actionType)
        assertEquals(45.0, secondEasy.updatedState.currentWeightKg, 0.01)
        assertEquals(0, secondEasy.updatedState.consecutiveLowFatigueCount)

        // 3. Two consecutive max-fatigue sessions (fatigue 5) -> Deload (-10% weight)
        val firstMax = overloadEngine.evaluateSession(
            exercise = benchPress,
            currentState = ExerciseProgressState(benchPress.id, currentWeightKg = 50.0, targetReps = 10, targetSets = 4),
            completedSets = 4,
            completedRepsPerSet = listOf(9, 8, 8, 7),
            fatigueRating = 5
        )
        assertEquals(1, firstMax.updatedState.consecutiveMaxFatigueCount)

        val secondMax = overloadEngine.evaluateSession(
            exercise = benchPress,
            currentState = firstMax.updatedState,
            completedSets = 4,
            completedRepsPerSet = listOf(8, 8, 7, 7),
            fatigueRating = 5
        )
        assertEquals(OverloadActionType.DELOAD_REDUCTION, secondMax.actionType)
        assertTrue(secondMax.updatedState.isDeloadWeek)
        assertEquals(45.0, secondMax.updatedState.currentWeightKg, 0.01)
    }

    @Test
    fun homeProgressionAdvancesActiveRestVolumeAndLeverageChain() {
        val kneePushup = homeCatalog.first { it.id == "home_push_03" } // progressionOrder 3 in home_pushup_chain
        val standardPushup = homeCatalog.first { it.id == "home_push_04" } // progressionOrder 4

        val week1 = ExerciseProgressState(
            exerciseId = kneePushup.id,
            targetReps = 10,
            targetSets = 3,
            targetWorkSeconds = 40,
            targetRestSeconds = 20,
            activeRestEnabled = false,
            progressionWeek = 1
        )

        // Week 1 -> Week 2 unlocks active rest
        val w2Decision = overloadEngine.evaluateSession(
            exercise = kneePushup,
            currentState = week1,
            completedSets = 3,
            completedRepsPerSet = listOf(10, 10, 10),
            fatigueRating = 3,
            availableCatalog = homeCatalog
        )
        assertEquals(OverloadActionType.HOME_ACTIVE_REST_UNLOCKED, w2Decision.actionType)
        assertTrue(w2Decision.updatedState.activeRestEnabled)
        assertEquals(2, w2Decision.updatedState.progressionWeek)

        // Week 2 -> Week 3 increases volume (+reps / +seconds)
        val w3Decision = overloadEngine.evaluateSession(
            exercise = kneePushup,
            currentState = w2Decision.updatedState,
            completedSets = 3,
            completedRepsPerSet = listOf(10, 10, 10),
            fatigueRating = 3,
            availableCatalog = homeCatalog
        )
        assertEquals(OverloadActionType.HOME_VOLUME_INCREASE, w3Decision.actionType)
        assertEquals(12, w3Decision.updatedState.targetReps)
        assertEquals(45, w3Decision.updatedState.targetWorkSeconds)

        // Week 3+ -> Leverage upgrade to next progressionOrder
        val upgradeDecision = overloadEngine.evaluateSession(
            exercise = kneePushup,
            currentState = w3Decision.updatedState,
            completedSets = 3,
            completedRepsPerSet = listOf(12, 12, 12),
            fatigueRating = 3,
            availableCatalog = homeCatalog
        )
        assertEquals(OverloadActionType.HOME_LEVERAGE_UPGRADE, upgradeDecision.actionType)
        assertEquals(standardPushup.id, upgradeDecision.nextExerciseId)
    }

    @Test
    fun swapEngineReturnsUpTo3EquivalentAlternativesWithoutAlteringDuration() {
        val gymProfile = baseGymProfile(minutes = 45, level = ExperienceLevel.INTERMEDIO)
        val dayPlan = planGenerator.generateWeeklyPlan(gymProfile, fullCatalog).trainingDays.first()
        val targetExercise = dayPlan.mainBlock.first().exercise
        val currentIds = (dayPlan.warmup + dayPlan.mainBlock + dayPlan.metabolicBlock + dayPlan.cooldown)
            .map { it.exercise.id }
            .toSet()

        val alternatives = swapEngine.findSwapAlternatives(
            exerciseToReplace = targetExercise,
            currentSessionExerciseIds = currentIds,
            profile = gymProfile,
            catalog = fullCatalog,
            maxResults = 3
        )

        assertTrue("Expected at least 1 swap option for ${targetExercise.id}", alternatives.isNotEmpty())
        assertTrue(alternatives.size <= 3)
        alternatives.forEach { alt ->
            assertEquals(targetExercise.swapGroup, alt.swapGroup)
            assertEquals(targetExercise.environment, alt.environment)
            assertFalse(alt.id in currentIds)
        }

        val swappedPlan = swapEngine.swapExerciseInPlan(
            dayPlan = dayPlan,
            exerciseIdToReplace = targetExercise.id,
            replacement = alternatives.first(),
            profile = gymProfile,
            startingWeightCalculator = weightCalculator
        )
        assertEquals(dayPlan.totalMinutes, swappedPlan.totalMinutes)
        assertEquals(dayPlan.mainBlock.size, swappedPlan.mainBlock.size)
        assertEquals(alternatives.first().id, swappedPlan.mainBlock.first().exercise.id)
        assertNotNull(swappedPlan.mainBlock.first().suggestedWeightKg)
    }

    private fun baseGymProfile(
        sex: BiologicalSex = BiologicalSex.MASCULINO,
        age: Int = 28,
        weight: Double = 75.0,
        goal: TrainingGoal = TrainingGoal.GANAR_MASA,
        level: ExperienceLevel = ExperienceLevel.INTERMEDIO,
        days: Int = 4,
        minutes: Int = 45
    ) = EngineUserProfile(
        uid = "test_user",
        biologicalSex = sex,
        ageYears = age,
        bodyWeightKg = weight,
        goal = goal,
        experienceLevel = level,
        environment = TrainingEnvironment.GIMNASIO,
        daysPerWeek = days,
        sessionMinutes = minutes
    )
}
