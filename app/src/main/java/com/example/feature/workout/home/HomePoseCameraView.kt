package com.example.feature.workout.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.CameraPosture
import com.example.domain.model.ExerciseModel
import com.example.domain.model.PoseJoint
import com.example.domain.model.TrackingType
import com.example.ui.components.EnWanCard
import com.example.ui.components.EnWanPrimaryButton
import com.example.ui.components.EnWanSecondaryButton
import com.example.ui.theme.EnWanMetricTextStyle
import com.example.ui.theme.VoltBorder
import com.example.ui.theme.VoltCarbonBlack
import com.example.ui.theme.VoltGraphite
import com.example.ui.theme.VoltNeonGreen
import com.example.ui.theme.VoltPureWhite
import com.example.ui.theme.VoltSecondaryText
import com.example.ui.theme.VoltYellow
import com.example.ui.theme.VoltYellowTint
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

private val SkeletonEdges = listOf(
    PoseJoint.LEFT_SHOULDER to PoseJoint.RIGHT_SHOULDER,
    PoseJoint.LEFT_SHOULDER to PoseJoint.LEFT_ELBOW,
    PoseJoint.LEFT_ELBOW to PoseJoint.LEFT_WRIST,
    PoseJoint.RIGHT_SHOULDER to PoseJoint.RIGHT_ELBOW,
    PoseJoint.RIGHT_ELBOW to PoseJoint.RIGHT_WRIST,
    PoseJoint.LEFT_SHOULDER to PoseJoint.LEFT_HIP,
    PoseJoint.RIGHT_SHOULDER to PoseJoint.RIGHT_HIP,
    PoseJoint.LEFT_HIP to PoseJoint.RIGHT_HIP,
    PoseJoint.LEFT_HIP to PoseJoint.LEFT_KNEE,
    PoseJoint.LEFT_KNEE to PoseJoint.LEFT_ANKLE,
    PoseJoint.RIGHT_HIP to PoseJoint.RIGHT_KNEE,
    PoseJoint.RIGHT_KNEE to PoseJoint.RIGHT_ANKLE
)

@OptIn(ExperimentalGetImage::class)
@Composable
fun HomePoseCameraView(
    exercise: ExerciseModel,
    setNumber: Int,
    totalSets: Int,
    targetCount: Int,
    onRepBeep: (Boolean) -> Unit,
    onLongPauseDetected: () -> Unit,
    onSetCompleted: (completedRepsOrSeconds: Int, verifiedByCamera: Boolean) -> Unit,
    onPauseOrDiscomfort: () -> Unit,
    onSwitchToManualFallback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    if (!hasCameraPermission) {
        EnWanCard(
            borderColor = VoltYellow.copy(alpha = 0.45f),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = VoltYellow,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Cámara local para contar tus repeticiones",
                    style = MaterialTheme.typography.titleMedium,
                    color = VoltPureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Google ML Kit analiza tu postura 100% en tu teléfono sin grabar ni subir video.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VoltSecondaryText,
                    textAlign = TextAlign.Center
                )
                EnWanPrimaryButton(
                    text = "Activar Cámara EnWan",
                    leadingIcon = Icons.Rounded.Videocam,
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_camera_request_permission")
                )
                EnWanSecondaryButton(
                    text = "Cambiar a conteo manual",
                    leadingIcon = Icons.Rounded.TouchApp,
                    onClick = onSwitchToManualFallback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_switch_manual_button")
                )
            }
        }
        return
    }

    var isFramingComplete by remember(exercise.id, setNumber) { mutableStateOf(false) }
    var framingSecondsRemaining by remember(exercise.id, setNumber) { mutableIntStateOf(3) }
    var framingStatusText by remember(exercise.id, setNumber) {
        mutableStateOf("Colócate dentro de la silueta Volt (cuerpo completo)")
    }
    var alignedSinceMillis by remember(exercise.id, setNumber) { mutableLongStateOf(0L) }

    var livePoints by remember { mutableStateOf<Map<PoseJoint, PosePoint2D>>(emptyMap()) }
    var imageSize by remember { mutableStateOf(Pair(480, 640)) }
    var isFrontCamera by remember { mutableStateOf(true) }

    val stateMachine = remember(exercise.id, setNumber, targetCount) {
        PoseRepStateMachine(
            config = exercise.mlKitConfig,
            trackingType = exercise.trackingType,
            targetCount = targetCount
        )
    }

    var currentCount by remember(exercise.id, setNumber) { mutableIntStateOf(0) }
    var currentAngle by remember(exercise.id, setNumber) { mutableStateOf<Float?>(null) }
    var lastProgressMillis by remember(exercise.id, setNumber) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    var didNotifyLongPause by remember(exercise.id, setNumber) { mutableStateOf(false) }
    var didFinishSet by remember(exercise.id, setNumber) { mutableStateOf(false) }

    // Monitor de pausa larga (>12s sin avanzar durante la serie activa)
    LaunchedEffect(isFramingComplete, currentCount, didFinishSet) {
        if (!isFramingComplete || didFinishSet) return@LaunchedEffect
        while (!didFinishSet) {
            delay(2_000L)
            val elapsed = System.currentTimeMillis() - lastProgressMillis
            if (elapsed >= 12_000L && !didNotifyLongPause) {
                didNotifyLongPause = true
                onLongPauseDetected()
            }
        }
    }

    val poseDetector = remember {
        PoseDetection.getClient(
            AccuratePoseDetectorOptions.Builder()
                .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
                .build()
        )
    }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(poseDetector, analyzerExecutor) {
        onDispose {
            runCatching { poseDetector.close() }
            runCatching { analyzerExecutor.shutdown() }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Visor CameraX + Overlay SVG/Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(VoltCarbonBlack)
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull()
                            ?: return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val rotation = imageProxy.imageInfo.rotationDegrees
                                val rotatedW = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
                                val rotatedH = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
                                imageSize = rotatedW to rotatedH

                                val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
                                poseDetector.process(inputImage)
                                    .addOnSuccessListener { pose ->
                                        val points = PoseGeometryMath.extractPosePoints(pose)
                                        livePoints = points
                                        val now = System.currentTimeMillis()
                                        if (!isFramingComplete) {
                                            val framing = PoseGeometryMath.evaluateFullBodyFraming(points)
                                            framingStatusText = framing.statusMessage
                                            if (framing.isAligned) {
                                                if (alignedSinceMillis == 0L) {
                                                    alignedSinceMillis = now
                                                }
                                                val held = now - alignedSinceMillis
                                                val rem = ((3_000L - held) / 1_000L + 1).toInt().coerceIn(0, 3)
                                                framingSecondsRemaining = rem
                                                if (held >= 3_000L) {
                                                    isFramingComplete = true
                                                    lastProgressMillis = now
                                                    onRepBeep(true)
                                                }
                                            } else {
                                                alignedSinceMillis = 0L
                                                framingSecondsRemaining = 3
                                            }
                                        } else if (!didFinishSet) {
                                            val eval = stateMachine.processFrame(points, now)
                                            currentAngle = eval.currentAngleDeg
                                            val nextCount = if (exercise.trackingType == TrackingType.REPS) {
                                                eval.repCount
                                            } else {
                                                eval.activeHoldSeconds
                                            }
                                            if (nextCount > currentCount) {
                                                currentCount = nextCount
                                                lastProgressMillis = now
                                                didNotifyLongPause = false
                                                onRepBeep(eval.isTargetReached)
                                            }
                                            if (eval.isTargetReached && !didFinishSet) {
                                                didFinishSet = true
                                                onSetCompleted(targetCount, true)
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }

                        val selector = if (isFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }

                        runCatching {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )

            // Overlay Canvas: Silueta de encuadre (3s) o Esqueleto minimalista Volt (#E6FF2B)
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (!isFramingComplete) {
                    drawGuidedSilhouette(posture = exercise.mlKitConfig.cameraPosture)
                } else {
                    val (srcW, srcH) = imageSize
                    if (srcW > 0 && srcH > 0) {
                        val scaleX = size.width / srcW.toFloat()
                        val scaleY = size.height / srcH.toFloat()
                        val scale = maxOf(scaleX, scaleY)
                        val offsetX = (size.width - srcW * scale) / 2f
                        val offsetY = (size.height - srcH * scale) / 2f

                        fun mapPt(pt: PosePoint2D): Offset {
                            val rawX = if (isFrontCamera) srcW - pt.x else pt.x
                            return Offset(rawX * scale + offsetX, pt.y * scale + offsetY)
                        }

                        SkeletonEdges.forEach { (a, b) ->
                            val pa = livePoints[a]
                            val pb = livePoints[b]
                            if (pa != null && pb != null &&
                                pa.inFrameLikelihood > 0.55f && pb.inFrameLikelihood > 0.55f
                            ) {
                                drawLine(
                                    color = VoltYellow.copy(alpha = 0.85f),
                                    start = mapPt(pa),
                                    end = mapPt(pb),
                                    strokeWidth = 6f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        val targetSet = setOf(
                            exercise.mlKitConfig.jointA,
                            exercise.mlKitConfig.jointB,
                            exercise.mlKitConfig.jointC
                        )
                        livePoints.forEach { (joint, pt) ->
                            if (pt.inFrameLikelihood > 0.55f) {
                                val isTarget = joint in targetSet
                                drawCircle(
                                    color = if (isTarget) VoltNeonGreen else VoltYellow,
                                    radius = if (isTarget) 11f else 7f,
                                    center = mapPt(pt)
                                )
                            }
                        }
                    }
                }
            }

            // Flip camera button (48.dp+ touch target)
            Surface(
                shape = RoundedCornerShape(50),
                color = VoltCarbonBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, VoltBorder),
                onClick = { isFrontCamera = !isFrontCamera },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = "Cambiar cámara frontal o trasera",
                        tint = VoltYellow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Top status badge (Encuadre 3s vs Serie en curso)
            Surface(
                shape = RoundedCornerShape(50),
                color = VoltCarbonBlack.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, if (isFramingComplete) VoltNeonGreen else VoltYellow),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = if (!isFramingComplete) {
                        if (alignedSinceMillis > 0L) {
                            "Encuadre perfecto: $framingSecondsRemaining..."
                        } else {
                            "Encuadre ${if (exercise.mlKitConfig.cameraPosture == CameraPosture.SIDE) "DE PERFIL" else "DE FRENTE"}"
                        }
                    } else {
                        "Serie $setNumber/$totalSets · ML Kit Local"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isFramingComplete) VoltNeonGreen else VoltYellow,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Bottom framing hint or giant live counter
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VoltCarbonBlack.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, VoltBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                if (!isFramingComplete) {
                    Text(
                        text = framingStatusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VoltPureWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column {
                            Text(
                                text = if (exercise.trackingType == TrackingType.REPS) "REPETICIONES" else "SEGUNDOS",
                                style = MaterialTheme.typography.labelSmall,
                                color = VoltYellow
                            )
                            Text(
                                text = "$currentCount / $targetCount",
                                style = EnWanMetricTextStyle.copy(fontSize = 36.sp),
                                color = VoltPureWhite
                            )
                        }
                        currentAngle?.let { deg ->
                            Text(
                                text = "${deg.toInt()}°",
                                style = MaterialTheme.typography.titleLarge,
                                color = VoltNeonGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Barra de progreso de la serie
        val progress = (currentCount.toFloat() / targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            color = VoltYellow,
            trackColor = VoltGraphite,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )

        // Controles de acción rápida y respaldo manual
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EnWanSecondaryButton(
                text = "Pausa / Molestia",
                leadingIcon = Icons.Rounded.Pause,
                onClick = onPauseOrDiscomfort,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_pose_pause_button")
            )
            EnWanSecondaryButton(
                text = "Conteo manual",
                leadingIcon = Icons.Rounded.TouchApp,
                onClick = onSwitchToManualFallback,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_switch_manual_button")
            )
        }

        EnWanPrimaryButton(
            text = "Completar serie manual ($currentCount/$targetCount)",
            leadingIcon = Icons.Rounded.CheckCircle,
            onClick = {
                if (!didFinishSet) {
                    didFinishSet = true
                    onSetCompleted(maxOf(currentCount, targetCount), false)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_complete_set_button")
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGuidedSilhouette(
    posture: CameraPosture
) {
    val stroke = Stroke(
        width = 5f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
    )
    val guideColor = VoltYellow.copy(alpha = 0.65f)
    val cx = size.width * 0.5f
    val headY = size.height * 0.16f
    val shoulderY = size.height * 0.27f
    val hipY = size.height * 0.50f
    val kneeY = size.height * 0.70f
    val ankleY = size.height * 0.87f

    drawCircle(color = guideColor, radius = size.minDimension * 0.06f, center = Offset(cx, headY), style = stroke)

    if (posture == CameraPosture.FRONT) {
        val shW = size.width * 0.14f
        val hipW = size.width * 0.09f
        val footW = size.width * 0.11f
        drawLine(guideColor, Offset(cx - shW, shoulderY), Offset(cx + shW, shoulderY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx - shW, shoulderY), Offset(cx - hipW, hipY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx + shW, shoulderY), Offset(cx + hipW, hipY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx - hipW, hipY), Offset(cx + hipW, hipY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx - hipW, hipY), Offset(cx - footW, kneeY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx - footW, kneeY), Offset(cx - footW, ankleY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx + hipW, hipY), Offset(cx + footW, kneeY), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx + footW, kneeY), Offset(cx + footW, ankleY), strokeWidth = 5f)
    } else {
        drawLine(guideColor, Offset(cx, headY + 28f), Offset(cx, hipY), strokeWidth = 6f)
        drawLine(guideColor, Offset(cx, shoulderY + 12f), Offset(cx + 38f, hipY + 10f), strokeWidth = 5f)
        drawLine(guideColor, Offset(cx, hipY), Offset(cx + 16f, kneeY), strokeWidth = 6f)
        drawLine(guideColor, Offset(cx + 16f, kneeY), Offset(cx - 4f, ankleY), strokeWidth = 6f)
    }
}
