package com.example.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ExerciseEnvironment {
    @SerialName("HOME")
    HOME,

    @SerialName("GYM")
    GYM
}

@Serializable
enum class ExercisePhase {
    @SerialName("WARMUP")
    WARMUP,

    @SerialName("MAIN")
    MAIN,

    @SerialName("METABOLIC")
    METABOLIC,

    @SerialName("COOLDOWN")
    COOLDOWN
}

@Serializable
enum class MuscleGroup(val displayNameEs: String) {
    @SerialName("CHEST")
    CHEST("Pecho"),

    @SerialName("BACK")
    BACK("Espalda"),

    @SerialName("SHOULDERS")
    SHOULDERS("Hombros"),

    @SerialName("BICEPS")
    BICEPS("Bíceps"),

    @SerialName("TRICEPS")
    TRICEPS("Tríceps"),

    @SerialName("QUADS")
    QUADS("Cuádriceps"),

    @SerialName("HAMSTRINGS")
    HAMSTRINGS("Isquiosurales"),

    @SerialName("GLUTES")
    GLUTES("Glúteos"),

    @SerialName("CALVES")
    CALVES("Gemelos"),

    @SerialName("CORE")
    CORE("Zona Media"),

    @SerialName("FULL_BODY")
    FULL_BODY("Cuerpo Completo")
}

@Serializable
enum class EquipmentType(val displayNameEs: String) {
    // Casa y generales
    @SerialName("BODYWEIGHT")
    BODYWEIGHT("Peso corporal"),

    @SerialName("CHAIR_BENCH")
    CHAIR_BENCH("Silla / banco estable"),

    @SerialName("BACKPACK")
    BACKPACK("Mochila con peso"),

    @SerialName("WATER_BOTTLES")
    WATER_BOTTLES("Botellas / garrafas"),

    @SerialName("RESISTANCE_BAND")
    RESISTANCE_BAND("Banda elástica"),

    @SerialName("DUMBBELLS")
    DUMBBELLS("Mancuernas"),

    @SerialName("WALL")
    WALL("Pared libre"),

    @SerialName("FLOOR_MAT")
    FLOOR_MAT("Tapete o suelo"),

    // Gimnasio universal (95% de gimnasios)
    @SerialName("BARBELL")
    BARBELL("Barra olímpica"),

    @SerialName("BENCH")
    BENCH("Banco plano / inclinado"),

    @SerialName("SQUAT_RACK")
    SQUAT_RACK("Rack de sentadillas"),

    @SerialName("LEG_PRESS")
    LEG_PRESS("Prensa de piernas 45°"),

    @SerialName("LEG_EXTENSION")
    LEG_EXTENSION("Extensión de cuádriceps"),

    @SerialName("LEG_CURL")
    LEG_CURL("Curl femoral"),

    @SerialName("CABLE_MACHINE")
    CABLE_MACHINE("Polea alta / baja"),

    @SerialName("PEC_DECK")
    PEC_DECK("Máquina Pec Deck"),

    @SerialName("PULL_UP_DIP_STATION")
    PULL_UP_DIP_STATION("Barra dominadas / fondos"),

    @SerialName("CALF_MACHINE")
    CALF_MACHINE("Máquina de gemelos"),

    @SerialName("SMITH_MACHINE")
    SMITH_MACHINE("Máquina Smith");

    fun isSatisfiedBy(availableHomeEquipment: Set<HomeEquipmentItem>): Boolean {
        return when (this) {
            BODYWEIGHT, WALL, FLOOR_MAT -> true
            CHAIR_BENCH -> HomeEquipmentItem.SILLA_BANCO in availableHomeEquipment
            BACKPACK -> HomeEquipmentItem.MOCHILA_PESO in availableHomeEquipment
            WATER_BOTTLES -> HomeEquipmentItem.BOTELLAS_GARRAFAS in availableHomeEquipment
            RESISTANCE_BAND -> HomeEquipmentItem.BANDAS_ELASTICAS in availableHomeEquipment
            DUMBBELLS -> HomeEquipmentItem.MANCUERNAS in availableHomeEquipment
            BARBELL, BENCH, SQUAT_RACK, LEG_PRESS, LEG_EXTENSION, LEG_CURL,
            CABLE_MACHINE, PEC_DECK, PULL_UP_DIP_STATION, CALF_MACHINE, SMITH_MACHINE -> false
        }
    }
}

@Serializable
enum class MovementPattern(val displayNameEs: String) {
    @SerialName("HORIZONTAL_PUSH")
    HORIZONTAL_PUSH("Empuje horizontal"),

    @SerialName("VERTICAL_PUSH")
    VERTICAL_PUSH("Empuje vertical"),

    @SerialName("HORIZONTAL_PULL")
    HORIZONTAL_PULL("Tracción horizontal"),

    @SerialName("VERTICAL_PULL")
    VERTICAL_PULL("Tracción vertical"),

    @SerialName("SQUAT")
    SQUAT("Patrón de sentadilla"),

    @SerialName("HINGE")
    HINGE("Bisagra de cadera"),

    @SerialName("LUNGE")
    LUNGE("Zancada / Unilateral"),

    @SerialName("CORE_STABILITY")
    CORE_STABILITY("Estabilidad de core"),

    @SerialName("CORE_FLEXION")
    CORE_FLEXION("Flexión / Rotación de core"),

    @SerialName("CARDIO_METABOLIC")
    CARDIO_METABOLIC("Metabólico / Cardio"),

    @SerialName("MOBILITY")
    MOBILITY("Movilidad articular"),

    @SerialName("STRETCH")
    STRETCH("Estiramiento")
}

@Serializable
enum class TrackingType {
    @SerialName("REPS")
    REPS,

    @SerialName("DURATION_SEC")
    DURATION_SEC
}

@Serializable
enum class CameraPosture {
    @SerialName("FRONT")
    FRONT,

    @SerialName("SIDE")
    SIDE
}

@Serializable
enum class PoseJoint {
    NOSE,
    LEFT_EAR,
    RIGHT_EAR,
    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    LEFT_ELBOW,
    RIGHT_ELBOW,
    LEFT_WRIST,
    RIGHT_WRIST,
    LEFT_HIP,
    RIGHT_HIP,
    LEFT_KNEE,
    RIGHT_KNEE,
    LEFT_ANKLE,
    RIGHT_ANKLE
}

@Serializable
data class PoseTrackingConfig(
    val jointA: PoseJoint,
    val jointB: PoseJoint,
    val jointC: PoseJoint,
    val downAngle: Int,
    val upAngle: Int,
    val cameraPosture: CameraPosture
)

@Serializable
data class ExerciseModel(
    val id: String,
    val name: String,
    val environment: ExerciseEnvironment,
    val phase: ExercisePhase,
    val muscleGroup: MuscleGroup,
    val movementPattern: MovementPattern,
    val difficulty: Int,
    val equipmentRequired: List<EquipmentType>,
    val progressionGroupId: String,
    val progressionOrder: Int,
    val swapGroup: String,
    val metValue: Double,
    val trackingType: TrackingType,
    val isUnilateral: Boolean,
    val mlKitConfig: PoseTrackingConfig,
    val shortInstruction: String,
    val animationTemplateId: String,
    // Campos de carga y anti-trampa para Modo Gimnasio (opcionales en Casa)
    val baseStrengthRatioMale: Double? = null,
    val baseStrengthRatioFemale: Double? = null,
    val minStartWeightKg: Double? = null,
    val weightIncrementKg: Double? = null,
    val minSecondsPerRep: Double? = null
) {
    fun canPerformAtHome(availableEquipment: Set<HomeEquipmentItem>): Boolean {
        return equipmentRequired.all { it.isSatisfiedBy(availableEquipment) }
    }
}
