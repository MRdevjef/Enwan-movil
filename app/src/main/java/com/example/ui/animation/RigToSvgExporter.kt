package com.example.ui.animation

import com.example.domain.model.MuscleGroup
import java.util.Locale

/**
 * Exportador puro a SVG estándar (SMIL) para previsualización web o documentación
 * de cualquier ExerciseAnimationSpec con la identidad visual "Alto Voltaje".
 */
object RigToSvgExporter {

    private const val CANVAS_SIZE = 400f
    private const val BG_CARBON = "#0F1115"
    private const val SURFACE_GRAPHITE = "#1B1F27"
    private const val BORDER_SLATE = "#2A303C"
    private const val VOLT_YELLOW = "#E6FF2B"
    private const val NEAR_LIMB = "#F3F5F8"
    private const val FAR_LIMB = "#6B7384"
    private const val TORSO_FILL = "#282E3A"

    fun exportToSvg(
        spec: ExerciseAnimationSpec,
        muscleGroup: MuscleGroup,
        title: String = spec.templateId
    ): String {
        val sortedFrames = spec.keyframes.sortedBy { it.timeFraction }
        require(sortedFrames.size >= 2) { "Se requieren al menos 2 keyframes para exportar SVG animado." }

        val durMs = "${spec.cycleDurationMs}ms"
        val keyTimes = sortedFrames.joinToString(";") { fmt(it.timeFraction) }
        val keySplines = List(sortedFrames.size - 1) { "0.4 0 0.2 1" }.joinToString(";")

        fun px(v: Float): String = fmt(v * CANVAS_SIZE)

        fun animatedLine(
            stroke: String,
            strokeWidth: Int,
            opacity: Float = 1f,
            startSelector: (RigPose) -> JointPoint,
            endSelector: (RigPose) -> JointPoint
        ): String {
            val p0a = startSelector(sortedFrames.first().pose)
            val p0b = endSelector(sortedFrames.first().pose)
            val x1Vals = sortedFrames.joinToString(";") { px(startSelector(it.pose).x) }
            val y1Vals = sortedFrames.joinToString(";") { px(startSelector(it.pose).y) }
            val x2Vals = sortedFrames.joinToString(";") { px(endSelector(it.pose).x) }
            val y2Vals = sortedFrames.joinToString(";") { px(endSelector(it.pose).y) }

            return buildString {
                append("""  <line x1="${px(p0a.x)}" y1="${px(p0a.y)}" x2="${px(p0b.x)}" y2="${px(p0b.y)}" """)
                append("""stroke="$stroke" stroke-width="$strokeWidth" stroke-linecap="round" stroke-opacity="$opacity">""")
                append("\n")
                append(smilAnim("x1", x1Vals, durMs, keyTimes, keySplines))
                append(smilAnim("y1", y1Vals, durMs, keyTimes, keySplines))
                append(smilAnim("x2", x2Vals, durMs, keyTimes, keySplines))
                append(smilAnim("y2", y2Vals, durMs, keyTimes, keySplines))
                append("  </line>\n")
            }
        }

        fun animatedCircle(
            radius: Int,
            fill: String,
            stroke: String? = null,
            strokeWidth: Int = 0,
            opacityAnim: String? = null,
            centerSelector: (RigPose) -> JointPoint
        ): String {
            val c0 = centerSelector(sortedFrames.first().pose)
            val cxVals = sortedFrames.joinToString(";") { px(centerSelector(it.pose).x) }
            val cyVals = sortedFrames.joinToString(";") { px(centerSelector(it.pose).y) }

            return buildString {
                append("""  <circle cx="${px(c0.x)}" cy="${px(c0.y)}" r="$radius" fill="$fill"""")
                if (stroke != null) {
                    append(""" stroke="$stroke" stroke-width="$strokeWidth"""")
                }
                append(">\n")
                append(smilAnim("cx", cxVals, durMs, keyTimes, keySplines))
                append(smilAnim("cy", cyVals, durMs, keyTimes, keySplines))
                if (opacityAnim != null) {
                    append("""    <animate attributeName="opacity" values="$opacityAnim" dur="$durMs" repeatCount="indefinite" />""")
                    append("\n")
                }
                append("  </circle>\n")
            }
        }

        fun torsoPoints(pose: RigPose): String {
            return if (spec.viewAngle == RigViewAngle.FRONT) {
                listOf(pose.leftShoulder, pose.rightShoulder, pose.rightHip, pose.leftHip)
                    .joinToString(" ") { "${px(it.x)},${px(it.y)}" }
            } else {
                val ls = JointPoint(pose.leftShoulder.x - 0.03f, pose.leftShoulder.y)
                val rs = JointPoint(pose.leftShoulder.x + 0.03f, pose.leftShoulder.y)
                val rh = JointPoint(pose.leftHip.x + 0.024f, pose.leftHip.y)
                val lh = JointPoint(pose.leftHip.x - 0.024f, pose.leftHip.y)
                listOf(ls, rs, rh, lh).joinToString(" ") { "${px(it.x)},${px(it.y)}" }
            }
        }

        val torsoPointValues = sortedFrames.joinToString(";") { torsoPoints(it.pose) }
        val farColor = if (spec.viewAngle == RigViewAngle.FRONT) NEAR_LIMB else FAR_LIMB
        val muscleZone = muscleAnchorSelector(muscleGroup)
        val firstArrow = sortedFrames.firstNotNullOfOrNull { it.effortArrow }

        return buildString {
            append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 400" width="400" height="400" role="img" aria-label="${escapeXml(title)}">""")
            append("\n")
            append("  <defs>\n")
            append("""    <radialGradient id="voltBg" cx="50%" cy="54%" r="60%">""")
            append("""<stop offset="0%" stop-color="#1A1F29" /><stop offset="100%" stop-color="$BG_CARBON" />""")
            append("</radialGradient>\n")
            append("""    <marker id="voltArrowHead" markerWidth="10" markerHeight="10" refX="7" refY="3.5" orient="auto">""")
            append("""<polygon points="0 0, 8 3.5, 0 7" fill="$VOLT_YELLOW" />""")
            append("</marker>\n")
            append("  </defs>\n")

            // Backdrop & floor
            append("""  <rect width="400" height="400" rx="20" fill="url(#voltBg)" />""")
            append("\n")
            append("""  <line x1="20" y1="356" x2="380" y2="356" stroke="$BORDER_SLATE" stroke-width="2" />""")
            append("\n")

            // Prop silhouette
            append(renderPropSvg(spec.propType))

            // Far limbs
            append(animatedLine(farColor, 18, 0.9f, { it.rightHip }, { it.rightKnee }))
            append(animatedLine(farColor, 12, 0.9f, { it.rightKnee }, { it.rightAnkle }))
            append(animatedLine(farColor, 12, 0.9f, { it.rightShoulder }, { it.rightElbow }))
            append(animatedLine(farColor, 9, 0.9f, { it.rightElbow }, { it.rightWrist }))

            // Torso polygon
            append("""  <polygon points="${torsoPoints(sortedFrames.first().pose)}" fill="$TORSO_FILL" stroke="$NEAR_LIMB" stroke-width="4" stroke-linejoin="round">""")
            append("\n")
            append(smilAnim("points", torsoPointValues, durMs, keyTimes, keySplines))
            append("  </polygon>\n")

            // Neck & Head
            append(animatedLine(NEAR_LIMB, 10, 1f, { it.neck }, { it.head }))
            append(animatedCircle(radius = 18, fill = SURFACE_GRAPHITE, stroke = NEAR_LIMB, strokeWidth = 4) { it.head })

            // Near limbs
            append(animatedLine(NEAR_LIMB, 19, 1f, { it.leftHip }, { it.leftKnee }))
            append(animatedLine(NEAR_LIMB, 13, 1f, { it.leftKnee }, { it.leftAnkle }))
            append(animatedLine(NEAR_LIMB, 13, 1f, { it.leftShoulder }, { it.leftElbow }))
            append(animatedLine(NEAR_LIMB, 10, 1f, { it.leftElbow }, { it.leftWrist }))

            // Active Volt muscle halo & core
            append(
                animatedCircle(
                    radius = 22,
                    fill = VOLT_YELLOW,
                    opacityAnim = "0.22;0.55;0.22",
                    centerSelector = muscleZone
                )
            )
            append(
                animatedCircle(
                    radius = 10,
                    fill = VOLT_YELLOW,
                    opacityAnim = "0.75;1;0.75",
                    centerSelector = muscleZone
                )
            )

            // Effort arrow
            if (firstArrow != null) {
                val ax1 = sortedFrames.joinToString(";") { px((it.effortArrow ?: firstArrow).start.x) }
                val ay1 = sortedFrames.joinToString(";") { px((it.effortArrow ?: firstArrow).start.y) }
                val ax2 = sortedFrames.joinToString(";") { px((it.effortArrow ?: firstArrow).end.x) }
                val ay2 = sortedFrames.joinToString(";") { px((it.effortArrow ?: firstArrow).end.y) }
                append("""  <line x1="${px(firstArrow.start.x)}" y1="${px(firstArrow.start.y)}" x2="${px(firstArrow.end.x)}" y2="${px(firstArrow.end.y)}" stroke="$VOLT_YELLOW" stroke-width="4" stroke-linecap="round" marker-end="url(#voltArrowHead)">""")
                append("\n")
                append(smilAnim("x1", ax1, durMs, keyTimes, keySplines))
                append(smilAnim("y1", ay1, durMs, keyTimes, keySplines))
                append(smilAnim("x2", ax2, durMs, keyTimes, keySplines))
                append(smilAnim("y2", ay2, durMs, keyTimes, keySplines))
                append("  </line>\n")
            }

            // Badge label
            append("""  <rect x="16" y="16" width="160" height="28" rx="14" fill="$SURFACE_GRAPHITE" stroke="$VOLT_YELLOW" stroke-opacity="0.45" />""")
            append("\n")
            append("""  <circle cx="30" cy="30" r="4" fill="$VOLT_YELLOW" />""")
            append("\n")
            append("""  <text x="42" y="34" fill="#FFFFFF" font-family="sans-serif" font-size="11" font-weight="bold">${escapeXml(muscleGroup.displayNameEs.uppercase())}</text>""")
            append("\n")
            append("</svg>")
        }
    }

    private fun muscleAnchorSelector(muscleGroup: MuscleGroup): (RigPose) -> JointPoint = when (muscleGroup) {
        MuscleGroup.CHEST -> { p -> JointPoint((p.leftShoulder.x + p.leftHip.x) * 0.5f + 0.01f, p.leftShoulder.y + 0.04f) }
        MuscleGroup.BACK -> { p -> JointPoint((p.leftShoulder.x + p.leftHip.x) * 0.5f - 0.01f, (p.leftShoulder.y + p.leftHip.y) * 0.45f) }
        MuscleGroup.SHOULDERS -> { p -> p.leftShoulder }
        MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> { p -> JointPoint.lerp(p.leftShoulder, p.leftElbow, 0.5f) }
        MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS -> { p -> JointPoint.lerp(p.leftHip, p.leftKnee, 0.5f) }
        MuscleGroup.GLUTES -> { p -> p.leftHip }
        MuscleGroup.CALVES -> { p -> JointPoint.lerp(p.leftKnee, p.leftAnkle, 0.45f) }
        MuscleGroup.CORE -> { p -> JointPoint.lerp(p.leftShoulder, p.leftHip, 0.65f) }
        MuscleGroup.FULL_BODY -> { p -> JointPoint.lerp(p.leftShoulder, p.leftHip, 0.5f) }
    }

    private fun renderPropSvg(propType: RigPropType): String = when (propType) {
        RigPropType.FLOOR_MAT ->
            """  <rect x="40" y="346" width="320" height="12" rx="6" fill="$SURFACE_GRAPHITE" stroke="$VOLT_YELLOW" stroke-opacity="0.3" />""" + "\n"
        RigPropType.CHAIR_BENCH, RigPropType.BENCH_FLAT ->
            """  <rect x="80" y="252" width="168" height="18" rx="6" fill="$SURFACE_GRAPHITE" stroke="$BORDER_SLATE" />""" + "\n"
        RigPropType.WALL ->
            """  <rect x="304" y="56" width="28" height="300" fill="$BORDER_SLATE" opacity="0.6" />""" + "\n"
        RigPropType.PULLUP_BAR ->
            """  <line x1="88" y1="56" x2="312" y2="56" stroke="#FFFFFF" stroke-opacity="0.7" stroke-width="6" stroke-linecap="round" />""" + "\n"
        RigPropType.CABLE_HIGH, RigPropType.CABLE_LOW ->
            """  <line x1="336" y1="48" x2="336" y2="356" stroke="$BORDER_SLATE" stroke-width="8" />""" + "\n"
        else -> ""
    }

    private fun smilAnim(
        attributeName: String,
        values: String,
        dur: String,
        keyTimes: String,
        keySplines: String
    ): String {
        return """    <animate attributeName="$attributeName" values="$values" dur="$dur" keyTimes="$keyTimes" calcMode="spline" keySplines="$keySplines" repeatCount="indefinite" />""" + "\n"
    }

    private fun fmt(value: Float): String = String.format(Locale.US, "%.2f", value)

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
