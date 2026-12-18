package com.example.domain.engine

import com.example.domain.model.EquipmentType
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExercisePhase
import com.example.domain.model.ExperienceLevel
import com.example.domain.model.MovementPattern
import com.example.domain.model.MuscleGroup
import com.example.domain.model.TrackingType
import com.example.domain.model.TrainingEnvironment
import com.example.domain.model.TrainingGoal
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generador determinista de planes semanales, sesiones ajustadas a tiempo exacto
 * y micro-rutinas de rescate de 10 minutos (100% matemático, cero IA).
 */
@Singleton
class WorkoutPlanGenerator @Inject constructor(
    private val startingWeightCalculator: StartingWeightCalculator
) {

    fun selectScientificSplit(profile: EngineUserProfile): SplitType {
        val days = profile.daysPerWeek.coerceIn(3, 6)
        return when {
            days == 3 -> SplitType.FULL_BODY_ABC
            days == 4 && profile.goal == TrainingGoal.PERDER_PESO -> SplitType.FULL_BODY_ABC
            days == 4 -> SplitType.UPPER_LOWER
            else -> SplitType.PPL_HYBRID
        }
    }

    fun generateWeeklyPlan(
        profile: EngineUserProfile,
        catalog: List<ExerciseModel>,
        progressMap: Map<String, ExerciseProgressState> = emptyMap()
    ): WeeklyWorkoutPlan {
        val split = selectScientificSplit(profile)
        val daysCount = profile.daysPerWeek.coerceIn(3, 6)
        val eligible = filterEligibleExercises(profile, catalog)

        val templates = buildDayTemplates(split, daysCount, profile.goal)
        val days = templates.mapIndexed { idx, template ->
            buildDayWorkout(
                dayIndex = idx + 1,
                split = split,
                template = template,
                profile = profile,
                eligible = eligible,
                progressMap = progressMap
            )
        }

        val rationale = when (split) {
            SplitType.FULL_BODY_ABC ->
                "Full Body rotativo con 48h entre estímulos iguales para maximizar gasto calórico y frecuencia 2–3x semanal."
            SplitType.UPPER_LOWER ->
                "Torso/Pierna 4 días: frecuencia 2x por músculo con 48–72h de recuperación real entre bloques."
            SplitType.PPL_HYBRID ->
                if (daysCount == 5) {
                    "Push / Pull / Legs / Upper / Lower: doble estímulo semanal respetando ≥48h de descanso muscular."
                } else {
                    "Push / Pull / Legs x2 con 72h entre sesiones iguales y 1 día de recuperación activa."
                }
            SplitType.EXPRESS_RESCUE_10 -> "Modo rescate de 10 minutos."
        }

        return WeeklyWorkoutPlan(
            splitType = split,
            trainingDays = days,
            activeRecoveryDaysCount = (7 - daysCount).coerceAtLeast(1),
            rationaleEs = rationale
        )
    }

    fun generateTenMinuteRescueWorkout(
        profile: EngineUserProfile,
        catalog: List<ExerciseModel>,
        progressMap: Map<String, ExerciseProgressState> = emptyMap()
    ): WorkoutDayPlan {
        val homePool = catalog.filter { it.environment == ExerciseEnvironment.HOME }
        val simplePool = homePool.filter { ex ->
            ex.equipmentRequired.all { it == EquipmentType.BODYWEIGHT || it == EquipmentType.FLOOR_MAT }
        }.ifEmpty { filterEligibleExercises(profile, catalog) }

        val warmup = simplePool
            .filter { it.phase == ExercisePhase.WARMUP }
            .take(1)
            .map {
                PlannedExerciseSet(
                    exercise = it,
                    sets = 1,
                    targetReps = 10,
                    targetDurationSec = 90,
                    workSeconds = 90,
                    restSeconds = 30,
                    coachingNote = "2 min de movilidad para encender motores sin equipo."
                )
            }

        val pushPick = simplePool.firstOrNull {
            it.phase == ExercisePhase.MAIN && it.movementPattern == MovementPattern.HORIZONTAL_PUSH && it.difficulty <= 2
        }
        val legPick = simplePool.firstOrNull {
            it.phase == ExercisePhase.MAIN && it.movementPattern == MovementPattern.SQUAT && it.difficulty <= 2
        }
        val coreOrCardioPick = simplePool.firstOrNull {
            (it.phase == ExercisePhase.MAIN && it.muscleGroup == MuscleGroup.CORE) ||
                it.phase == ExercisePhase.METABOLIC
        }

        val mainCircuit = listOfNotNull(pushPick, legPick, coreOrCardioPick)
            .distinctBy { it.id }
            .take(3)
            .map { ex ->
                val state = progressMap[ex.id]
                PlannedExerciseSet(
                    exercise = ex,
                    sets = 2,
                    targetReps = state?.targetReps ?: 12,
                    targetDurationSec = 40,
                    workSeconds = 40,
                    restSeconds = 20,
                    activeRest = false,
                    suggestedWeightKg = null,
                    coachingNote = "Circuito exprés x2 rondas: 40s activos / 20s transición."
                )
            }

        val cooldown = simplePool
            .filter { it.phase == ExercisePhase.COOLDOWN }
            .take(1)
            .map {
                PlannedExerciseSet(
                    exercise = it,
                    sets = 1,
                    targetReps = 1,
                    targetDurationSec = 90,
                    workSeconds = 90,
                    restSeconds = 0,
                    coachingNote = "2 min de calma y respiración profunda."
                )
            }

        return WorkoutDayPlan(
            dayIndex = 0,
            splitType = SplitType.EXPRESS_RESCUE_10,
            dayTitle = "Rescate Exprés 10 min ⚡",
            targetMuscles = listOf(MuscleGroup.FULL_BODY, MuscleGroup.CORE),
            isActiveRecoveryDay = false,
            warmupMinutes = 2,
            mainMinutes = 6,
            metabolicMinutes = 0,
            cooldownMinutes = 2,
            totalMinutes = 10,
            warmup = warmup,
            mainBlock = mainCircuit,
            metabolicBlock = emptyList(),
            cooldown = cooldown,
            voltPointsMultiplier = 0.40,
            preservesStreakWithoutShield = true
        )
    }

    private fun filterEligibleExercises(
        profile: EngineUserProfile,
        catalog: List<ExerciseModel>
    ): List<ExerciseModel> {
        val envMatches = catalog.filter { it.environment == profile.catalogEnvironment }
        val equipmentFiltered = if (profile.environment == TrainingEnvironment.CASA) {
            envMatches.filter { it.canPerformAtHome(profile.availableHomeEquipment) }
        } else {
            envMatches
        }
        return equipmentFiltered.ifEmpty { envMatches }
    }

    private data class DayTemplate(
        val title: String,
        val patterns: List<MovementPattern>,
        val targetMuscles: List<MuscleGroup>,
        val preferHighCompound: Boolean = true
    )

    private fun buildDayTemplates(
        split: SplitType,
        daysCount: Int,
        goal: TrainingGoal
    ): List<DayTemplate> {
        return when (split) {
            SplitType.FULL_BODY_ABC -> {
                val base = listOf(
                    DayTemplate(
                        title = "Full Body A · Empuje y Cuádriceps",
                        patterns = listOf(
                            MovementPattern.SQUAT,
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.HORIZONTAL_PULL,
                            MovementPattern.VERTICAL_PUSH,
                            MovementPattern.CORE_STABILITY,
                            MovementPattern.HINGE,
                            MovementPattern.LUNGE
                        ),
                        targetMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.CORE)
                    ),
                    DayTemplate(
                        title = "Full Body B · Bisagra y Tracción",
                        patterns = listOf(
                            MovementPattern.HINGE,
                            MovementPattern.VERTICAL_PULL,
                            MovementPattern.VERTICAL_PUSH,
                            MovementPattern.LUNGE,
                            MovementPattern.CORE_FLEXION,
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.SQUAT
                        ),
                        targetMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.BACK, MuscleGroup.SHOULDERS)
                    ),
                    DayTemplate(
                        title = "Full Body C · Densidad y Core",
                        patterns = listOf(
                            MovementPattern.LUNGE,
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.VERTICAL_PULL,
                            MovementPattern.HINGE,
                            MovementPattern.CORE_STABILITY,
                            MovementPattern.HORIZONTAL_PULL,
                            MovementPattern.SQUAT
                        ),
                        targetMuscles = listOf(MuscleGroup.FULL_BODY, MuscleGroup.CHEST, MuscleGroup.GLUTES, MuscleGroup.CORE)
                    ),
                    DayTemplate(
                        title = if (goal == TrainingGoal.PERDER_PESO) {
                            "Full Body D · Circuito Metabólico"
                        } else {
                            "Full Body D · Acondicionamiento"
                        },
                        patterns = listOf(
                            MovementPattern.SQUAT,
                            MovementPattern.HORIZONTAL_PULL,
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.CORE_FLEXION,
                            MovementPattern.HINGE,
                            MovementPattern.VERTICAL_PUSH,
                            MovementPattern.LUNGE
                        ),
                        targetMuscles = listOf(MuscleGroup.FULL_BODY, MuscleGroup.CORE, MuscleGroup.QUADS)
                    )
                )
                base.take(daysCount)
            }
            SplitType.UPPER_LOWER -> listOf(
                DayTemplate(
                    title = "Torso A · Fuerza y Empuje",
                    patterns = listOf(
                        MovementPattern.HORIZONTAL_PUSH,
                        MovementPattern.HORIZONTAL_PULL,
                        MovementPattern.VERTICAL_PUSH,
                        MovementPattern.VERTICAL_PULL,
                        MovementPattern.HORIZONTAL_PUSH,
                        MovementPattern.CORE_STABILITY,
                        MovementPattern.HORIZONTAL_PULL
                    ),
                    targetMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS)
                ),
                DayTemplate(
                    title = "Pierna A · Cuádriceps y Core",
                    patterns = listOf(
                        MovementPattern.SQUAT,
                        MovementPattern.HINGE,
                        MovementPattern.LUNGE,
                        MovementPattern.SQUAT,
                        MovementPattern.CORE_FLEXION,
                        MovementPattern.HINGE,
                        MovementPattern.CORE_STABILITY
                    ),
                    targetMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES, MuscleGroup.CORE)
                ),
                DayTemplate(
                    title = "Torso B · Tracción y Hombro",
                    patterns = listOf(
                        MovementPattern.VERTICAL_PULL,
                        MovementPattern.VERTICAL_PUSH,
                        MovementPattern.HORIZONTAL_PULL,
                        MovementPattern.HORIZONTAL_PUSH,
                        MovementPattern.VERTICAL_PULL,
                        MovementPattern.CORE_FLEXION,
                        MovementPattern.VERTICAL_PUSH
                    ),
                    targetMuscles = listOf(MuscleGroup.BACK, MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.CHEST)
                ),
                DayTemplate(
                    title = "Pierna B · Glúteo e Isquios",
                    patterns = listOf(
                        MovementPattern.HINGE,
                        MovementPattern.LUNGE,
                        MovementPattern.SQUAT,
                        MovementPattern.HINGE,
                        MovementPattern.CORE_STABILITY,
                        MovementPattern.SQUAT,
                        MovementPattern.CORE_FLEXION
                    ),
                    targetMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS, MuscleGroup.QUADS, MuscleGroup.CORE)
                )
            )
            SplitType.PPL_HYBRID -> {
                val ppl5 = listOf(
                    DayTemplate(
                        title = "Push · Pecho, Hombro y Tríceps",
                        patterns = listOf(
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.VERTICAL_PUSH,
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.VERTICAL_PUSH,
                            MovementPattern.HORIZONTAL_PUSH,
                            MovementPattern.VERTICAL_PUSH,
                            MovementPattern.CORE_STABILITY
                        ),
                        targetMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS)
                    ),
                    DayTemplate(
                        title = "Pull · Espalda y Bíceps",
                        patterns = listOf(
                            MovementPattern.VERTICAL_PULL,
                            MovementPattern.HORIZONTAL_PULL,
                            MovementPattern.VERTICAL_PULL,
                            MovementPattern.HORIZONTAL_PULL,
                            MovementPattern.VERTICAL_PULL,
                            MovementPattern.HORIZONTAL_PULL,
                            MovementPattern.CORE_FLEXION
                        ),
                        targetMuscles = listOf(MuscleGroup.BACK, MuscleGroup.BICEPS, MuscleGroup.SHOULDERS)
                    ),
                    DayTemplate(
                        title = "Legs · Pierna Completa y Core",
                        patterns = listOf(
                            MovementPattern.SQUAT,
                            MovementPattern.HINGE,
                            MovementPattern.LUNGE,
                            MovementPattern.HINGE,
                            MovementPattern.SQUAT,
                            MovementPattern.CORE_STABILITY,
                            MovementPattern.CORE_FLEXION
                        ),
                        targetMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES)
                    ),
                    DayTemplate(
                        title = if (daysCount == 5) "Upper · Torso Híbrido" else "Push B · Énfasis Hombro y Pecho",
                        patterns = if (daysCount == 5) {
                            listOf(
                                MovementPattern.HORIZONTAL_PUSH,
                                MovementPattern.VERTICAL_PULL,
                                MovementPattern.VERTICAL_PUSH,
                                MovementPattern.HORIZONTAL_PULL,
                                MovementPattern.HORIZONTAL_PUSH,
                                MovementPattern.VERTICAL_PULL,
                                MovementPattern.CORE_FLEXION
                            )
                        } else {
                            listOf(
                                MovementPattern.VERTICAL_PUSH,
                                MovementPattern.HORIZONTAL_PUSH,
                                MovementPattern.HORIZONTAL_PUSH,
                                MovementPattern.VERTICAL_PUSH,
                                MovementPattern.VERTICAL_PUSH,
                                MovementPattern.HORIZONTAL_PUSH,
                                MovementPattern.CORE_STABILITY
                            )
                        },
                        targetMuscles = if (daysCount == 5) {
                            listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS)
                        } else {
                            listOf(MuscleGroup.SHOULDERS, MuscleGroup.CHEST, MuscleGroup.TRICEPS)
                        }
                    ),
                    DayTemplate(
                        title = if (daysCount == 5) "Lower · Pierna e Isquios" else "Pull B · Espalda Densidad",
                        patterns = if (daysCount == 5) {
                            listOf(
                                MovementPattern.HINGE,
                                MovementPattern.SQUAT,
                                MovementPattern.LUNGE,
                                MovementPattern.HINGE,
                                MovementPattern.SQUAT,
                                MovementPattern.CORE_STABILITY,
                                MovementPattern.CORE_FLEXION
                            )
                        } else {
                            listOf(
                                MovementPattern.HORIZONTAL_PULL,
                                MovementPattern.VERTICAL_PULL,
                                MovementPattern.HORIZONTAL_PULL,
                                MovementPattern.VERTICAL_PULL,
                                MovementPattern.HORIZONTAL_PULL,
                                MovementPattern.VERTICAL_PULL,
                                MovementPattern.CORE_FLEXION
                            )
                        },
                        targetMuscles = if (daysCount == 5) {
                            listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.QUADS)
                        } else {
                            listOf(MuscleGroup.BACK, MuscleGroup.BICEPS, MuscleGroup.SHOULDERS)
                        }
                    ),
                    DayTemplate(
                        title = "Legs B · Glúteo, Cuádriceps y Gemelos",
                        patterns = listOf(
                            MovementPattern.LUNGE,
                            MovementPattern.HINGE,
                            MovementPattern.SQUAT,
                            MovementPattern.HINGE,
                            MovementPattern.SQUAT,
                            MovementPattern.CORE_FLEXION,
                            MovementPattern.CORE_STABILITY
                        ),
                        targetMuscles = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS, MuscleGroup.CALVES, MuscleGroup.CORE)
                    )
                )
                ppl5.take(daysCount)
            }
            SplitType.EXPRESS_RESCUE_10 -> emptyList()
        }
    }

    private data class TimeBudgetConfig(
        val warmupMinutes: Int,
        val warmupCount: Int,
        val mainCount: Int,
        val defaultSets: Int,
        val restSeconds: Int,
        val metabolicMinutes: Int,
        val cooldownMinutes: Int,
        val cooldownCount: Int
    )

    private fun resolveTimeBudget(sessionMinutes: Int, goal: TrainingGoal, level: ExperienceLevel): TimeBudgetConfig {
        return when (sessionMinutes) {
            20 -> TimeBudgetConfig(
                warmupMinutes = 3, warmupCount = 1,
                mainCount = 3, defaultSets = 3, restSeconds = 45,
                metabolicMinutes = 0,
                cooldownMinutes = 2, cooldownCount = 1
            )
            30 -> TimeBudgetConfig(
                warmupMinutes = 4, warmupCount = 2,
                mainCount = 4, defaultSets = if (level == ExperienceLevel.AVANZADO) 4 else 3, restSeconds = 60,
                metabolicMinutes = 0,
                cooldownMinutes = 3, cooldownCount = 2
            )
            60 -> TimeBudgetConfig(
                warmupMinutes = 7, warmupCount = 3,
                mainCount = if (level == ExperienceLevel.AVANZADO) 7 else 6,
                defaultSets = 4,
                restSeconds = if (goal == TrainingGoal.PERDER_PESO) 60 else 90,
                metabolicMinutes = 5,
                cooldownMinutes = 6, cooldownCount = 3
            )
            else -> TimeBudgetConfig( // 45 min default
                warmupMinutes = 5, warmupCount = 2,
                mainCount = 5,
                defaultSets = if (level == ExperienceLevel.PRINCIPIANTE) 3 else 4,
                restSeconds = if (goal == TrainingGoal.PERDER_PESO) 55 else 75,
                metabolicMinutes = if (goal == TrainingGoal.PERDER_PESO) 4 else 0,
                cooldownMinutes = 4, cooldownCount = 2
            )
        }
    }

    private fun buildDayWorkout(
        dayIndex: Int,
        split: SplitType,
        template: DayTemplate,
        profile: EngineUserProfile,
        eligible: List<ExerciseModel>,
        progressMap: Map<String, ExerciseProgressState>
    ): WorkoutDayPlan {
        val budget = resolveTimeBudget(profile.sessionMinutes, profile.goal, profile.experienceLevel)
        val usedIds = mutableSetOf<String>()

        val warmupList = selectWarmups(
            eligible = eligible,
            targetMuscles = template.targetMuscles,
            count = budget.warmupCount,
            dayOffset = dayIndex,
            usedIds = usedIds
        ).map { ex ->
            PlannedExerciseSet(
                exercise = ex,
                sets = 1,
                targetReps = 10,
                targetDurationSec = 45,
                workSeconds = 45,
                restSeconds = 15,
                coachingNote = "Activación articular controlada."
            )
        }

        val (repMin, repMax, defaultReps) = when (profile.goal) {
            TrainingGoal.GANAR_MASA -> Triple(8, 12, 10)
            TrainingGoal.PERDER_PESO -> Triple(12, 15, 12)
            TrainingGoal.MANTENER_SALUD -> Triple(10, 14, 12)
        }

        val mainCandidates = eligible.filter { it.phase == ExercisePhase.MAIN }
        val selectedMain = mutableListOf<ExerciseModel>()
        for (i in 0 until budget.mainCount) {
            val desiredPattern = template.patterns[i % template.patterns.size]
            val picked = pickBestExerciseForPattern(
                pool = mainCandidates,
                pattern = desiredPattern,
                preferredMuscles = template.targetMuscles,
                level = profile.experienceLevel,
                dayOffset = dayIndex + i,
                usedIds = usedIds,
                progressMap = progressMap
            )
            if (picked != null) {
                usedIds.add(picked.id)
                selectedMain.add(picked)
            }
        }

        val mainSets = selectedMain.map { ex ->
            val resolvedEx = resolveProgressionExercise(ex, eligible, progressMap)
            val state = progressMap[resolvedEx.id] ?: progressMap[ex.id]
            val setsCount = if (state?.isDeloadWeek == true) {
                (budget.defaultSets - 1).coerceAtLeast(2)
            } else {
                state?.targetSets ?: budget.defaultSets
            }
            val weightKg = if (profile.environment == TrainingEnvironment.GIMNASIO) {
                val base = state?.manualBaselineWeightKg
                    ?: state?.currentWeightKg?.takeIf { it > 0.0 }
                startingWeightCalculator.calculateInitialWeightKg(
                    exercise = resolvedEx,
                    profile = profile,
                    manualOverrideKg = base
                ).takeIf { it > 0.0 }
            } else {
                null
            }
            val targetReps = state?.targetReps ?: defaultReps
            val workSec = state?.targetWorkSeconds ?: 40
            val restSec = if (profile.environment == TrainingEnvironment.CASA) {
                state?.targetRestSeconds ?: if (budget.restSeconds <= 50) 20 else 30
            } else {
                budget.restSeconds
            }

            PlannedExerciseSet(
                exercise = resolvedEx,
                sets = setsCount,
                targetReps = if (resolvedEx.trackingType == TrackingType.REPS) targetReps else 1,
                targetDurationSec = if (resolvedEx.trackingType == TrackingType.DURATION_SEC) workSec else targetReps * 3,
                workSeconds = workSec,
                restSeconds = restSec,
                activeRest = state?.activeRestEnabled ?: false,
                repRangeMin = repMin,
                repRangeMax = repMax,
                suggestedWeightKg = weightKg,
                progressionWeek = state?.progressionWeek ?: 1,
                coachingNote = if (state?.isDeloadWeek == true) {
                    "Semana de descarga: prioriza técnica y recuperación."
                } else if (state?.activeRestEnabled == true && profile.environment == TrainingEnvironment.CASA) {
                    "Descanso activo: mantén marcha suave entre series."
                } else {
                    ""
                }
            )
        }

        val metabolicList = if (budget.metabolicMinutes > 0) {
            selectMetabolicBlock(eligible, dayIndex, usedIds).map { ex ->
                PlannedExerciseSet(
                    exercise = ex,
                    sets = 3,
                    targetReps = 15,
                    targetDurationSec = 40,
                    workSeconds = 40,
                    restSeconds = 20,
                    activeRest = profile.goal == TrainingGoal.PERDER_PESO,
                    suggestedWeightKg = null,
                    coachingNote = "Bloque metabólico final · Pulso alto."
                )
            }
        } else {
            emptyList()
        }

        val cooldownList = selectCooldowns(
            eligible = eligible,
            targetMuscles = template.targetMuscles,
            count = budget.cooldownCount,
            dayOffset = dayIndex,
            usedIds = usedIds
        ).map { ex ->
            PlannedExerciseSet(
                exercise = ex,
                sets = 1,
                targetReps = 1,
                targetDurationSec = 45,
                workSeconds = 45,
                restSeconds = 15,
                coachingNote = "Respira lento y suelta tensión muscular."
            )
        }

        val totalMinutes = profile.sessionMinutes.takeIf { it in setOf(20, 30, 45, 60) } ?: 45
        val mainMinutes = (totalMinutes - budget.warmupMinutes - budget.metabolicMinutes - budget.cooldownMinutes)
            .coerceAtLeast(10)

        return WorkoutDayPlan(
            dayIndex = dayIndex,
            splitType = split,
            dayTitle = template.title,
            targetMuscles = template.targetMuscles,
            isActiveRecoveryDay = false,
            warmupMinutes = budget.warmupMinutes,
            mainMinutes = mainMinutes,
            metabolicMinutes = budget.metabolicMinutes,
            cooldownMinutes = budget.cooldownMinutes,
            totalMinutes = totalMinutes,
            warmup = warmupList,
            mainBlock = mainSets,
            metabolicBlock = metabolicList,
            cooldown = cooldownList,
            voltPointsMultiplier = 1.0,
            preservesStreakWithoutShield = false
        )
    }

    private fun resolveProgressionExercise(
        candidate: ExerciseModel,
        eligible: List<ExerciseModel>,
        progressMap: Map<String, ExerciseProgressState>
    ): ExerciseModel {
        val unlockedId = progressMap.values
            .firstOrNull { it.exerciseId == candidate.id && it.activeProgressionExerciseId != null }
            ?.activeProgressionExerciseId
        return eligible.firstOrNull { it.id == unlockedId } ?: candidate
    }

    private fun pickBestExerciseForPattern(
        pool: List<ExerciseModel>,
        pattern: MovementPattern,
        preferredMuscles: List<MuscleGroup>,
        level: ExperienceLevel,
        dayOffset: Int,
        usedIds: Set<String>,
        progressMap: Map<String, ExerciseProgressState>
    ): ExerciseModel? {
        val available = pool.filter { it.id !in usedIds }
        val patternPool = available.filter { it.movementPattern == pattern }
            .ifEmpty { available }
        if (patternPool.isEmpty()) return null

        val maxDiff = when (level) {
            ExperienceLevel.PRINCIPIANTE -> 2
            ExperienceLevel.INTERMEDIO -> 3
            ExperienceLevel.AVANZADO -> 3
        }
        val preferredDiff = when (level) {
            ExperienceLevel.PRINCIPIANTE -> 1
            ExperienceLevel.INTERMEDIO -> 2
            ExperienceLevel.AVANZADO -> 3
        }

        val ranked = patternPool.sortedWith(
            compareBy<ExerciseModel>(
                { if (it.difficulty <= maxDiff) 0 else 1 },
                { if (it.muscleGroup in preferredMuscles) 0 else 1 },
                { kotlin.math.abs(it.difficulty - preferredDiff) },
                { if (progressMap.containsKey(it.id)) 0 else 1 },
                { it.progressionOrder }
            )
        )
        return ranked[dayOffset % minOf(ranked.size, 2)]
    }

    private fun selectWarmups(
        eligible: List<ExerciseModel>,
        targetMuscles: List<MuscleGroup>,
        count: Int,
        dayOffset: Int,
        usedIds: MutableSet<String>
    ): List<ExerciseModel> {
        val pool = eligible.filter { it.phase == ExercisePhase.WARMUP }
        if (pool.isEmpty()) return emptyList()
        val sorted = pool.sortedBy { if (it.muscleGroup in targetMuscles) 0 else 1 }
        return List(count) { idx ->
            val pick = sorted[(dayOffset + idx) % sorted.size]
            usedIds.add(pick.id)
            pick
        }.distinctBy { it.id }
    }

    private fun selectMetabolicBlock(
        eligible: List<ExerciseModel>,
        dayOffset: Int,
        usedIds: MutableSet<String>
    ): List<ExerciseModel> {
        val metabolicPool = eligible.filter {
            (it.phase == ExercisePhase.METABOLIC || (it.phase == ExercisePhase.MAIN && it.muscleGroup == MuscleGroup.CORE)) &&
                it.id !in usedIds
        }
        if (metabolicPool.isEmpty()) return emptyList()
        return listOfNotNull(
            metabolicPool.getOrNull(dayOffset % metabolicPool.size),
            metabolicPool.getOrNull((dayOffset + 1) % metabolicPool.size)
        ).distinctBy { it.id }.take(2).onEach { usedIds.add(it.id) }
    }

    private fun selectCooldowns(
        eligible: List<ExerciseModel>,
        targetMuscles: List<MuscleGroup>,
        count: Int,
        dayOffset: Int,
        usedIds: MutableSet<String>
    ): List<ExerciseModel> {
        val pool = eligible.filter { it.phase == ExercisePhase.COOLDOWN }
        if (pool.isEmpty()) return emptyList()
        val sorted = pool.sortedBy { if (it.muscleGroup in targetMuscles) 0 else 1 }
        return List(count) { idx ->
            val pick = sorted[(dayOffset + idx) % sorted.size]
            usedIds.add(pick.id)
            pick
        }.distinctBy { it.id }
    }
}
