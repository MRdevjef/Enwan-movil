package com.example.ui.animation

import androidx.compose.runtime.Immutable
import kotlin.math.abs

enum class RigViewAngle {
    SIDE,
    FRONT,
    ISOMETRIC_3_4
}

enum class RigPropType {
    NONE,
    FLOOR_MAT,
    BENCH_FLAT,
    BENCH_INCLINE,
    CHAIR_BENCH,
    WALL,
    PULLUP_BAR,
    DUMBBELLS,
    BARBELL_RACK,
    BARBELL_FLOOR,
    BACKPACK,
    RESISTANCE_BAND,
    CABLE_HIGH,
    CABLE_LOW,
    LEG_PRESS_45,
    LEG_MACHINE,
    PEC_DECK
}

@Immutable
data class JointPoint(
    val x: Float,
    val y: Float
) {
    operator fun plus(other: JointPoint) = JointPoint(x + other.x, y + other.y)
    operator fun minus(other: JointPoint) = JointPoint(x - other.x, y - other.y)
    operator fun times(scale: Float) = JointPoint(x * scale, y * scale)

    companion object {
        fun lerp(start: JointPoint, end: JointPoint, fraction: Float): JointPoint {
            val t = fraction.coerceIn(0f, 1f)
            return JointPoint(
                x = start.x + (end.x - start.x) * t,
                y = start.y + (end.y - start.y) * t
            )
        }
    }
}

/**
 * Rig anatómico normalizado (0f..1f) de 12 regiones articulares clave
 * (cabeza, cuello, hombros, codos, muñecas, cadera, rodillas y tobillos).
 */
@Immutable
data class RigPose(
    val head: JointPoint,
    val neck: JointPoint,
    val leftShoulder: JointPoint,
    val rightShoulder: JointPoint,
    val leftElbow: JointPoint,
    val rightElbow: JointPoint,
    val leftWrist: JointPoint,
    val rightWrist: JointPoint,
    val leftHip: JointPoint,
    val rightHip: JointPoint,
    val leftKnee: JointPoint,
    val rightKnee: JointPoint,
    val leftAnkle: JointPoint,
    val rightAnkle: JointPoint
) {
    companion object {
        fun lerp(start: RigPose, end: RigPose, t: Float): RigPose = RigPose(
            head = JointPoint.lerp(start.head, end.head, t),
            neck = JointPoint.lerp(start.neck, end.neck, t),
            leftShoulder = JointPoint.lerp(start.leftShoulder, end.leftShoulder, t),
            rightShoulder = JointPoint.lerp(start.rightShoulder, end.rightShoulder, t),
            leftElbow = JointPoint.lerp(start.leftElbow, end.leftElbow, t),
            rightElbow = JointPoint.lerp(start.rightElbow, end.rightElbow, t),
            leftWrist = JointPoint.lerp(start.leftWrist, end.leftWrist, t),
            rightWrist = JointPoint.lerp(start.rightWrist, end.rightWrist, t),
            leftHip = JointPoint.lerp(start.leftHip, end.leftHip, t),
            rightHip = JointPoint.lerp(start.rightHip, end.rightHip, t),
            leftKnee = JointPoint.lerp(start.leftKnee, end.leftKnee, t),
            rightKnee = JointPoint.lerp(start.rightKnee, end.rightKnee, t),
            leftAnkle = JointPoint.lerp(start.leftAnkle, end.leftAnkle, t),
            rightAnkle = JointPoint.lerp(start.rightAnkle, end.rightAnkle, t)
        )

        /** Constructor ergonómico para vistas de perfil (SIDE / ISOMETRIC_3_4) con ligero offset de profundidad. */
        fun side(
            head: JointPoint,
            neck: JointPoint,
            shoulder: JointPoint,
            elbow: JointPoint,
            wrist: JointPoint,
            hip: JointPoint,
            knee: JointPoint,
            ankle: JointPoint,
            farShoulder: JointPoint = shoulder + JointPoint(0.02f, -0.01f),
            farElbow: JointPoint = elbow + JointPoint(0.025f, -0.012f),
            farWrist: JointPoint = wrist + JointPoint(0.025f, -0.012f),
            farHip: JointPoint = hip + JointPoint(0.018f, -0.008f),
            farKnee: JointPoint = knee + JointPoint(0.025f, -0.01f),
            farAnkle: JointPoint = ankle + JointPoint(0.025f, -0.008f)
        ): RigPose = RigPose(
            head = head,
            neck = neck,
            leftShoulder = shoulder,
            rightShoulder = farShoulder,
            leftElbow = elbow,
            rightElbow = farElbow,
            leftWrist = wrist,
            rightWrist = farWrist,
            leftHip = hip,
            rightHip = farHip,
            leftKnee = knee,
            rightKnee = farKnee,
            leftAnkle = ankle,
            rightAnkle = farAnkle
        )

        /** Constructor simétrico para vista FRONT (x refleja alrededor de centerX = 0.50f). */
        fun symmetric(
            headY: Float,
            neckY: Float,
            shoulderOffset: JointPoint,
            elbowOffset: JointPoint,
            wristOffset: JointPoint,
            hipOffset: JointPoint,
            kneeOffset: JointPoint,
            ankleOffset: JointPoint,
            centerX: Float = 0.50f
        ): RigPose = RigPose(
            head = JointPoint(centerX, headY),
            neck = JointPoint(centerX, neckY),
            leftShoulder = JointPoint(centerX - shoulderOffset.x, shoulderOffset.y),
            rightShoulder = JointPoint(centerX + shoulderOffset.x, shoulderOffset.y),
            leftElbow = JointPoint(centerX - elbowOffset.x, elbowOffset.y),
            rightElbow = JointPoint(centerX + elbowOffset.x, elbowOffset.y),
            leftWrist = JointPoint(centerX - wristOffset.x, wristOffset.y),
            rightWrist = JointPoint(centerX + wristOffset.x, wristOffset.y),
            leftHip = JointPoint(centerX - hipOffset.x, hipOffset.y),
            rightHip = JointPoint(centerX + hipOffset.x, hipOffset.y),
            leftKnee = JointPoint(centerX - kneeOffset.x, kneeOffset.y),
            rightKnee = JointPoint(centerX + kneeOffset.x, kneeOffset.y),
            leftAnkle = JointPoint(centerX - ankleOffset.x, ankleOffset.y),
            rightAnkle = JointPoint(centerX + ankleOffset.x, ankleOffset.y)
        )
    }
}

@Immutable
data class MotionArrow(
    val start: JointPoint,
    val end: JointPoint,
    val bidirectional: Boolean = false
)

@Immutable
data class KeyframePose(
    val timeFraction: Float,
    val pose: RigPose,
    val phaseLabel: String,
    val effortArrow: MotionArrow? = null
)

@Immutable
data class SampledFrame(
    val pose: RigPose,
    val phaseLabel: String,
    val effortArrow: MotionArrow?,
    val segmentProgress: Float
)

@Immutable
data class ExerciseAnimationSpec(
    val templateId: String,
    val masterTemplate: MasterMotionTemplate,
    val viewAngle: RigViewAngle,
    val cycleDurationMs: Int,
    val propType: RigPropType,
    val keyframes: List<KeyframePose>
) {
    fun sampleAt(cycleFraction: Float): SampledFrame {
        require(keyframes.isNotEmpty()) { "ExerciseAnimationSpec must have at least 1 keyframe" }
        val normalized = ((cycleFraction % 1f) + 1f) % 1f
        val sorted = keyframes.sortedBy { it.timeFraction }

        var prev = sorted.first()
        var next = sorted.last()
        var localT = 0f

        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (normalized >= a.timeFraction && normalized <= b.timeFraction) {
                prev = a
                next = b
                val span = (b.timeFraction - a.timeFraction).coerceAtLeast(0.0001f)
                localT = ((normalized - a.timeFraction) / span).coerceIn(0f, 1f)
                break
            }
        }

        val easedT = fastOutSlowIn(localT)
        val interpolatedPose = RigPose.lerp(prev.pose, next.pose, easedT)
        val activeFrame = if (localT < 0.65f) prev else next
        return SampledFrame(
            pose = interpolatedPose,
            phaseLabel = activeFrame.phaseLabel,
            effortArrow = activeFrame.effortArrow ?: prev.effortArrow ?: next.effortArrow,
            segmentProgress = easedT
        )
    }

    companion object {
        /** Curva FastOutSlowIn estándar (0.4, 0.0, 0.2, 1.0) en Kotlin puro. */
        fun fastOutSlowIn(x: Float): Float {
            val clamped = x.coerceIn(0f, 1f)
            if (clamped == 0f || clamped == 1f) return clamped
            var lo = 0f
            var hi = 1f
            var t = clamped
            repeat(12) {
                t = (lo + hi) * 0.5f
                val bx = cubicBezier(0.4f, 0.2f, t)
                if (abs(bx - clamped) < 0.0005f) return@repeat
                if (bx < clamped) lo = t else hi = t
            }
            return cubicBezier(0.0f, 1.0f, t).coerceIn(0f, 1f)
        }

        private fun cubicBezier(p1: Float, p2: Float, t: Float): Float {
            val u = 1f - t
            return 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t
        }
    }
}

/**
 * 35 plantillas biomecánicas maestras que cubren los 120 ejercicios de Casa y Gimnasio.
 */
enum class MasterMotionTemplate {
    SQUAT,
    BULGARIAN_SPLIT_SQUAT,
    LUNGE,
    PISTOL_SQUAT,
    DEADLIFT_HINGE,
    GLUTE_BRIDGE_THRUST,
    LEG_PRESS,
    LEG_EXTENSION,
    LEG_CURL,
    CALF_RAISE,
    WALL_PUSHUP_INCLINE,
    FLOOR_PUSHUP,
    BENCH_PRESS,
    PEC_FLY,
    DIPS,
    SHOULDER_PRESS,
    LATERAL_FRONT_RAISE,
    PULL_DOWN_UP,
    BENT_OVER_ROW,
    SEATED_CABLE_ROW,
    BICEPS_CURL,
    TRICEPS_CABLE,
    PLANK_STABILITY,
    SIDE_PLANK,
    MOUNTAIN_CLIMBER,
    CRUNCH_BICYCLE,
    LEG_RAISE,
    DEAD_BUG_HOLLOW,
    SUPERMAN_HOLD,
    JUMPING_JACKS,
    BURPEE_CARDIO,
    HIGH_KNEES_SKATERS,
    SHOULDER_MOBILITY,
    SPINE_HIP_MOBILITY,
    STRETCH_HOLD
}

private data class TemplateBinding(
    val master: MasterMotionTemplate,
    val prop: RigPropType,
    val angleOverride: RigViewAngle? = null,
    val durationOverrideMs: Int? = null
)

object ExerciseKeyframesRegistry {

    private val bindings: Map<String, TemplateBinding> = mapOf(
        // === CALENTAMIENTO CASA ===
        "anim_shoulder_circles" to TemplateBinding(MasterMotionTemplate.SHOULDER_MOBILITY, RigPropType.NONE),
        "anim_wall_angels" to TemplateBinding(MasterMotionTemplate.SHOULDER_MOBILITY, RigPropType.WALL),
        "anim_cat_camel" to TemplateBinding(MasterMotionTemplate.SPINE_HIP_MOBILITY, RigPropType.FLOOR_MAT),
        "anim_quad_thoracic_rot" to TemplateBinding(MasterMotionTemplate.SPINE_HIP_MOBILITY, RigPropType.FLOOR_MAT),
        "anim_hip_90_90" to TemplateBinding(MasterMotionTemplate.SPINE_HIP_MOBILITY, RigPropType.FLOOR_MAT),
        "anim_worlds_greatest_stretch" to TemplateBinding(MasterMotionTemplate.LUNGE, RigPropType.FLOOR_MAT, durationOverrideMs = 3600),
        "anim_leg_swings" to TemplateBinding(MasterMotionTemplate.LEG_CURL, RigPropType.WALL, durationOverrideMs = 2600),
        "anim_ankle_prying_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.NONE, durationOverrideMs = 3200),

        // === EMPUJE CASA ===
        "anim_wall_pushup" to TemplateBinding(MasterMotionTemplate.WALL_PUSHUP_INCLINE, RigPropType.WALL),
        "anim_incline_pushup" to TemplateBinding(MasterMotionTemplate.WALL_PUSHUP_INCLINE, RigPropType.CHAIR_BENCH),
        "anim_knee_pushup" to TemplateBinding(MasterMotionTemplate.FLOOR_PUSHUP, RigPropType.FLOOR_MAT),
        "anim_standard_pushup" to TemplateBinding(MasterMotionTemplate.FLOOR_PUSHUP, RigPropType.FLOOR_MAT),
        "anim_diamond_pushup" to TemplateBinding(MasterMotionTemplate.FLOOR_PUSHUP, RigPropType.FLOOR_MAT, angleOverride = RigViewAngle.ISOMETRIC_3_4),
        "anim_decline_pushup" to TemplateBinding(MasterMotionTemplate.FLOOR_PUSHUP, RigPropType.CHAIR_BENCH),
        "anim_archer_pushup" to TemplateBinding(MasterMotionTemplate.FLOOR_PUSHUP, RigPropType.FLOOR_MAT, angleOverride = RigViewAngle.FRONT),
        "anim_pike_pushup" to TemplateBinding(MasterMotionTemplate.SHOULDER_PRESS, RigPropType.FLOOR_MAT, angleOverride = RigViewAngle.SIDE),
        "anim_chair_dips" to TemplateBinding(MasterMotionTemplate.DIPS, RigPropType.CHAIR_BENCH),
        "anim_bottle_shoulder_press" to TemplateBinding(MasterMotionTemplate.SHOULDER_PRESS, RigPropType.DUMBBELLS),

        // === TRACCIÓN CASA ===
        "anim_prone_w_pulls" to TemplateBinding(MasterMotionTemplate.SUPERMAN_HOLD, RigPropType.FLOOR_MAT),
        "anim_band_lat_pulldown" to TemplateBinding(MasterMotionTemplate.PULL_DOWN_UP, RigPropType.RESISTANCE_BAND),
        "anim_band_seated_row" to TemplateBinding(MasterMotionTemplate.SEATED_CABLE_ROW, RigPropType.RESISTANCE_BAND),
        "anim_backpack_bent_row" to TemplateBinding(MasterMotionTemplate.BENT_OVER_ROW, RigPropType.BACKPACK),
        "anim_backpack_single_row" to TemplateBinding(MasterMotionTemplate.BENT_OVER_ROW, RigPropType.BACKPACK),
        "anim_backpack_biceps_curl" to TemplateBinding(MasterMotionTemplate.BICEPS_CURL, RigPropType.BACKPACK),
        "anim_bottle_biceps_curl" to TemplateBinding(MasterMotionTemplate.BICEPS_CURL, RigPropType.DUMBBELLS),
        "anim_bear_shoulder_taps" to TemplateBinding(MasterMotionTemplate.PLANK_STABILITY, RigPropType.FLOOR_MAT),

        // === TREN INFERIOR CASA ===
        "anim_box_squat_chair" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.CHAIR_BENCH),
        "anim_air_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.NONE),
        "anim_sumo_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.NONE, angleOverride = RigViewAngle.FRONT),
        "anim_bulgarian_split_squat" to TemplateBinding(MasterMotionTemplate.BULGARIAN_SPLIT_SQUAT, RigPropType.CHAIR_BENCH),
        "anim_assisted_pistol_squat" to TemplateBinding(MasterMotionTemplate.PISTOL_SQUAT, RigPropType.CHAIR_BENCH),
        "anim_reverse_lunge" to TemplateBinding(MasterMotionTemplate.LUNGE, RigPropType.NONE),
        "anim_backpack_lunge" to TemplateBinding(MasterMotionTemplate.LUNGE, RigPropType.BACKPACK),
        "anim_wall_sit" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.WALL, durationOverrideMs = 3600),
        "anim_glute_bridge" to TemplateBinding(MasterMotionTemplate.GLUTE_BRIDGE_THRUST, RigPropType.FLOOR_MAT),
        "anim_single_leg_hip_thrust" to TemplateBinding(MasterMotionTemplate.GLUTE_BRIDGE_THRUST, RigPropType.CHAIR_BENCH),
        "anim_backpack_rdl" to TemplateBinding(MasterMotionTemplate.DEADLIFT_HINGE, RigPropType.BACKPACK),
        "anim_band_rdl" to TemplateBinding(MasterMotionTemplate.DEADLIFT_HINGE, RigPropType.RESISTANCE_BAND),
        "anim_band_monster_walk" to TemplateBinding(MasterMotionTemplate.SIDE_PLANK, RigPropType.RESISTANCE_BAND, angleOverride = RigViewAngle.FRONT),
        "anim_calf_raise" to TemplateBinding(MasterMotionTemplate.CALF_RAISE, RigPropType.WALL),

        // === CORE CASA ===
        "anim_high_plank" to TemplateBinding(MasterMotionTemplate.PLANK_STABILITY, RigPropType.FLOOR_MAT),
        "anim_side_plank" to TemplateBinding(MasterMotionTemplate.SIDE_PLANK, RigPropType.FLOOR_MAT),
        "anim_dead_bug" to TemplateBinding(MasterMotionTemplate.DEAD_BUG_HOLLOW, RigPropType.FLOOR_MAT),
        "anim_hollow_boat_hold" to TemplateBinding(MasterMotionTemplate.DEAD_BUG_HOLLOW, RigPropType.FLOOR_MAT, durationOverrideMs = 3600),
        "anim_bicycle_crunch" to TemplateBinding(MasterMotionTemplate.CRUNCH_BICYCLE, RigPropType.FLOOR_MAT),
        "anim_lying_leg_raises" to TemplateBinding(MasterMotionTemplate.LEG_RAISE, RigPropType.FLOOR_MAT),
        "anim_mountain_climbers" to TemplateBinding(MasterMotionTemplate.MOUNTAIN_CLIMBER, RigPropType.FLOOR_MAT),
        "anim_superman_hold" to TemplateBinding(MasterMotionTemplate.SUPERMAN_HOLD, RigPropType.FLOOR_MAT),

        // === METABÓLICO CASA ===
        "anim_jumping_jacks" to TemplateBinding(MasterMotionTemplate.JUMPING_JACKS, RigPropType.NONE),
        "anim_high_knees" to TemplateBinding(MasterMotionTemplate.HIGH_KNEES_SKATERS, RigPropType.NONE),
        "anim_lateral_skaters" to TemplateBinding(MasterMotionTemplate.HIGH_KNEES_SKATERS, RigPropType.NONE, angleOverride = RigViewAngle.FRONT),
        "anim_inchworm_walk" to TemplateBinding(MasterMotionTemplate.BURPEE_CARDIO, RigPropType.FLOOR_MAT),
        "anim_step_burpee" to TemplateBinding(MasterMotionTemplate.BURPEE_CARDIO, RigPropType.FLOOR_MAT),
        "anim_jump_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.NONE, durationOverrideMs = 2600),

        // === ENFRIAMIENTO CASA ===
        "anim_childs_pose" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.FLOOR_MAT),
        "anim_pec_wall_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.WALL, angleOverride = RigViewAngle.FRONT),
        "anim_overhead_tricep_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.NONE, angleOverride = RigViewAngle.FRONT),
        "anim_kneeling_hip_flexor_stretch" to TemplateBinding(MasterMotionTemplate.LUNGE, RigPropType.FLOOR_MAT, durationOverrideMs = 3800),
        "anim_seated_hamstring_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.FLOOR_MAT),
        "anim_figure_four_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.FLOOR_MAT),

        // === CALENTAMIENTO GIMNASIO ===
        "anim_gym_external_rotation" to TemplateBinding(MasterMotionTemplate.LATERAL_FRONT_RAISE, RigPropType.DUMBBELLS, durationOverrideMs = 2800),
        "anim_gym_bar_pass_through" to TemplateBinding(MasterMotionTemplate.SHOULDER_MOBILITY, RigPropType.BARBELL_FLOOR),
        "anim_gym_cable_face_pull" to TemplateBinding(MasterMotionTemplate.SEATED_CABLE_ROW, RigPropType.CABLE_HIGH),
        "anim_gym_rack_squat_pry" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.BARBELL_RACK, durationOverrideMs = 3600),
        "anim_gym_good_morning" to TemplateBinding(MasterMotionTemplate.DEADLIFT_HINGE, RigPropType.BARBELL_RACK),
        "anim_gym_press_ankle_prep" to TemplateBinding(MasterMotionTemplate.LEG_PRESS, RigPropType.LEG_PRESS_45, durationOverrideMs = 2800),

        // === EMPUJE GIMNASIO ===
        "anim_gym_barbell_bench" to TemplateBinding(MasterMotionTemplate.BENCH_PRESS, RigPropType.BARBELL_RACK),
        "anim_gym_db_flat_press" to TemplateBinding(MasterMotionTemplate.BENCH_PRESS, RigPropType.DUMBBELLS),
        "anim_gym_db_incline_press" to TemplateBinding(MasterMotionTemplate.BENCH_PRESS, RigPropType.BENCH_INCLINE),
        "anim_gym_smith_incline" to TemplateBinding(MasterMotionTemplate.BENCH_PRESS, RigPropType.BENCH_INCLINE),
        "anim_gym_pec_deck" to TemplateBinding(MasterMotionTemplate.PEC_FLY, RigPropType.PEC_DECK),
        "anim_gym_cable_crossover" to TemplateBinding(MasterMotionTemplate.PEC_FLY, RigPropType.CABLE_HIGH),
        "anim_gym_parallel_dips" to TemplateBinding(MasterMotionTemplate.DIPS, RigPropType.PULLUP_BAR),
        "anim_gym_barbell_ohp" to TemplateBinding(MasterMotionTemplate.SHOULDER_PRESS, RigPropType.BARBELL_RACK),
        "anim_gym_db_shoulder_press" to TemplateBinding(MasterMotionTemplate.SHOULDER_PRESS, RigPropType.DUMBBELLS),
        "anim_gym_db_lateral_raise" to TemplateBinding(MasterMotionTemplate.LATERAL_FRONT_RAISE, RigPropType.DUMBBELLS),
        "anim_gym_cable_tricep_pushdown" to TemplateBinding(MasterMotionTemplate.TRICEPS_CABLE, RigPropType.CABLE_HIGH),
        "anim_gym_cable_overhead_tricep" to TemplateBinding(MasterMotionTemplate.TRICEPS_CABLE, RigPropType.CABLE_HIGH, durationOverrideMs = 3000),

        // === TRACCIÓN GIMNASIO ===
        "anim_gym_pullups" to TemplateBinding(MasterMotionTemplate.PULL_DOWN_UP, RigPropType.PULLUP_BAR),
        "anim_gym_lat_pulldown_wide" to TemplateBinding(MasterMotionTemplate.PULL_DOWN_UP, RigPropType.CABLE_HIGH),
        "anim_gym_lat_pulldown_close" to TemplateBinding(MasterMotionTemplate.PULL_DOWN_UP, RigPropType.CABLE_HIGH),
        "anim_gym_barbell_row" to TemplateBinding(MasterMotionTemplate.BENT_OVER_ROW, RigPropType.BARBELL_FLOOR),
        "anim_gym_seated_cable_row" to TemplateBinding(MasterMotionTemplate.SEATED_CABLE_ROW, RigPropType.CABLE_LOW),
        "anim_gym_one_arm_db_row" to TemplateBinding(MasterMotionTemplate.BENT_OVER_ROW, RigPropType.BENCH_FLAT),
        "anim_gym_smith_row" to TemplateBinding(MasterMotionTemplate.BENT_OVER_ROW, RigPropType.BARBELL_RACK),
        "anim_gym_reverse_pec_deck" to TemplateBinding(MasterMotionTemplate.PEC_FLY, RigPropType.PEC_DECK),
        "anim_gym_barbell_curl" to TemplateBinding(MasterMotionTemplate.BICEPS_CURL, RigPropType.BARBELL_FLOOR),
        "anim_gym_incline_db_curl" to TemplateBinding(MasterMotionTemplate.BICEPS_CURL, RigPropType.BENCH_INCLINE),
        "anim_gym_cable_hammer_curl" to TemplateBinding(MasterMotionTemplate.BICEPS_CURL, RigPropType.CABLE_LOW),

        // === TREN INFERIOR GIMNASIO ===
        "anim_gym_barbell_back_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.BARBELL_RACK),
        "anim_gym_smith_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.BARBELL_RACK),
        "anim_gym_goblet_squat" to TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.DUMBBELLS, angleOverride = RigViewAngle.FRONT),
        "anim_gym_leg_press_45" to TemplateBinding(MasterMotionTemplate.LEG_PRESS, RigPropType.LEG_PRESS_45),
        "anim_gym_leg_extension" to TemplateBinding(MasterMotionTemplate.LEG_EXTENSION, RigPropType.LEG_MACHINE),
        "anim_gym_bulgarian_split_squat" to TemplateBinding(MasterMotionTemplate.BULGARIAN_SPLIT_SQUAT, RigPropType.BENCH_FLAT),
        "anim_gym_barbell_reverse_lunge" to TemplateBinding(MasterMotionTemplate.LUNGE, RigPropType.BARBELL_RACK),
        "anim_gym_barbell_rdl" to TemplateBinding(MasterMotionTemplate.DEADLIFT_HINGE, RigPropType.BARBELL_FLOOR),
        "anim_gym_db_rdl" to TemplateBinding(MasterMotionTemplate.DEADLIFT_HINGE, RigPropType.DUMBBELLS),
        "anim_gym_leg_curl" to TemplateBinding(MasterMotionTemplate.LEG_CURL, RigPropType.LEG_MACHINE),
        "anim_gym_barbell_hip_thrust" to TemplateBinding(MasterMotionTemplate.GLUTE_BRIDGE_THRUST, RigPropType.BARBELL_FLOOR),
        "anim_gym_cable_glute_kickback" to TemplateBinding(MasterMotionTemplate.LEG_CURL, RigPropType.CABLE_LOW),
        "anim_gym_standing_calf_machine" to TemplateBinding(MasterMotionTemplate.CALF_RAISE, RigPropType.LEG_MACHINE),
        "anim_gym_leg_press_calf" to TemplateBinding(MasterMotionTemplate.CALF_RAISE, RigPropType.LEG_PRESS_45),

        // === CORE GIMNASIO ===
        "anim_gym_cable_crunch" to TemplateBinding(MasterMotionTemplate.CRUNCH_BICYCLE, RigPropType.CABLE_HIGH),
        "anim_gym_pallof_press" to TemplateBinding(MasterMotionTemplate.PLANK_STABILITY, RigPropType.CABLE_LOW, angleOverride = RigViewAngle.FRONT),
        "anim_gym_cable_woodchopper" to TemplateBinding(MasterMotionTemplate.CRUNCH_BICYCLE, RigPropType.CABLE_HIGH, angleOverride = RigViewAngle.FRONT),
        "anim_gym_hanging_knee_raise" to TemplateBinding(MasterMotionTemplate.LEG_RAISE, RigPropType.PULLUP_BAR),
        "anim_gym_hanging_leg_raise" to TemplateBinding(MasterMotionTemplate.LEG_RAISE, RigPropType.PULLUP_BAR),
        "anim_gym_weighted_plank" to TemplateBinding(MasterMotionTemplate.PLANK_STABILITY, RigPropType.FLOOR_MAT),
        "anim_gym_suitcase_carry" to TemplateBinding(MasterMotionTemplate.SIDE_PLANK, RigPropType.DUMBBELLS, angleOverride = RigViewAngle.FRONT),
        "anim_gym_barbell_rollout" to TemplateBinding(MasterMotionTemplate.PLANK_STABILITY, RigPropType.BARBELL_FLOOR),

        // === ENFRIAMIENTO GIMNASIO ===
        "anim_gym_rack_pec_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.BARBELL_RACK, angleOverride = RigViewAngle.FRONT),
        "anim_gym_dead_hang" to TemplateBinding(MasterMotionTemplate.PULL_DOWN_UP, RigPropType.PULLUP_BAR, durationOverrideMs = 3800),
        "anim_gym_bench_thoracic_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.BENCH_FLAT),
        "anim_gym_shoulder_tricep_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.NONE, angleOverride = RigViewAngle.FRONT),
        "anim_gym_rack_quad_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.BARBELL_RACK),
        "anim_gym_bench_hamstring_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.BENCH_FLAT),
        "anim_gym_bench_pigeon_stretch" to TemplateBinding(MasterMotionTemplate.STRETCH_HOLD, RigPropType.BENCH_FLAT),
        "anim_gym_rack_calf_stretch" to TemplateBinding(MasterMotionTemplate.CALF_RAISE, RigPropType.BARBELL_RACK, durationOverrideMs = 3800)
    )

    val allMappedTemplateIds: Set<String> get() = bindings.keys

    fun isExplicitlyMapped(animationTemplateId: String): Boolean = animationTemplateId in bindings

    fun resolve(animationTemplateId: String): ExerciseAnimationSpec {
        val binding = bindings[animationTemplateId]
            ?: TemplateBinding(MasterMotionTemplate.SQUAT, RigPropType.NONE)
        return MasterMotionPoses.buildSpec(
            templateId = animationTemplateId,
            master = binding.master,
            prop = binding.prop,
            angleOverride = binding.angleOverride,
            durationOverrideMs = binding.durationOverrideMs
        )
    }
}
