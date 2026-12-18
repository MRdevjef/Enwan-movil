package com.example.ui.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.MuscleGroup
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val NearLimbColor = Color(0xFFF3F5F8)
private val FarLimbColor = Color(0xFF6B7384)
private val TorsoFillColor = Color(0xFF282E3A)
private val PropMetalColor = Color(0xFF394150)
private val PropPadColor = Color(0xFF212630)

@Composable
fun ExerciseVectorRig(
    spec: ExerciseAnimationSpec,
    muscleGroup: MuscleGroup,
    modifier: Modifier = Modifier,
    showPhaseBadge: Boolean = true,
    isPaused: Boolean = false
) {
    var cycleProgress by remember(spec.templateId) { mutableFloatStateOf(0f) }

    LaunchedEffect(spec.templateId, spec.cycleDurationMs, isPaused) {
        if (isPaused) return@LaunchedEffect
        var lastNanos = 0L
        val durationNs = spec.cycleDurationMs.coerceAtLeast(1500) * 1_000_000f
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val delta = (frameNanos - lastNanos).coerceAtLeast(0L)
                    cycleProgress = (cycleProgress + delta / durationNs) % 1f
                }
                lastNanos = frameNanos
            }
        }
    }

    val sampled = remember(spec, cycleProgress) { spec.sampleAt(cycleProgress) }
    val pulse = 0.55f + 0.45f * sin(cycleProgress * 2f * PI.toFloat()).let { (it + 1f) * 0.5f }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(VoltCarbonBlack)
            .semantics {
                contentDescription = "Animación demostrativa para ${muscleGroup.displayNameEs}: ${sampled.phaseLabel}"
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStageBackdrop(viewAngle = spec.viewAngle)
            drawPropsBehind(spec = spec, pose = sampled.pose)
            drawAthleticRig(
                pose = sampled.pose,
                viewAngle = spec.viewAngle,
                muscleGroup = muscleGroup,
                pulse = pulse
            )
            drawPropsInFront(spec = spec, pose = sampled.pose)
            sampled.effortArrow?.let { arrow ->
                drawEffortArrow(
                    arrow = arrow,
                    phase = cycleProgress,
                    pulse = pulse
                )
            }
        }

        if (showPhaseBadge) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VoltGraphite.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, VoltYellow.copy(alpha = 0.45f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(VoltYellow, CircleShape)
                        )
                        AnimatedContent(
                            targetState = sampled.phaseLabel,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "phase_label"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = VoltPureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = VoltGraphite.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, VoltBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text(
                    text = muscleGroup.displayNameEs.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = VoltYellow,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private fun DrawScope.pt(point: JointPoint): Offset {
    val side = minOf(size.width, size.height)
    val offsetX = (size.width - side) * 0.5f
    val offsetY = (size.height - side) * 0.5f
    return Offset(offsetX + point.x * side, offsetY + point.y * side)
}

private fun DrawScope.scaleDim(normalized: Float): Float {
    return normalized * minOf(size.width, size.height)
}

private fun DrawScope.drawStageBackdrop(viewAngle: RigViewAngle) {
    val center = Offset(size.width * 0.5f, size.height * 0.54f)
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF1A1F29),
                VoltCarbonBlack
            ),
            center = center,
            radius = maxOf(size.width, size.height) * 0.65f
        )
    )

    // Subtle tactical grid
    val gridSteps = 6
    for (i in 1 until gridSteps) {
        val x = size.width * (i.toFloat() / gridSteps)
        drawLine(
            color = VoltBorder.copy(alpha = 0.22f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f
        )
    }

    val floorY = pt(JointPoint(0.5f, 0.89f)).y
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, VoltBorder, VoltYellow.copy(alpha = 0.35f), VoltBorder, Color.Transparent)
        ),
        start = Offset(0f, floorY),
        end = Offset(size.width, floorY),
        strokeWidth = 2.5f
    )

    // Ground shadow ellipse
    val shadowWidth = scaleDim(if (viewAngle == RigViewAngle.FRONT) 0.34f else 0.42f)
    val shadowHeight = scaleDim(0.032f)
    drawOval(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(size.width * 0.5f - shadowWidth * 0.5f, floorY - shadowHeight * 0.35f),
        size = Size(shadowWidth, shadowHeight)
    )
}

private fun DrawScope.drawPropsBehind(spec: ExerciseAnimationSpec, pose: RigPose) {
    when (spec.propType) {
        RigPropType.FLOOR_MAT -> {
            val matLeft = pt(JointPoint(0.10f, 0.865f))
            val matRight = pt(JointPoint(0.90f, 0.895f))
            drawRoundRect(
                color = PropPadColor,
                topLeft = matLeft,
                size = Size(matRight.x - matLeft.x, matRight.y - matLeft.y),
                cornerRadius = CornerRadius(scaleDim(0.015f))
            )
            drawRoundRect(
                color = VoltYellow.copy(alpha = 0.28f),
                topLeft = matLeft,
                size = Size(matRight.x - matLeft.x, matRight.y - matLeft.y),
                cornerRadius = CornerRadius(scaleDim(0.015f)),
                style = Stroke(width = 2f)
            )
        }
        RigPropType.WALL -> {
            val wallTopLeft = pt(JointPoint(0.76f, 0.14f))
            val wallWidth = scaleDim(0.07f)
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            drawRect(
                color = PropMetalColor.copy(alpha = 0.55f),
                topLeft = wallTopLeft,
                size = Size(wallWidth, floorY - wallTopLeft.y)
            )
            drawLine(
                color = VoltBorder,
                start = wallTopLeft,
                end = Offset(wallTopLeft.x, floorY),
                strokeWidth = 3f
            )
        }
        RigPropType.CHAIR_BENCH, RigPropType.BENCH_FLAT -> {
            val topY = pt(JointPoint(0.5f, 0.65f)).y
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            val leftX = pt(JointPoint(0.20f, 0.65f)).x
            val rightX = pt(JointPoint(0.62f, 0.65f)).x
            // Legs
            drawLine(PropMetalColor, Offset(leftX + scaleDim(0.04f), topY), Offset(leftX + scaleDim(0.04f), floorY), strokeWidth = scaleDim(0.016f), cap = StrokeCap.Round)
            drawLine(PropMetalColor, Offset(rightX - scaleDim(0.04f), topY), Offset(rightX - scaleDim(0.04f), floorY), strokeWidth = scaleDim(0.016f), cap = StrokeCap.Round)
            // Cushion
            drawRoundRect(
                color = PropPadColor,
                topLeft = Offset(leftX, topY - scaleDim(0.025f)),
                size = Size(rightX - leftX, scaleDim(0.045f)),
                cornerRadius = CornerRadius(scaleDim(0.014f))
            )
            drawRoundRect(
                color = VoltBorder,
                topLeft = Offset(leftX, topY - scaleDim(0.025f)),
                size = Size(rightX - leftX, scaleDim(0.045f)),
                cornerRadius = CornerRadius(scaleDim(0.014f)),
                style = Stroke(width = 2f)
            )
        }
        RigPropType.BENCH_INCLINE -> {
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            val seatStart = pt(JointPoint(0.22f, 0.50f))
            val seatMid = pt(JointPoint(0.45f, 0.68f))
            val seatEnd = pt(JointPoint(0.62f, 0.68f))
            drawLine(PropMetalColor, Offset(seatMid.x, seatMid.y), Offset(seatMid.x, floorY), strokeWidth = scaleDim(0.016f))
            drawLine(PropMetalColor, Offset(seatEnd.x - scaleDim(0.03f), seatEnd.y), Offset(seatEnd.x - scaleDim(0.03f), floorY), strokeWidth = scaleDim(0.016f))
            drawLine(PropPadColor, seatStart, seatMid, strokeWidth = scaleDim(0.042f), cap = StrokeCap.Round)
            drawLine(PropPadColor, seatMid, seatEnd, strokeWidth = scaleDim(0.042f), cap = StrokeCap.Round)
        }
        RigPropType.PULLUP_BAR -> {
            val barLeft = pt(JointPoint(0.22f, 0.14f))
            val barRight = pt(JointPoint(0.78f, 0.14f))
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            drawLine(PropMetalColor.copy(alpha = 0.7f), barLeft, Offset(barLeft.x, floorY), strokeWidth = scaleDim(0.015f))
            drawLine(PropMetalColor.copy(alpha = 0.7f), barRight, Offset(barRight.x, floorY), strokeWidth = scaleDim(0.015f))
            drawLine(VoltPureWhite.copy(alpha = 0.75f), barLeft, barRight, strokeWidth = scaleDim(0.018f), cap = StrokeCap.Round)
        }
        RigPropType.BARBELL_RACK -> {
            val rackX = pt(JointPoint(0.32f, 0.15f)).x
            val rackTop = pt(JointPoint(0.32f, 0.15f)).y
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            drawLine(PropMetalColor.copy(alpha = 0.65f), Offset(rackX, rackTop), Offset(rackX, floorY), strokeWidth = scaleDim(0.016f))
            drawLine(PropMetalColor.copy(alpha = 0.65f), Offset(rackX - scaleDim(0.06f), floorY), Offset(rackX + scaleDim(0.08f), floorY), strokeWidth = scaleDim(0.016f), cap = StrokeCap.Round)
        }
        RigPropType.CABLE_HIGH -> {
            val towerX = pt(JointPoint(0.84f, 0.12f)).x
            val towerTop = pt(JointPoint(0.84f, 0.12f)).y
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            drawLine(PropMetalColor, Offset(towerX, towerTop), Offset(towerX, floorY), strokeWidth = scaleDim(0.022f))
            val anchor = Offset(towerX, towerTop + scaleDim(0.04f))
            val grip = pt(pose.leftWrist)
            drawLine(VoltYellow.copy(alpha = 0.75f), anchor, grip, strokeWidth = scaleDim(0.008f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f)))
            drawCircle(VoltYellow, radius = scaleDim(0.016f), center = anchor)
        }
        RigPropType.CABLE_LOW -> {
            val towerX = pt(JointPoint(0.84f, 0.14f)).x
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            drawLine(PropMetalColor, Offset(towerX, pt(JointPoint(0.84f, 0.14f)).y), Offset(towerX, floorY), strokeWidth = scaleDim(0.022f))
            val anchor = Offset(towerX, floorY - scaleDim(0.06f))
            val grip = pt(pose.leftWrist)
            drawLine(VoltYellow.copy(alpha = 0.75f), anchor, grip, strokeWidth = scaleDim(0.008f))
            drawCircle(VoltYellow, radius = scaleDim(0.016f), center = anchor)
        }
        RigPropType.LEG_PRESS_45 -> {
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            val sledStart = pt(JointPoint(0.42f, 0.84f))
            val sledEnd = pt(JointPoint(0.84f, 0.28f))
            drawLine(PropMetalColor, sledStart, sledEnd, strokeWidth = scaleDim(0.02f))
            drawLine(PropPadColor, pt(JointPoint(0.18f, 0.54f)), pt(JointPoint(0.38f, 0.80f)), strokeWidth = scaleDim(0.045f), cap = StrokeCap.Round)
            drawLine(PropMetalColor, Offset(pt(JointPoint(0.80f, 0.34f)).x, pt(JointPoint(0.80f, 0.34f)).y), Offset(pt(JointPoint(0.80f, 0.89f)).x, floorY), strokeWidth = scaleDim(0.016f))
        }
        RigPropType.LEG_MACHINE, RigPropType.PEC_DECK -> {
            val towerX = pt(JointPoint(0.24f, 0.20f)).x
            val floorY = pt(JointPoint(0.5f, 0.89f)).y
            drawLine(PropMetalColor.copy(alpha = 0.65f), Offset(towerX, pt(JointPoint(0.24f, 0.20f)).y), Offset(towerX, floorY), strokeWidth = scaleDim(0.02f))
            drawRoundRect(
                color = PropPadColor,
                topLeft = pt(JointPoint(0.28f, 0.57f)),
                size = Size(scaleDim(0.28f), scaleDim(0.045f)),
                cornerRadius = CornerRadius(scaleDim(0.012f))
            )
        }
        RigPropType.RESISTANCE_BAND -> {
            val anchor = pt(JointPoint(0.50f, 0.86f))
            drawLine(VoltYellow.copy(alpha = 0.65f), anchor, pt(pose.leftWrist), strokeWidth = scaleDim(0.010f))
            drawLine(VoltYellow.copy(alpha = 0.65f), anchor, pt(pose.rightWrist), strokeWidth = scaleDim(0.010f))
        }
        else -> Unit
    }
}

private fun DrawScope.drawPropsInFront(spec: ExerciseAnimationSpec, pose: RigPose) {
    when (spec.propType) {
        RigPropType.DUMBBELLS -> {
            drawDumbbellAt(pt(pose.leftWrist))
            if (spec.viewAngle == RigViewAngle.FRONT || spec.viewAngle == RigViewAngle.ISOMETRIC_3_4) {
                drawDumbbellAt(pt(pose.rightWrist))
            }
        }
        RigPropType.BARBELL_FLOOR, RigPropType.BARBELL_RACK -> {
            val attach = if (spec.masterTemplate == MasterMotionTemplate.SQUAT && spec.propType == RigPropType.BARBELL_RACK) {
                pt(pose.leftShoulder) + Offset(0f, -scaleDim(0.01f))
            } else {
                pt(pose.leftWrist)
            }
            if (spec.viewAngle == RigViewAngle.FRONT) {
                val leftPlate = pt(pose.leftWrist) - Offset(scaleDim(0.07f), 0f)
                val rightPlate = pt(pose.rightWrist) + Offset(scaleDim(0.07f), 0f)
                drawLine(Color(0xFFB8C0CE), leftPlate, rightPlate, strokeWidth = scaleDim(0.012f), cap = StrokeCap.Round)
                drawBarbellPlate(leftPlate)
                drawBarbellPlate(rightPlate)
            } else {
                drawBarbellPlate(attach)
            }
        }
        RigPropType.BACKPACK -> {
            val center = if (spec.masterTemplate == MasterMotionTemplate.LUNGE || spec.masterTemplate == MasterMotionTemplate.SQUAT) {
                pt(JointPoint((pose.leftShoulder.x + pose.leftHip.x) * 0.5f - 0.05f, (pose.leftShoulder.y + pose.leftHip.y) * 0.5f))
            } else {
                pt(pose.leftWrist) + Offset(0f, scaleDim(0.03f))
            }
            val w = scaleDim(0.085f)
            val h = scaleDim(0.11f)
            drawRoundRect(
                color = Color(0xFF2D3545),
                topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(scaleDim(0.018f))
            )
            drawRoundRect(
                color = VoltYellow.copy(alpha = 0.7f),
                topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(scaleDim(0.018f)),
                style = Stroke(width = 2.5f)
            )
        }
        RigPropType.LEG_PRESS_45 -> {
            val foot = pt(pose.leftAnkle)
            drawLine(
                color = PropMetalColor,
                start = foot + Offset(-scaleDim(0.03f), -scaleDim(0.05f)),
                end = foot + Offset(scaleDim(0.05f), scaleDim(0.04f)),
                strokeWidth = scaleDim(0.025f),
                cap = StrokeCap.Round
            )
        }
        else -> Unit
    }
}

private fun DrawScope.drawDumbbellAt(center: Offset) {
    val barHalf = scaleDim(0.028f)
    val plateW = scaleDim(0.016f)
    val plateH = scaleDim(0.044f)
    drawLine(Color(0xFFC5CDD9), center - Offset(barHalf, 0f), center + Offset(barHalf, 0f), strokeWidth = scaleDim(0.010f))
    drawRoundRect(Color(0xFF2F3746), Offset(center.x - barHalf - plateW * 0.5f, center.y - plateH * 0.5f), Size(plateW, plateH), CornerRadius(4f))
    drawRoundRect(Color(0xFF2F3746), Offset(center.x + barHalf - plateW * 0.5f, center.y - plateH * 0.5f), Size(plateW, plateH), CornerRadius(4f))
    drawCircle(VoltYellow, radius = scaleDim(0.005f), center = center - Offset(barHalf, 0f))
    drawCircle(VoltYellow, radius = scaleDim(0.005f), center = center + Offset(barHalf, 0f))
}

private fun DrawScope.drawBarbellPlate(center: Offset) {
    val outer = scaleDim(0.048f)
    drawCircle(color = Color(0xFF222834), radius = outer, center = center)
    drawCircle(color = VoltYellow.copy(alpha = 0.85f), radius = outer, center = center, style = Stroke(width = 3f))
    drawCircle(color = Color(0xFFB5BECC), radius = scaleDim(0.012f), center = center)
}

private fun DrawScope.drawAthleticRig(
    pose: RigPose,
    viewAngle: RigViewAngle,
    muscleGroup: MuscleGroup,
    pulse: Float
) {
    val head = pt(pose.head)
    val neck = pt(pose.neck)
    val lShoulder = pt(pose.leftShoulder)
    val rShoulder = pt(pose.rightShoulder)
    val lElbow = pt(pose.leftElbow)
    val rElbow = pt(pose.rightElbow)
    val lWrist = pt(pose.leftWrist)
    val rWrist = pt(pose.rightWrist)
    val lHip = pt(pose.leftHip)
    val rHip = pt(pose.rightHip)
    val lKnee = pt(pose.leftKnee)
    val rKnee = pt(pose.rightKnee)
    val lAnkle = pt(pose.leftAnkle)
    val rAnkle = pt(pose.rightAnkle)

    val thighProx = scaleDim(0.040f)
    val thighDist = scaleDim(0.026f)
    val calfProx = scaleDim(0.026f)
    val calfDist = scaleDim(0.016f)
    val upperArmProx = scaleDim(0.024f)
    val upperArmDist = scaleDim(0.018f)
    val forearmProx = scaleDim(0.018f)
    val forearmDist = scaleDim(0.012f)

    val farColor = if (viewAngle == RigViewAngle.FRONT) NearLimbColor else FarLimbColor

    // 1. Far limbs first (depth layering)
    drawAnatomicalLimb(rHip, rKnee, thighProx, thighDist, farColor)
    drawAnatomicalLimb(rKnee, rAnkle, calfProx, calfDist, farColor)
    drawFootCap(rKnee, rAnkle, farColor)

    drawAnatomicalLimb(rShoulder, rElbow, upperArmProx, upperArmDist, farColor)
    drawAnatomicalLimb(rElbow, rWrist, forearmProx, forearmDist, farColor)
    drawCircle(farColor, scaleDim(0.015f), rWrist)

    // 2. Athletic sculpted torso
    drawAthleticTorso(lShoulder, rShoulder, rHip, lHip, neck, viewAngle)

    // 3. Neck & stylized athletic head
    drawAnatomicalLimb(neck, head, scaleDim(0.020f), scaleDim(0.016f), NearLimbColor)
    val headRadius = scaleDim(0.046f)
    drawCircle(color = Color(0xFF1F2530), radius = headRadius, center = head)
    drawCircle(color = NearLimbColor, radius = headRadius, center = head, style = Stroke(width = scaleDim(0.010f)))
    // Sleek visor accent on head
    drawArc(
        color = VoltYellow.copy(alpha = 0.7f),
        startAngle = -35f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = head - Offset(headRadius * 0.72f, headRadius * 0.55f),
        size = Size(headRadius * 1.44f, headRadius * 1.1f),
        style = Stroke(width = scaleDim(0.008f), cap = StrokeCap.Round)
    )

    // 4. Near limbs
    drawAnatomicalLimb(lHip, lKnee, thighProx, thighDist, NearLimbColor)
    drawAnatomicalLimb(lKnee, lAnkle, calfProx, calfDist, NearLimbColor)
    drawFootCap(lKnee, lAnkle, NearLimbColor)

    drawAnatomicalLimb(lShoulder, lElbow, upperArmProx, upperArmDist, NearLimbColor)
    drawAnatomicalLimb(lElbow, lWrist, forearmProx, forearmDist, NearLimbColor)
    drawCircle(NearLimbColor, scaleDim(0.016f), lWrist)

    // 5. Rounded anatomical joints
    listOf(lShoulder, lElbow, lHip, lKnee, lAnkle).forEach { j ->
        drawCircle(NearLimbColor, scaleDim(0.016f), j)
        drawCircle(VoltCarbonBlack, scaleDim(0.006f), j)
    }
    if (viewAngle == RigViewAngle.FRONT) {
        listOf(rShoulder, rElbow, rHip, rKnee, rAnkle).forEach { j ->
            drawCircle(NearLimbColor, scaleDim(0.016f), j)
            drawCircle(VoltCarbonBlack, scaleDim(0.006f), j)
        }
    }

    // 6. Volt #E6FF2B active muscle group highlight + pulse glow
    drawMuscleHighlight(pose = pose, viewAngle = viewAngle, muscleGroup = muscleGroup, pulse = pulse)
}

private fun DrawScope.drawAthleticTorso(
    lShoulder: Offset,
    rShoulder: Offset,
    rHip: Offset,
    lHip: Offset,
    neck: Offset,
    viewAngle: RigViewAngle
) {
    val path = Path()
    if (viewAngle == RigViewAngle.FRONT) {
        path.moveTo(lShoulder.x, lShoulder.y)
        path.lineTo(neck.x, neck.y)
        path.lineTo(rShoulder.x, rShoulder.y)
        path.lineTo(rHip.x, rHip.y)
        path.lineTo(lHip.x, lHip.y)
        path.close()
    } else {
        val torsoDir = lHip - lShoulder
        val len = hypot(torsoDir.x, torsoDir.y).coerceAtLeast(1f)
        val nx = -torsoDir.y / len
        val ny = torsoDir.x / len
        val chestHalf = scaleDim(0.044f)
        val waistHalf = scaleDim(0.032f)
        path.moveTo(lShoulder.x + nx * chestHalf, lShoulder.y + ny * chestHalf)
        path.lineTo(lShoulder.x - nx * chestHalf, lShoulder.y - ny * chestHalf)
        path.lineTo(lHip.x - nx * waistHalf, lHip.y - ny * waistHalf)
        path.lineTo(lHip.x + nx * waistHalf, lHip.y + ny * waistHalf)
        path.close()
    }
    drawPath(path = path, color = TorsoFillColor)
    drawPath(
        path = path,
        color = NearLimbColor.copy(alpha = 0.9f),
        style = Stroke(width = scaleDim(0.010f), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawAnatomicalLimb(
    start: Offset,
    end: Offset,
    startRadius: Float,
    endRadius: Float,
    color: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val length = hypot(dx, dy)
    if (length < 1f) {
        drawCircle(color, startRadius, start)
        return
    }
    val nx = -dy / length
    val ny = dx / length

    val path = Path().apply {
        moveTo(start.x + nx * startRadius, start.y + ny * startRadius)
        lineTo(end.x + nx * endRadius, end.y + ny * endRadius)
        lineTo(end.x - nx * endRadius, end.y - ny * endRadius)
        lineTo(start.x - nx * startRadius, start.y - ny * startRadius)
        close()
    }
    drawPath(path = path, color = color)
    drawCircle(color, startRadius, start)
    drawCircle(color, endRadius, end)
}

private fun DrawScope.drawFootCap(knee: Offset, ankle: Offset, color: Color) {
    val footEnd = ankle + Offset(scaleDim(0.040f), scaleDim(0.008f))
    drawLine(
        color = color,
        start = ankle,
        end = footEnd,
        strokeWidth = scaleDim(0.022f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawMuscleHighlight(
    pose: RigPose,
    viewAngle: RigViewAngle,
    muscleGroup: MuscleGroup,
    pulse: Float
) {
    val glowAlpha = 0.25f + 0.30f * pulse
    val coreColor = VoltYellow.copy(alpha = 0.85f + 0.15f * pulse)
    val haloColor = VoltYellow.copy(alpha = glowAlpha)

    val lShoulder = pt(pose.leftShoulder)
    val rShoulder = pt(pose.rightShoulder)
    val lElbow = pt(pose.leftElbow)
    val rElbow = pt(pose.rightElbow)
    val lHip = pt(pose.leftHip)
    val rHip = pt(pose.rightHip)
    val lKnee = pt(pose.leftKnee)
    val rKnee = pt(pose.rightKnee)
    val lAnkle = pt(pose.leftAnkle)
    val rAnkle = pt(pose.rightAnkle)

    fun highlightSegment(a: Offset, b: Offset, radius: Float) {
        drawLine(haloColor, a, b, strokeWidth = radius * 2.1f, cap = StrokeCap.Round)
        drawLine(coreColor, a, b, strokeWidth = radius * 0.95f, cap = StrokeCap.Round)
    }

    fun highlightZone(center: Offset, radius: Float) {
        drawCircle(haloColor, radius * 1.65f, center)
        drawCircle(coreColor, radius * 0.85f, center)
    }

    when (muscleGroup) {
        MuscleGroup.CHEST -> {
            val chestCenter = if (viewAngle == RigViewAngle.FRONT) {
                Offset((lShoulder.x + rShoulder.x) * 0.5f, lShoulder.y + scaleDim(0.045f))
            } else {
                Offset.lerp(lShoulder, lHip, 0.26f)
            }
            highlightZone(chestCenter, scaleDim(0.045f))
        }
        MuscleGroup.BACK -> {
            val upperBack = Offset.lerp(lShoulder, lHip, 0.34f)
            highlightSegment(lShoulder, upperBack, scaleDim(0.028f))
            if (viewAngle == RigViewAngle.FRONT) {
                highlightSegment(rShoulder, Offset.lerp(rShoulder, rHip, 0.34f), scaleDim(0.028f))
            }
        }
        MuscleGroup.SHOULDERS -> {
            highlightZone(lShoulder, scaleDim(0.030f))
            if (viewAngle == RigViewAngle.FRONT) {
                highlightZone(rShoulder, scaleDim(0.030f))
            }
        }
        MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> {
            highlightSegment(lShoulder, lElbow, scaleDim(0.024f))
            if (viewAngle == RigViewAngle.FRONT) {
                highlightSegment(rShoulder, rElbow, scaleDim(0.024f))
            }
        }
        MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS -> {
            highlightSegment(Offset.lerp(lHip, lKnee, 0.15f), Offset.lerp(lHip, lKnee, 0.85f), scaleDim(0.034f))
            if (viewAngle == RigViewAngle.FRONT) {
                highlightSegment(Offset.lerp(rHip, rKnee, 0.15f), Offset.lerp(rHip, rKnee, 0.85f), scaleDim(0.034f))
            }
        }
        MuscleGroup.GLUTES -> {
            highlightZone(lHip, scaleDim(0.042f))
        }
        MuscleGroup.CALVES -> {
            highlightSegment(Offset.lerp(lKnee, lAnkle, 0.15f), Offset.lerp(lKnee, lAnkle, 0.72f), scaleDim(0.026f))
            if (viewAngle == RigViewAngle.FRONT) {
                highlightSegment(Offset.lerp(rKnee, rAnkle, 0.15f), Offset.lerp(rKnee, rAnkle, 0.72f), scaleDim(0.026f))
            }
        }
        MuscleGroup.CORE -> {
            val midTorsoTop = Offset.lerp(lShoulder, lHip, 0.42f)
            val midTorsoBot = Offset.lerp(lShoulder, lHip, 0.88f)
            highlightSegment(midTorsoTop, midTorsoBot, scaleDim(0.034f))
        }
        MuscleGroup.FULL_BODY -> {
            highlightZone(lShoulder, scaleDim(0.026f))
            highlightSegment(Offset.lerp(lShoulder, lHip, 0.35f), Offset.lerp(lShoulder, lHip, 0.85f), scaleDim(0.030f))
            highlightSegment(Offset.lerp(lHip, lKnee, 0.15f), Offset.lerp(lHip, lKnee, 0.85f), scaleDim(0.030f))
        }
    }
}

private fun DrawScope.drawEffortArrow(
    arrow: MotionArrow,
    phase: Float,
    pulse: Float
) {
    val start = pt(arrow.start)
    val end = pt(arrow.end)
    val angle = atan2(end.y - start.y, end.x - start.x)
    val headLen = scaleDim(0.036f)
    val headSpread = 0.52f

    // Glowing shaft
    drawLine(
        color = VoltYellow.copy(alpha = 0.28f + 0.25f * pulse),
        start = start,
        end = end,
        strokeWidth = scaleDim(0.018f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = VoltYellow,
        start = start,
        end = end,
        strokeWidth = scaleDim(0.008f),
        cap = StrokeCap.Round
    )

    // Animated traveling pulse dot along the arrow direction
    val travelT = (phase * 2f) % 1f
    val dotPos = Offset.lerp(start, end, travelT)
    drawCircle(color = VoltPureWhite, radius = scaleDim(0.010f), center = dotPos)

    fun drawHead(tip: Offset, dirAngle: Float) {
        val left = Offset(
            tip.x - headLen * cos(dirAngle - headSpread),
            tip.y - headLen * sin(dirAngle - headSpread)
        )
        val right = Offset(
            tip.x - headLen * cos(dirAngle + headSpread),
            tip.y - headLen * sin(dirAngle + headSpread)
        )
        val headPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(headPath, VoltYellow)
    }

    drawHead(end, angle)
    if (arrow.bidirectional) {
        drawHead(start, angle + PI.toFloat())
    }
}

private fun Offset.Companion.lerp(a: Offset, b: Offset, t: Float): Offset {
    return Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}
