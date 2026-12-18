package com.example.ui.animation

/**
 * Biblioteca de las 35 secuencias biomecánicas maestras con 4 fases suaves
 * (Posición inicial -> Excéntrica/bajada -> Tensión máxima -> Concéntrica/subida)
 * y ciclos de 2500 ms a 4000 ms para completar 2–3 repeticiones claras por tarjeta.
 */
internal object MasterMotionPoses {

    fun buildSpec(
        templateId: String,
        master: MasterMotionTemplate,
        prop: RigPropType,
        angleOverride: RigViewAngle? = null,
        durationOverrideMs: Int? = null
    ): ExerciseAnimationSpec {
        val base = when (master) {
            MasterMotionTemplate.SQUAT -> squatSpec()
            MasterMotionTemplate.BULGARIAN_SPLIT_SQUAT -> bulgarianSpec()
            MasterMotionTemplate.LUNGE -> lungeSpec()
            MasterMotionTemplate.PISTOL_SQUAT -> pistolSquatSpec()
            MasterMotionTemplate.DEADLIFT_HINGE -> deadliftHingeSpec()
            MasterMotionTemplate.GLUTE_BRIDGE_THRUST -> gluteBridgeSpec()
            MasterMotionTemplate.LEG_PRESS -> legPressSpec()
            MasterMotionTemplate.LEG_EXTENSION -> legExtensionSpec()
            MasterMotionTemplate.LEG_CURL -> legCurlSpec()
            MasterMotionTemplate.CALF_RAISE -> calfRaiseSpec()
            MasterMotionTemplate.WALL_PUSHUP_INCLINE -> wallInclinePushupSpec()
            MasterMotionTemplate.FLOOR_PUSHUP -> floorPushupSpec()
            MasterMotionTemplate.BENCH_PRESS -> benchPressSpec()
            MasterMotionTemplate.PEC_FLY -> pecFlySpec()
            MasterMotionTemplate.DIPS -> dipsSpec()
            MasterMotionTemplate.SHOULDER_PRESS -> shoulderPressSpec()
            MasterMotionTemplate.LATERAL_FRONT_RAISE -> lateralRaiseSpec()
            MasterMotionTemplate.PULL_DOWN_UP -> pullDownUpSpec()
            MasterMotionTemplate.BENT_OVER_ROW -> bentOverRowSpec()
            MasterMotionTemplate.SEATED_CABLE_ROW -> seatedRowSpec()
            MasterMotionTemplate.BICEPS_CURL -> bicepsCurlSpec()
            MasterMotionTemplate.TRICEPS_CABLE -> tricepsCableSpec()
            MasterMotionTemplate.PLANK_STABILITY -> plankSpec()
            MasterMotionTemplate.SIDE_PLANK -> sidePlankSpec()
            MasterMotionTemplate.MOUNTAIN_CLIMBER -> mountainClimberSpec()
            MasterMotionTemplate.CRUNCH_BICYCLE -> crunchBicycleSpec()
            MasterMotionTemplate.LEG_RAISE -> legRaiseSpec()
            MasterMotionTemplate.DEAD_BUG_HOLLOW -> deadBugSpec()
            MasterMotionTemplate.SUPERMAN_HOLD -> supermanSpec()
            MasterMotionTemplate.JUMPING_JACKS -> jumpingJacksSpec()
            MasterMotionTemplate.BURPEE_CARDIO -> burpeeSpec()
            MasterMotionTemplate.HIGH_KNEES_SKATERS -> highKneesSpec()
            MasterMotionTemplate.SHOULDER_MOBILITY -> shoulderMobilitySpec()
            MasterMotionTemplate.SPINE_HIP_MOBILITY -> spineHipMobilitySpec()
            MasterMotionTemplate.STRETCH_HOLD -> stretchHoldSpec()
        }
        return base.copy(
            templateId = templateId,
            masterTemplate = master,
            propType = prop,
            viewAngle = angleOverride ?: base.viewAngle,
            cycleDurationMs = (durationOverrideMs ?: base.cycleDurationMs).coerceIn(2500, 4000)
        )
    }

    private fun cycle(
        start: RigPose,
        eccentric: RigPose,
        peak: RigPose,
        concentric: RigPose = eccentric,
        startLabel: String,
        eccentricLabel: String,
        peakLabel: String,
        concentricLabel: String,
        downArrow: MotionArrow,
        upArrow: MotionArrow
    ) = listOf(
        KeyframePose(0.00f, start, startLabel, downArrow),
        KeyframePose(0.35f, eccentric, eccentricLabel, downArrow),
        KeyframePose(0.55f, peak, peakLabel, upArrow),
        KeyframePose(0.85f, concentric, concentricLabel, upArrow),
        KeyframePose(1.00f, start, startLabel, downArrow)
    )

    private fun spec(
        master: MasterMotionTemplate,
        angle: RigViewAngle,
        durationMs: Int,
        frames: List<KeyframePose>
    ) = ExerciseAnimationSpec(
        templateId = "",
        masterTemplate = master,
        viewAngle = angle,
        cycleDurationMs = durationMs,
        propType = RigPropType.NONE,
        keyframes = frames
    )

    private fun squatSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.50f, 0.17f), neck = JointPoint(0.50f, 0.24f),
            shoulder = JointPoint(0.49f, 0.28f), elbow = JointPoint(0.58f, 0.36f), wrist = JointPoint(0.67f, 0.31f),
            hip = JointPoint(0.48f, 0.52f), knee = JointPoint(0.51f, 0.70f), ankle = JointPoint(0.49f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.48f, 0.27f), neck = JointPoint(0.47f, 0.34f),
            shoulder = JointPoint(0.46f, 0.38f), elbow = JointPoint(0.57f, 0.41f), wrist = JointPoint(0.68f, 0.36f),
            hip = JointPoint(0.40f, 0.60f), knee = JointPoint(0.55f, 0.71f), ankle = JointPoint(0.49f, 0.88f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.47f, 0.37f), neck = JointPoint(0.45f, 0.44f),
            shoulder = JointPoint(0.44f, 0.48f), elbow = JointPoint(0.58f, 0.47f), wrist = JointPoint(0.70f, 0.42f),
            hip = JointPoint(0.36f, 0.69f), knee = JointPoint(0.58f, 0.71f), ankle = JointPoint(0.49f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.SQUAT, RigViewAngle.SIDE, 3200,
            cycle(
                top, mid, bottom, mid,
                "Pecho firme", "Baja en 2s", "Rompe paralelo", "Sube explosivo",
                MotionArrow(JointPoint(0.28f, 0.44f), JointPoint(0.28f, 0.70f)),
                MotionArrow(JointPoint(0.28f, 0.70f), JointPoint(0.28f, 0.44f))
            )
        )
    }

    private fun bulgarianSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.52f, 0.20f), neck = JointPoint(0.52f, 0.27f),
            shoulder = JointPoint(0.51f, 0.31f), elbow = JointPoint(0.53f, 0.44f), wrist = JointPoint(0.54f, 0.56f),
            hip = JointPoint(0.50f, 0.53f), knee = JointPoint(0.57f, 0.71f), ankle = JointPoint(0.58f, 0.88f),
            farKnee = JointPoint(0.37f, 0.68f), farAnkle = JointPoint(0.26f, 0.66f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.53f, 0.28f), neck = JointPoint(0.52f, 0.35f),
            shoulder = JointPoint(0.51f, 0.39f), elbow = JointPoint(0.53f, 0.51f), wrist = JointPoint(0.54f, 0.62f),
            hip = JointPoint(0.49f, 0.60f), knee = JointPoint(0.59f, 0.72f), ankle = JointPoint(0.58f, 0.88f),
            farKnee = JointPoint(0.38f, 0.75f), farAnkle = JointPoint(0.26f, 0.66f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.54f, 0.35f), neck = JointPoint(0.53f, 0.42f),
            shoulder = JointPoint(0.52f, 0.46f), elbow = JointPoint(0.54f, 0.58f), wrist = JointPoint(0.55f, 0.69f),
            hip = JointPoint(0.48f, 0.66f), knee = JointPoint(0.61f, 0.73f), ankle = JointPoint(0.58f, 0.88f),
            farKnee = JointPoint(0.39f, 0.82f), farAnkle = JointPoint(0.26f, 0.66f)
        )
        return spec(
            MasterMotionTemplate.BULGARIAN_SPLIT_SQUAT, RigViewAngle.SIDE, 3300,
            cycle(
                top, mid, bottom, mid,
                "Equilibrio firme", "Baja vertical", "Tensión máxima", "Empuja con talón",
                MotionArrow(JointPoint(0.73f, 0.46f), JointPoint(0.73f, 0.70f)),
                MotionArrow(JointPoint(0.73f, 0.70f), JointPoint(0.73f, 0.46f))
            )
        )
    }

    private fun lungeSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.52f, 0.18f), neck = JointPoint(0.52f, 0.25f),
            shoulder = JointPoint(0.51f, 0.29f), elbow = JointPoint(0.52f, 0.42f), wrist = JointPoint(0.53f, 0.54f),
            hip = JointPoint(0.51f, 0.52f), knee = JointPoint(0.54f, 0.70f), ankle = JointPoint(0.54f, 0.88f),
            farKnee = JointPoint(0.46f, 0.70f), farAnkle = JointPoint(0.44f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.52f, 0.27f), neck = JointPoint(0.51f, 0.34f),
            shoulder = JointPoint(0.50f, 0.38f), elbow = JointPoint(0.51f, 0.50f), wrist = JointPoint(0.52f, 0.62f),
            hip = JointPoint(0.49f, 0.60f), knee = JointPoint(0.61f, 0.71f), ankle = JointPoint(0.60f, 0.88f),
            farKnee = JointPoint(0.39f, 0.75f), farAnkle = JointPoint(0.30f, 0.86f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.53f, 0.35f), neck = JointPoint(0.52f, 0.42f),
            shoulder = JointPoint(0.51f, 0.46f), elbow = JointPoint(0.52f, 0.58f), wrist = JointPoint(0.53f, 0.69f),
            hip = JointPoint(0.49f, 0.66f), knee = JointPoint(0.63f, 0.72f), ankle = JointPoint(0.61f, 0.88f),
            farKnee = JointPoint(0.39f, 0.84f), farAnkle = JointPoint(0.28f, 0.86f)
        )
        return spec(
            MasterMotionTemplate.LUNGE, RigViewAngle.SIDE, 3200,
            cycle(
                top, mid, bottom, mid,
                "Paso largo atrás", "Baja en control", "90° en ambas piernas", "Empuja al frente",
                MotionArrow(JointPoint(0.75f, 0.48f), JointPoint(0.75f, 0.72f)),
                MotionArrow(JointPoint(0.75f, 0.72f), JointPoint(0.75f, 0.48f))
            )
        )
    }

    private fun pistolSquatSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.48f, 0.18f), neck = JointPoint(0.48f, 0.25f),
            shoulder = JointPoint(0.47f, 0.29f), elbow = JointPoint(0.59f, 0.33f), wrist = JointPoint(0.70f, 0.32f),
            hip = JointPoint(0.47f, 0.52f), knee = JointPoint(0.50f, 0.70f), ankle = JointPoint(0.49f, 0.88f),
            farKnee = JointPoint(0.62f, 0.60f), farAnkle = JointPoint(0.74f, 0.64f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.46f, 0.30f), neck = JointPoint(0.45f, 0.37f),
            shoulder = JointPoint(0.44f, 0.41f), elbow = JointPoint(0.58f, 0.43f), wrist = JointPoint(0.70f, 0.41f),
            hip = JointPoint(0.39f, 0.62f), knee = JointPoint(0.53f, 0.72f), ankle = JointPoint(0.49f, 0.88f),
            farKnee = JointPoint(0.62f, 0.65f), farAnkle = JointPoint(0.76f, 0.67f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.44f, 0.42f), neck = JointPoint(0.42f, 0.49f),
            shoulder = JointPoint(0.41f, 0.53f), elbow = JointPoint(0.57f, 0.53f), wrist = JointPoint(0.70f, 0.51f),
            hip = JointPoint(0.34f, 0.71f), knee = JointPoint(0.55f, 0.74f), ankle = JointPoint(0.49f, 0.88f),
            farKnee = JointPoint(0.62f, 0.74f), farAnkle = JointPoint(0.78f, 0.76f)
        )
        return spec(
            MasterMotionTemplate.PISTOL_SQUAT, RigViewAngle.SIDE, 3600,
            cycle(
                top, mid, bottom, mid,
                "Pierna al frente", "Desciende lento", "Toca banco suave", "Sube con fuerza",
                MotionArrow(JointPoint(0.24f, 0.48f), JointPoint(0.24f, 0.72f)),
                MotionArrow(JointPoint(0.24f, 0.72f), JointPoint(0.24f, 0.48f))
            )
        )
    }

    private fun deadliftHingeSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.50f, 0.17f), neck = JointPoint(0.50f, 0.24f),
            shoulder = JointPoint(0.49f, 0.29f), elbow = JointPoint(0.51f, 0.42f), wrist = JointPoint(0.53f, 0.55f),
            hip = JointPoint(0.48f, 0.52f), knee = JointPoint(0.51f, 0.70f), ankle = JointPoint(0.50f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.59f, 0.28f), neck = JointPoint(0.56f, 0.34f),
            shoulder = JointPoint(0.54f, 0.38f), elbow = JointPoint(0.54f, 0.51f), wrist = JointPoint(0.54f, 0.64f),
            hip = JointPoint(0.39f, 0.53f), knee = JointPoint(0.50f, 0.71f), ankle = JointPoint(0.50f, 0.88f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.69f, 0.41f), neck = JointPoint(0.64f, 0.45f),
            shoulder = JointPoint(0.61f, 0.47f), elbow = JointPoint(0.60f, 0.59f), wrist = JointPoint(0.59f, 0.71f),
            hip = JointPoint(0.34f, 0.54f), knee = JointPoint(0.49f, 0.72f), ankle = JointPoint(0.50f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.DEADLIFT_HINGE, RigViewAngle.SIDE, 3300,
            cycle(
                top, mid, bottom, mid,
                "Espalda neutra", "Cadera atrás", "Estira femoral", "Glúteos al frente",
                MotionArrow(JointPoint(0.44f, 0.48f), JointPoint(0.24f, 0.48f)),
                MotionArrow(JointPoint(0.24f, 0.48f), JointPoint(0.44f, 0.48f))
            )
        )
    }

    private fun gluteBridgeSpec(): ExerciseAnimationSpec {
        val down = RigPose.side(
            head = JointPoint(0.21f, 0.79f), neck = JointPoint(0.28f, 0.81f),
            shoulder = JointPoint(0.33f, 0.82f), elbow = JointPoint(0.42f, 0.85f), wrist = JointPoint(0.51f, 0.86f),
            hip = JointPoint(0.54f, 0.83f), knee = JointPoint(0.68f, 0.65f), ankle = JointPoint(0.76f, 0.86f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.21f, 0.79f), neck = JointPoint(0.28f, 0.80f),
            shoulder = JointPoint(0.33f, 0.80f), elbow = JointPoint(0.43f, 0.84f), wrist = JointPoint(0.52f, 0.86f),
            hip = JointPoint(0.54f, 0.72f), knee = JointPoint(0.68f, 0.64f), ankle = JointPoint(0.76f, 0.86f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.21f, 0.79f), neck = JointPoint(0.28f, 0.78f),
            shoulder = JointPoint(0.33f, 0.79f), elbow = JointPoint(0.44f, 0.83f), wrist = JointPoint(0.53f, 0.86f),
            hip = JointPoint(0.55f, 0.61f), knee = JointPoint(0.69f, 0.62f), ankle = JointPoint(0.76f, 0.86f)
        )
        return spec(
            MasterMotionTemplate.GLUTE_BRIDGE_THRUST, RigViewAngle.SIDE, 2900,
            cycle(
                down, mid, peak, mid,
                "Talones firmes", "Empuja cadera", "Aprieta glúteos 1s", "Controla bajada",
                MotionArrow(JointPoint(0.55f, 0.78f), JointPoint(0.55f, 0.52f)),
                MotionArrow(JointPoint(0.55f, 0.52f), JointPoint(0.55f, 0.78f))
            )
        )
    }

    private fun legPressSpec(): ExerciseAnimationSpec {
        val ext = RigPose.side(
            head = JointPoint(0.24f, 0.56f), neck = JointPoint(0.28f, 0.62f),
            shoulder = JointPoint(0.31f, 0.66f), elbow = JointPoint(0.38f, 0.74f), wrist = JointPoint(0.47f, 0.75f),
            hip = JointPoint(0.41f, 0.78f), knee = JointPoint(0.60f, 0.58f), ankle = JointPoint(0.77f, 0.39f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.24f, 0.56f), neck = JointPoint(0.28f, 0.62f),
            shoulder = JointPoint(0.31f, 0.66f), elbow = JointPoint(0.38f, 0.74f), wrist = JointPoint(0.47f, 0.75f),
            hip = JointPoint(0.41f, 0.78f), knee = JointPoint(0.53f, 0.58f), ankle = JointPoint(0.69f, 0.45f)
        )
        val deep = RigPose.side(
            head = JointPoint(0.24f, 0.56f), neck = JointPoint(0.28f, 0.62f),
            shoulder = JointPoint(0.31f, 0.66f), elbow = JointPoint(0.38f, 0.74f), wrist = JointPoint(0.47f, 0.75f),
            hip = JointPoint(0.41f, 0.78f), knee = JointPoint(0.46f, 0.58f), ankle = JointPoint(0.61f, 0.52f)
        )
        return spec(
            MasterMotionTemplate.LEG_PRESS, RigViewAngle.SIDE, 3100,
            cycle(
                ext, mid, deep, mid,
                "Espalda pegada", "Baja a 90°", "Sin despegar sacro", "Empuja con talones",
                MotionArrow(JointPoint(0.77f, 0.32f), JointPoint(0.60f, 0.47f)),
                MotionArrow(JointPoint(0.60f, 0.47f), JointPoint(0.77f, 0.32f))
            )
        )
    }

    private fun legExtensionSpec(): ExerciseAnimationSpec {
        val down = RigPose.side(
            head = JointPoint(0.33f, 0.25f), neck = JointPoint(0.33f, 0.32f),
            shoulder = JointPoint(0.33f, 0.37f), elbow = JointPoint(0.39f, 0.49f), wrist = JointPoint(0.46f, 0.58f),
            hip = JointPoint(0.37f, 0.58f), knee = JointPoint(0.56f, 0.58f), ankle = JointPoint(0.55f, 0.82f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.33f, 0.25f), neck = JointPoint(0.33f, 0.32f),
            shoulder = JointPoint(0.33f, 0.37f), elbow = JointPoint(0.39f, 0.49f), wrist = JointPoint(0.46f, 0.58f),
            hip = JointPoint(0.37f, 0.58f), knee = JointPoint(0.56f, 0.58f), ankle = JointPoint(0.69f, 0.72f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.33f, 0.25f), neck = JointPoint(0.33f, 0.32f),
            shoulder = JointPoint(0.33f, 0.37f), elbow = JointPoint(0.39f, 0.49f), wrist = JointPoint(0.46f, 0.58f),
            hip = JointPoint(0.37f, 0.58f), knee = JointPoint(0.56f, 0.58f), ankle = JointPoint(0.78f, 0.58f)
        )
        return spec(
            MasterMotionTemplate.LEG_EXTENSION, RigViewAngle.SIDE, 2800,
            cycle(
                down, mid, peak, mid,
                "Rodilla alineada", "Extiende arriba", "Pausa 1s cuádriceps", "Frena la bajada",
                MotionArrow(JointPoint(0.60f, 0.82f), JointPoint(0.80f, 0.62f)),
                MotionArrow(JointPoint(0.80f, 0.62f), JointPoint(0.60f, 0.82f))
            )
        )
    }

    private fun legCurlSpec(): ExerciseAnimationSpec {
        val ext = RigPose.side(
            head = JointPoint(0.24f, 0.48f), neck = JointPoint(0.29f, 0.53f),
            shoulder = JointPoint(0.33f, 0.57f), elbow = JointPoint(0.33f, 0.69f), wrist = JointPoint(0.39f, 0.74f),
            hip = JointPoint(0.53f, 0.60f), knee = JointPoint(0.72f, 0.63f), ankle = JointPoint(0.88f, 0.65f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.24f, 0.48f), neck = JointPoint(0.29f, 0.53f),
            shoulder = JointPoint(0.33f, 0.57f), elbow = JointPoint(0.33f, 0.69f), wrist = JointPoint(0.39f, 0.74f),
            hip = JointPoint(0.53f, 0.60f), knee = JointPoint(0.72f, 0.63f), ankle = JointPoint(0.81f, 0.49f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.24f, 0.48f), neck = JointPoint(0.29f, 0.53f),
            shoulder = JointPoint(0.33f, 0.57f), elbow = JointPoint(0.33f, 0.69f), wrist = JointPoint(0.39f, 0.74f),
            hip = JointPoint(0.53f, 0.60f), knee = JointPoint(0.72f, 0.63f), ankle = JointPoint(0.65f, 0.43f)
        )
        return spec(
            MasterMotionTemplate.LEG_CURL, RigViewAngle.SIDE, 2900,
            cycle(
                ext, mid, peak, mid,
                "Cadera pegada", "Flexiona femoral", "Contracción 1s", "Regresa en 2s",
                MotionArrow(JointPoint(0.88f, 0.58f), JointPoint(0.68f, 0.38f)),
                MotionArrow(JointPoint(0.68f, 0.38f), JointPoint(0.88f, 0.58f))
            )
        )
    }

    private fun calfRaiseSpec(): ExerciseAnimationSpec {
        val down = RigPose.side(
            head = JointPoint(0.50f, 0.19f), neck = JointPoint(0.50f, 0.26f),
            shoulder = JointPoint(0.49f, 0.30f), elbow = JointPoint(0.50f, 0.43f), wrist = JointPoint(0.51f, 0.55f),
            hip = JointPoint(0.49f, 0.54f), knee = JointPoint(0.50f, 0.72f), ankle = JointPoint(0.49f, 0.90f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.50f, 0.17f), neck = JointPoint(0.50f, 0.24f),
            shoulder = JointPoint(0.49f, 0.28f), elbow = JointPoint(0.50f, 0.41f), wrist = JointPoint(0.51f, 0.53f),
            hip = JointPoint(0.49f, 0.52f), knee = JointPoint(0.50f, 0.70f), ankle = JointPoint(0.49f, 0.87f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.50f, 0.14f), neck = JointPoint(0.50f, 0.21f),
            shoulder = JointPoint(0.49f, 0.25f), elbow = JointPoint(0.50f, 0.38f), wrist = JointPoint(0.51f, 0.50f),
            hip = JointPoint(0.49f, 0.49f), knee = JointPoint(0.50f, 0.67f), ankle = JointPoint(0.49f, 0.83f)
        )
        return spec(
            MasterMotionTemplate.CALF_RAISE, RigViewAngle.SIDE, 2700,
            cycle(
                down, mid, peak, mid,
                "Estira talón 1s", "Sube en puntas", "Aprieta arriba 1s", "Baja sin rebotar",
                MotionArrow(JointPoint(0.62f, 0.88f), JointPoint(0.62f, 0.72f)),
                MotionArrow(JointPoint(0.62f, 0.72f), JointPoint(0.62f, 0.88f))
            )
        )
    }

    private fun wallInclinePushupSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.53f, 0.27f), neck = JointPoint(0.51f, 0.33f),
            shoulder = JointPoint(0.50f, 0.37f), elbow = JointPoint(0.61f, 0.41f), wrist = JointPoint(0.73f, 0.45f),
            hip = JointPoint(0.39f, 0.61f), knee = JointPoint(0.31f, 0.74f), ankle = JointPoint(0.24f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.60f, 0.33f), neck = JointPoint(0.58f, 0.38f),
            shoulder = JointPoint(0.57f, 0.42f), elbow = JointPoint(0.62f, 0.49f), wrist = JointPoint(0.73f, 0.45f),
            hip = JointPoint(0.42f, 0.63f), knee = JointPoint(0.33f, 0.76f), ankle = JointPoint(0.24f, 0.88f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.67f, 0.39f), neck = JointPoint(0.65f, 0.43f),
            shoulder = JointPoint(0.64f, 0.46f), elbow = JointPoint(0.59f, 0.56f), wrist = JointPoint(0.73f, 0.45f),
            hip = JointPoint(0.46f, 0.66f), knee = JointPoint(0.35f, 0.77f), ankle = JointPoint(0.24f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.WALL_PUSHUP_INCLINE, RigViewAngle.SIDE, 2900,
            cycle(
                top, mid, bottom, mid,
                "Cuerpo en línea", "Acerca pecho", "Codos a 45°", "Empuja firme",
                MotionArrow(JointPoint(0.54f, 0.25f), JointPoint(0.68f, 0.37f)),
                MotionArrow(JointPoint(0.68f, 0.37f), JointPoint(0.54f, 0.25f))
            )
        )
    }

    private fun floorPushupSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.73f, 0.47f), neck = JointPoint(0.68f, 0.51f),
            shoulder = JointPoint(0.65f, 0.54f), elbow = JointPoint(0.67f, 0.69f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.44f, 0.67f), knee = JointPoint(0.31f, 0.75f), ankle = JointPoint(0.18f, 0.84f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.74f, 0.56f), neck = JointPoint(0.69f, 0.60f),
            shoulder = JointPoint(0.66f, 0.62f), elbow = JointPoint(0.60f, 0.72f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.44f, 0.72f), knee = JointPoint(0.31f, 0.78f), ankle = JointPoint(0.18f, 0.84f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.75f, 0.67f), neck = JointPoint(0.70f, 0.70f),
            shoulder = JointPoint(0.67f, 0.71f), elbow = JointPoint(0.56f, 0.74f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.44f, 0.77f), knee = JointPoint(0.31f, 0.80f), ankle = JointPoint(0.18f, 0.84f)
        )
        return spec(
            MasterMotionTemplate.FLOOR_PUSHUP, RigViewAngle.SIDE, 2900,
            cycle(
                top, mid, bottom, mid,
                "Abdomen tenso", "Baja en 2s", "Pecho cerca del suelo", "Empuja explosivo",
                MotionArrow(JointPoint(0.78f, 0.48f), JointPoint(0.78f, 0.70f)),
                MotionArrow(JointPoint(0.78f, 0.70f), JointPoint(0.78f, 0.48f))
            )
        )
    }

    private fun benchPressSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.24f, 0.58f), neck = JointPoint(0.29f, 0.62f),
            shoulder = JointPoint(0.34f, 0.63f), elbow = JointPoint(0.35f, 0.47f), wrist = JointPoint(0.35f, 0.31f),
            hip = JointPoint(0.55f, 0.64f), knee = JointPoint(0.69f, 0.66f), ankle = JointPoint(0.71f, 0.86f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.24f, 0.58f), neck = JointPoint(0.29f, 0.62f),
            shoulder = JointPoint(0.34f, 0.63f), elbow = JointPoint(0.38f, 0.57f), wrist = JointPoint(0.36f, 0.43f),
            hip = JointPoint(0.55f, 0.64f), knee = JointPoint(0.69f, 0.66f), ankle = JointPoint(0.71f, 0.86f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.24f, 0.58f), neck = JointPoint(0.29f, 0.62f),
            shoulder = JointPoint(0.34f, 0.63f), elbow = JointPoint(0.41f, 0.69f), wrist = JointPoint(0.38f, 0.54f),
            hip = JointPoint(0.55f, 0.64f), knee = JointPoint(0.69f, 0.66f), ankle = JointPoint(0.71f, 0.86f)
        )
        return spec(
            MasterMotionTemplate.BENCH_PRESS, RigViewAngle.SIDE, 3000,
            cycle(
                top, mid, bottom, mid,
                "Escápulas retraídas", "Baja al esternón", "Pausa controlada", "Empuja firme",
                MotionArrow(JointPoint(0.46f, 0.30f), JointPoint(0.46f, 0.54f)),
                MotionArrow(JointPoint(0.46f, 0.54f), JointPoint(0.46f, 0.30f))
            )
        )
    }

    private fun pecFlySpec(): ExerciseAnimationSpec {
        val open = RigPose.symmetric(
            headY = 0.22f, neckY = 0.29f,
            shoulderOffset = JointPoint(0.09f, 0.33f),
            elbowOffset = JointPoint(0.21f, 0.36f),
            wristOffset = JointPoint(0.27f, 0.39f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.08f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.86f)
        )
        val mid = RigPose.symmetric(
            headY = 0.22f, neckY = 0.29f,
            shoulderOffset = JointPoint(0.09f, 0.33f),
            elbowOffset = JointPoint(0.16f, 0.37f),
            wristOffset = JointPoint(0.16f, 0.38f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.08f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.86f)
        )
        val closed = RigPose.symmetric(
            headY = 0.22f, neckY = 0.29f,
            shoulderOffset = JointPoint(0.09f, 0.33f),
            elbowOffset = JointPoint(0.11f, 0.39f),
            wristOffset = JointPoint(0.04f, 0.38f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.08f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.86f)
        )
        return spec(
            MasterMotionTemplate.PEC_FLY, RigViewAngle.FRONT, 2900,
            cycle(
                open, mid, closed, mid,
                "Pecho abierto", "Cierra al centro", "Contracción 1s", "Abre controlado",
                MotionArrow(JointPoint(0.22f, 0.35f), JointPoint(0.45f, 0.35f)),
                MotionArrow(JointPoint(0.45f, 0.35f), JointPoint(0.22f, 0.35f))
            )
        )
    }

    private fun dipsSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.49f, 0.22f), neck = JointPoint(0.48f, 0.28f),
            shoulder = JointPoint(0.47f, 0.32f), elbow = JointPoint(0.46f, 0.44f), wrist = JointPoint(0.47f, 0.56f),
            hip = JointPoint(0.46f, 0.54f), knee = JointPoint(0.45f, 0.71f), ankle = JointPoint(0.40f, 0.85f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.51f, 0.30f), neck = JointPoint(0.49f, 0.36f),
            shoulder = JointPoint(0.48f, 0.40f), elbow = JointPoint(0.40f, 0.48f), wrist = JointPoint(0.47f, 0.56f),
            hip = JointPoint(0.45f, 0.61f), knee = JointPoint(0.44f, 0.75f), ankle = JointPoint(0.39f, 0.86f)
        )
        val bottom = RigPose.side(
            head = JointPoint(0.52f, 0.38f), neck = JointPoint(0.50f, 0.44f),
            shoulder = JointPoint(0.49f, 0.48f), elbow = JointPoint(0.36f, 0.50f), wrist = JointPoint(0.47f, 0.56f),
            hip = JointPoint(0.44f, 0.67f), knee = JointPoint(0.44f, 0.78f), ankle = JointPoint(0.39f, 0.87f)
        )
        return spec(
            MasterMotionTemplate.DIPS, RigViewAngle.SIDE, 2900,
            cycle(
                top, mid, bottom, mid,
                "Hombros abajo", "Baja a 90°", "Controla abajo", "Empuja vertical",
                MotionArrow(JointPoint(0.64f, 0.32f), JointPoint(0.64f, 0.56f)),
                MotionArrow(JointPoint(0.64f, 0.56f), JointPoint(0.64f, 0.32f))
            )
        )
    }

    private fun shoulderPressSpec(): ExerciseAnimationSpec {
        val down = RigPose.symmetric(
            headY = 0.22f, neckY = 0.29f,
            shoulderOffset = JointPoint(0.09f, 0.33f),
            elbowOffset = JointPoint(0.16f, 0.41f),
            wristOffset = JointPoint(0.15f, 0.29f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val mid = RigPose.symmetric(
            headY = 0.22f, neckY = 0.29f,
            shoulderOffset = JointPoint(0.09f, 0.33f),
            elbowOffset = JointPoint(0.13f, 0.31f),
            wristOffset = JointPoint(0.12f, 0.20f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val up = RigPose.symmetric(
            headY = 0.22f, neckY = 0.29f,
            shoulderOffset = JointPoint(0.09f, 0.33f),
            elbowOffset = JointPoint(0.10f, 0.22f),
            wristOffset = JointPoint(0.09f, 0.11f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.SHOULDER_PRESS, RigViewAngle.FRONT, 2900,
            cycle(
                down, mid, up, mid,
                "Abdomen firme", "Empuja arriba", "Brazos alineados", "Baja en 2s",
                MotionArrow(JointPoint(0.27f, 0.32f), JointPoint(0.27f, 0.12f)),
                MotionArrow(JointPoint(0.27f, 0.12f), JointPoint(0.27f, 0.32f))
            )
        )
    }

    private fun lateralRaiseSpec(): ExerciseAnimationSpec {
        val down = RigPose.symmetric(
            headY = 0.20f, neckY = 0.27f,
            shoulderOffset = JointPoint(0.09f, 0.31f),
            elbowOffset = JointPoint(0.12f, 0.43f),
            wristOffset = JointPoint(0.12f, 0.55f),
            hipOffset = JointPoint(0.06f, 0.55f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val mid = RigPose.symmetric(
            headY = 0.20f, neckY = 0.27f,
            shoulderOffset = JointPoint(0.09f, 0.31f),
            elbowOffset = JointPoint(0.19f, 0.38f),
            wristOffset = JointPoint(0.27f, 0.44f),
            hipOffset = JointPoint(0.06f, 0.55f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val up = RigPose.symmetric(
            headY = 0.20f, neckY = 0.27f,
            shoulderOffset = JointPoint(0.09f, 0.31f),
            elbowOffset = JointPoint(0.22f, 0.31f),
            wristOffset = JointPoint(0.34f, 0.32f),
            hipOffset = JointPoint(0.06f, 0.55f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.LATERAL_FRONT_RAISE, RigViewAngle.FRONT, 2800,
            cycle(
                down, mid, up, mid,
                "Sin impulso", "Sube por los codos", "Altura de hombros", "Baja en 2s",
                MotionArrow(JointPoint(0.16f, 0.50f), JointPoint(0.16f, 0.28f)),
                MotionArrow(JointPoint(0.16f, 0.28f), JointPoint(0.16f, 0.50f))
            )
        )
    }

    private fun pullDownUpSpec(): ExerciseAnimationSpec {
        val top = RigPose.symmetric(
            headY = 0.29f, neckY = 0.36f,
            shoulderOffset = JointPoint(0.09f, 0.39f),
            elbowOffset = JointPoint(0.13f, 0.28f),
            wristOffset = JointPoint(0.17f, 0.16f),
            hipOffset = JointPoint(0.06f, 0.61f),
            kneeOffset = JointPoint(0.07f, 0.75f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val mid = RigPose.symmetric(
            headY = 0.29f, neckY = 0.36f,
            shoulderOffset = JointPoint(0.09f, 0.39f),
            elbowOffset = JointPoint(0.16f, 0.35f),
            wristOffset = JointPoint(0.16f, 0.26f),
            hipOffset = JointPoint(0.06f, 0.61f),
            kneeOffset = JointPoint(0.07f, 0.75f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val peak = RigPose.symmetric(
            headY = 0.29f, neckY = 0.36f,
            shoulderOffset = JointPoint(0.09f, 0.39f),
            elbowOffset = JointPoint(0.15f, 0.48f),
            wristOffset = JointPoint(0.12f, 0.38f),
            hipOffset = JointPoint(0.06f, 0.61f),
            kneeOffset = JointPoint(0.07f, 0.75f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.PULL_DOWN_UP, RigViewAngle.FRONT, 3000,
            cycle(
                top, mid, peak, mid,
                "Deprime hombros", "Codos abajo", "Aprieta dorsales 1s", "Estira arriba",
                MotionArrow(JointPoint(0.24f, 0.22f), JointPoint(0.24f, 0.46f)),
                MotionArrow(JointPoint(0.24f, 0.46f), JointPoint(0.24f, 0.22f))
            )
        )
    }

    private fun bentOverRowSpec(): ExerciseAnimationSpec {
        val down = RigPose.side(
            head = JointPoint(0.69f, 0.37f), neck = JointPoint(0.64f, 0.41f),
            shoulder = JointPoint(0.61f, 0.43f), elbow = JointPoint(0.61f, 0.56f), wrist = JointPoint(0.61f, 0.69f),
            hip = JointPoint(0.37f, 0.53f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.48f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.69f, 0.37f), neck = JointPoint(0.64f, 0.41f),
            shoulder = JointPoint(0.61f, 0.43f), elbow = JointPoint(0.55f, 0.51f), wrist = JointPoint(0.58f, 0.61f),
            hip = JointPoint(0.37f, 0.53f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.48f, 0.88f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.69f, 0.37f), neck = JointPoint(0.64f, 0.41f),
            shoulder = JointPoint(0.61f, 0.43f), elbow = JointPoint(0.46f, 0.40f), wrist = JointPoint(0.52f, 0.51f),
            hip = JointPoint(0.37f, 0.53f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.48f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.BENT_OVER_ROW, RigViewAngle.SIDE, 2900,
            cycle(
                down, mid, peak, mid,
                "Espalda bloqueada", "Tira al ombligo", "Junta escápulas 1s", "Baja en control",
                MotionArrow(JointPoint(0.68f, 0.68f), JointPoint(0.52f, 0.47f)),
                MotionArrow(JointPoint(0.52f, 0.47f), JointPoint(0.68f, 0.68f))
            )
        )
    }

    private fun seatedRowSpec(): ExerciseAnimationSpec {
        val ext = RigPose.side(
            head = JointPoint(0.34f, 0.27f), neck = JointPoint(0.34f, 0.34f),
            shoulder = JointPoint(0.35f, 0.39f), elbow = JointPoint(0.48f, 0.42f), wrist = JointPoint(0.62f, 0.43f),
            hip = JointPoint(0.36f, 0.62f), knee = JointPoint(0.56f, 0.64f), ankle = JointPoint(0.75f, 0.67f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.33f, 0.27f), neck = JointPoint(0.33f, 0.34f),
            shoulder = JointPoint(0.34f, 0.39f), elbow = JointPoint(0.38f, 0.46f), wrist = JointPoint(0.51f, 0.47f),
            hip = JointPoint(0.36f, 0.62f), knee = JointPoint(0.56f, 0.64f), ankle = JointPoint(0.75f, 0.67f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.32f, 0.27f), neck = JointPoint(0.32f, 0.34f),
            shoulder = JointPoint(0.33f, 0.39f), elbow = JointPoint(0.24f, 0.49f), wrist = JointPoint(0.39f, 0.51f),
            hip = JointPoint(0.36f, 0.62f), knee = JointPoint(0.56f, 0.64f), ankle = JointPoint(0.75f, 0.67f)
        )
        return spec(
            MasterMotionTemplate.SEATED_CABLE_ROW, RigViewAngle.SIDE, 2900,
            cycle(
                ext, mid, peak, mid,
                "Torso erguido", "Jala hacia ti", "Aprieta espalda 1s", "Estira sin encorvar",
                MotionArrow(JointPoint(0.64f, 0.36f), JointPoint(0.38f, 0.36f)),
                MotionArrow(JointPoint(0.38f, 0.36f), JointPoint(0.64f, 0.36f))
            )
        )
    }

    private fun bicepsCurlSpec(): ExerciseAnimationSpec {
        val down = RigPose.side(
            head = JointPoint(0.49f, 0.19f), neck = JointPoint(0.49f, 0.26f),
            shoulder = JointPoint(0.48f, 0.30f), elbow = JointPoint(0.49f, 0.44f), wrist = JointPoint(0.51f, 0.58f),
            hip = JointPoint(0.48f, 0.54f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.49f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.49f, 0.19f), neck = JointPoint(0.49f, 0.26f),
            shoulder = JointPoint(0.48f, 0.30f), elbow = JointPoint(0.49f, 0.44f), wrist = JointPoint(0.62f, 0.44f),
            hip = JointPoint(0.48f, 0.54f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.49f, 0.88f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.49f, 0.19f), neck = JointPoint(0.49f, 0.26f),
            shoulder = JointPoint(0.48f, 0.30f), elbow = JointPoint(0.50f, 0.44f), wrist = JointPoint(0.56f, 0.30f),
            hip = JointPoint(0.48f, 0.54f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.49f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.BICEPS_CURL, RigViewAngle.SIDE, 2700,
            cycle(
                down, mid, peak, mid,
                "Codos pegados", "Sube en arco", "Contracción 1s", "Baja en 2s",
                MotionArrow(JointPoint(0.62f, 0.56f), JointPoint(0.62f, 0.32f)),
                MotionArrow(JointPoint(0.62f, 0.32f), JointPoint(0.62f, 0.56f))
            )
        )
    }

    private fun tricepsCableSpec(): ExerciseAnimationSpec {
        val top = RigPose.side(
            head = JointPoint(0.44f, 0.20f), neck = JointPoint(0.44f, 0.27f),
            shoulder = JointPoint(0.45f, 0.31f), elbow = JointPoint(0.48f, 0.45f), wrist = JointPoint(0.57f, 0.35f),
            hip = JointPoint(0.44f, 0.55f), knee = JointPoint(0.47f, 0.71f), ankle = JointPoint(0.45f, 0.88f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.44f, 0.20f), neck = JointPoint(0.44f, 0.27f),
            shoulder = JointPoint(0.45f, 0.31f), elbow = JointPoint(0.48f, 0.45f), wrist = JointPoint(0.60f, 0.47f),
            hip = JointPoint(0.44f, 0.55f), knee = JointPoint(0.47f, 0.71f), ankle = JointPoint(0.45f, 0.88f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.44f, 0.20f), neck = JointPoint(0.44f, 0.27f),
            shoulder = JointPoint(0.45f, 0.31f), elbow = JointPoint(0.48f, 0.45f), wrist = JointPoint(0.54f, 0.59f),
            hip = JointPoint(0.44f, 0.55f), knee = JointPoint(0.47f, 0.71f), ankle = JointPoint(0.45f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.TRICEPS_CABLE, RigViewAngle.SIDE, 2700,
            cycle(
                top, mid, peak, mid,
                "Codos fijos", "Extiende abajo", "Abre cuerda 1s", "Controla subida",
                MotionArrow(JointPoint(0.65f, 0.36f), JointPoint(0.65f, 0.58f)),
                MotionArrow(JointPoint(0.65f, 0.58f), JointPoint(0.65f, 0.36f))
            )
        )
    }

    private fun plankSpec(): ExerciseAnimationSpec {
        val hold = RigPose.side(
            head = JointPoint(0.75f, 0.51f), neck = JointPoint(0.70f, 0.55f),
            shoulder = JointPoint(0.66f, 0.57f), elbow = JointPoint(0.66f, 0.71f), wrist = JointPoint(0.66f, 0.84f),
            hip = JointPoint(0.44f, 0.67f), knee = JointPoint(0.31f, 0.75f), ankle = JointPoint(0.18f, 0.84f)
        )
        val tap = hold.copy(
            leftWrist = JointPoint(0.58f, 0.58f),
            leftElbow = JointPoint(0.61f, 0.61f)
        )
        return spec(
            MasterMotionTemplate.PLANK_STABILITY, RigViewAngle.SIDE, 3000,
            cycle(
                hold, tap, hold, hold,
                "Línea recta", "Abdomen activo", "Sin mover cadera", "Respira firme",
                MotionArrow(JointPoint(0.44f, 0.58f), JointPoint(0.44f, 0.52f), bidirectional = true),
                MotionArrow(JointPoint(0.44f, 0.52f), JointPoint(0.44f, 0.58f), bidirectional = true)
            )
        )
    }

    private fun sidePlankSpec(): ExerciseAnimationSpec {
        val base = RigPose.symmetric(
            headY = 0.24f, neckY = 0.31f,
            shoulderOffset = JointPoint(0.09f, 0.35f),
            elbowOffset = JointPoint(0.11f, 0.48f),
            wristOffset = JointPoint(0.12f, 0.59f),
            hipOffset = JointPoint(0.06f, 0.57f),
            kneeOffset = JointPoint(0.08f, 0.73f),
            ankleOffset = JointPoint(0.10f, 0.88f),
            centerX = 0.46f
        )
        val shifted = RigPose.symmetric(
            headY = 0.24f, neckY = 0.31f,
            shoulderOffset = JointPoint(0.09f, 0.35f),
            elbowOffset = JointPoint(0.11f, 0.48f),
            wristOffset = JointPoint(0.12f, 0.59f),
            hipOffset = JointPoint(0.06f, 0.57f),
            kneeOffset = JointPoint(0.11f, 0.73f),
            ankleOffset = JointPoint(0.14f, 0.88f),
            centerX = 0.56f
        )
        return spec(
            MasterMotionTemplate.SIDE_PLANK, RigViewAngle.FRONT, 3000,
            cycle(
                base, shifted, shifted, base,
                "Torso vertical", "Control lateral", "Glúteo medio activo", "Regresa firme",
                MotionArrow(JointPoint(0.38f, 0.26f), JointPoint(0.62f, 0.26f), bidirectional = true),
                MotionArrow(JointPoint(0.62f, 0.26f), JointPoint(0.38f, 0.26f), bidirectional = true)
            )
        )
    }

    private fun mountainClimberSpec(): ExerciseAnimationSpec {
        val leftIn = RigPose.side(
            head = JointPoint(0.74f, 0.49f), neck = JointPoint(0.69f, 0.53f),
            shoulder = JointPoint(0.66f, 0.55f), elbow = JointPoint(0.67f, 0.70f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.45f, 0.65f), knee = JointPoint(0.57f, 0.72f), ankle = JointPoint(0.50f, 0.83f),
            farKnee = JointPoint(0.31f, 0.75f), farAnkle = JointPoint(0.17f, 0.84f)
        )
        val switchMid = RigPose.side(
            head = JointPoint(0.74f, 0.49f), neck = JointPoint(0.69f, 0.53f),
            shoulder = JointPoint(0.66f, 0.55f), elbow = JointPoint(0.67f, 0.70f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.45f, 0.65f), knee = JointPoint(0.42f, 0.73f), ankle = JointPoint(0.33f, 0.83f),
            farKnee = JointPoint(0.43f, 0.74f), farAnkle = JointPoint(0.34f, 0.83f)
        )
        val rightIn = RigPose.side(
            head = JointPoint(0.74f, 0.49f), neck = JointPoint(0.69f, 0.53f),
            shoulder = JointPoint(0.66f, 0.55f), elbow = JointPoint(0.67f, 0.70f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.45f, 0.65f), knee = JointPoint(0.31f, 0.75f), ankle = JointPoint(0.17f, 0.84f),
            farKnee = JointPoint(0.57f, 0.72f), farAnkle = JointPoint(0.50f, 0.83f)
        )
        return spec(
            MasterMotionTemplate.MOUNTAIN_CLIMBER, RigViewAngle.SIDE, 2500,
            cycle(
                leftIn, switchMid, rightIn, switchMid,
                "Hombros fijos", "Rodilla al pecho", "Cambia rápido", "Cadera estable",
                MotionArrow(JointPoint(0.32f, 0.70f), JointPoint(0.56f, 0.68f), bidirectional = true),
                MotionArrow(JointPoint(0.56f, 0.68f), JointPoint(0.32f, 0.70f), bidirectional = true)
            )
        )
    }

    private fun crunchBicycleSpec(): ExerciseAnimationSpec {
        val open = RigPose.side(
            head = JointPoint(0.24f, 0.73f), neck = JointPoint(0.29f, 0.77f),
            shoulder = JointPoint(0.33f, 0.79f), elbow = JointPoint(0.27f, 0.71f), wrist = JointPoint(0.24f, 0.72f),
            hip = JointPoint(0.51f, 0.82f), knee = JointPoint(0.66f, 0.70f), ankle = JointPoint(0.80f, 0.66f),
            farKnee = JointPoint(0.69f, 0.79f), farAnkle = JointPoint(0.85f, 0.77f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.30f, 0.65f), neck = JointPoint(0.33f, 0.71f),
            shoulder = JointPoint(0.36f, 0.73f), elbow = JointPoint(0.36f, 0.64f), wrist = JointPoint(0.31f, 0.64f),
            hip = JointPoint(0.51f, 0.82f), knee = JointPoint(0.57f, 0.65f), ankle = JointPoint(0.68f, 0.67f),
            farKnee = JointPoint(0.68f, 0.76f), farAnkle = JointPoint(0.84f, 0.72f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.35f, 0.58f), neck = JointPoint(0.38f, 0.64f),
            shoulder = JointPoint(0.41f, 0.67f), elbow = JointPoint(0.46f, 0.61f), wrist = JointPoint(0.36f, 0.58f),
            hip = JointPoint(0.51f, 0.82f), knee = JointPoint(0.50f, 0.61f), ankle = JointPoint(0.59f, 0.70f),
            farKnee = JointPoint(0.69f, 0.75f), farAnkle = JointPoint(0.86f, 0.68f)
        )
        return spec(
            MasterMotionTemplate.CRUNCH_BICYCLE, RigViewAngle.SIDE, 2700,
            cycle(
                open, mid, peak, mid,
                "Lumbar pegada", "Gira costillas", "Codo a rodilla", "Cambia en control",
                MotionArrow(JointPoint(0.35f, 0.56f), JointPoint(0.50f, 0.56f), bidirectional = true),
                MotionArrow(JointPoint(0.50f, 0.56f), JointPoint(0.35f, 0.56f), bidirectional = true)
            )
        )
    }

    private fun legRaiseSpec(): ExerciseAnimationSpec {
        val down = RigPose.side(
            head = JointPoint(0.22f, 0.76f), neck = JointPoint(0.28f, 0.79f),
            shoulder = JointPoint(0.32f, 0.81f), elbow = JointPoint(0.41f, 0.84f), wrist = JointPoint(0.50f, 0.85f),
            hip = JointPoint(0.52f, 0.83f), knee = JointPoint(0.68f, 0.80f), ankle = JointPoint(0.84f, 0.78f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.22f, 0.76f), neck = JointPoint(0.28f, 0.79f),
            shoulder = JointPoint(0.32f, 0.81f), elbow = JointPoint(0.41f, 0.84f), wrist = JointPoint(0.50f, 0.85f),
            hip = JointPoint(0.52f, 0.83f), knee = JointPoint(0.63f, 0.67f), ankle = JointPoint(0.75f, 0.52f)
        )
        val up = RigPose.side(
            head = JointPoint(0.22f, 0.76f), neck = JointPoint(0.28f, 0.79f),
            shoulder = JointPoint(0.32f, 0.81f), elbow = JointPoint(0.41f, 0.84f), wrist = JointPoint(0.50f, 0.85f),
            hip = JointPoint(0.52f, 0.81f), knee = JointPoint(0.53f, 0.62f), ankle = JointPoint(0.54f, 0.43f)
        )
        return spec(
            MasterMotionTemplate.LEG_RAISE, RigViewAngle.SIDE, 2900,
            cycle(
                down, mid, up, mid,
                "Abdomen firme", "Sube piernas", "Aprieta 90°", "Frena bajada 2s",
                MotionArrow(JointPoint(0.82f, 0.72f), JointPoint(0.62f, 0.43f)),
                MotionArrow(JointPoint(0.62f, 0.43f), JointPoint(0.82f, 0.72f))
            )
        )
    }

    private fun deadBugSpec(): ExerciseAnimationSpec {
        val center = RigPose.side(
            head = JointPoint(0.23f, 0.75f), neck = JointPoint(0.29f, 0.78f),
            shoulder = JointPoint(0.33f, 0.80f), elbow = JointPoint(0.34f, 0.66f), wrist = JointPoint(0.35f, 0.54f),
            hip = JointPoint(0.53f, 0.82f), knee = JointPoint(0.54f, 0.65f), ankle = JointPoint(0.69f, 0.65f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.23f, 0.75f), neck = JointPoint(0.29f, 0.78f),
            shoulder = JointPoint(0.33f, 0.80f), elbow = JointPoint(0.25f, 0.71f), wrist = JointPoint(0.18f, 0.65f),
            hip = JointPoint(0.53f, 0.82f), knee = JointPoint(0.63f, 0.71f), ankle = JointPoint(0.77f, 0.70f)
        )
        val ext = RigPose.side(
            head = JointPoint(0.23f, 0.75f), neck = JointPoint(0.29f, 0.78f),
            shoulder = JointPoint(0.33f, 0.80f), elbow = JointPoint(0.21f, 0.77f), wrist = JointPoint(0.12f, 0.78f),
            hip = JointPoint(0.53f, 0.82f), knee = JointPoint(0.69f, 0.78f), ankle = JointPoint(0.85f, 0.78f)
        )
        return spec(
            MasterMotionTemplate.DEAD_BUG_HOLLOW, RigViewAngle.SIDE, 3100,
            cycle(
                center, mid, ext, mid,
                "Lumbar al suelo", "Extiende cruzado", "Sostén sin arquear", "Vuelve al centro",
                MotionArrow(JointPoint(0.69f, 0.58f), JointPoint(0.86f, 0.70f)),
                MotionArrow(JointPoint(0.86f, 0.70f), JointPoint(0.69f, 0.58f))
            )
        )
    }

    private fun supermanSpec(): ExerciseAnimationSpec {
        val rest = RigPose.side(
            head = JointPoint(0.74f, 0.78f), neck = JointPoint(0.69f, 0.81f),
            shoulder = JointPoint(0.64f, 0.82f), elbow = JointPoint(0.74f, 0.82f), wrist = JointPoint(0.84f, 0.83f),
            hip = JointPoint(0.45f, 0.83f), knee = JointPoint(0.31f, 0.84f), ankle = JointPoint(0.16f, 0.85f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.74f, 0.71f), neck = JointPoint(0.69f, 0.76f),
            shoulder = JointPoint(0.64f, 0.79f), elbow = JointPoint(0.74f, 0.74f), wrist = JointPoint(0.84f, 0.70f),
            hip = JointPoint(0.45f, 0.83f), knee = JointPoint(0.31f, 0.79f), ankle = JointPoint(0.16f, 0.74f)
        )
        val peak = RigPose.side(
            head = JointPoint(0.74f, 0.65f), neck = JointPoint(0.69f, 0.72f),
            shoulder = JointPoint(0.64f, 0.76f), elbow = JointPoint(0.74f, 0.68f), wrist = JointPoint(0.84f, 0.62f),
            hip = JointPoint(0.45f, 0.83f), knee = JointPoint(0.31f, 0.75f), ankle = JointPoint(0.16f, 0.67f)
        )
        return spec(
            MasterMotionTemplate.SUPERMAN_HOLD, RigViewAngle.SIDE, 2900,
            cycle(
                rest, mid, peak, mid,
                "Mirada al suelo", "Eleva pecho y muslos", "Aprieta espalda 1s", "Baja suave",
                MotionArrow(JointPoint(0.22f, 0.78f), JointPoint(0.22f, 0.62f)),
                MotionArrow(JointPoint(0.22f, 0.62f), JointPoint(0.22f, 0.78f))
            )
        )
    }

    private fun jumpingJacksSpec(): ExerciseAnimationSpec {
        val closed = RigPose.symmetric(
            headY = 0.21f, neckY = 0.28f,
            shoulderOffset = JointPoint(0.08f, 0.32f),
            elbowOffset = JointPoint(0.11f, 0.44f),
            wristOffset = JointPoint(0.12f, 0.56f),
            hipOffset = JointPoint(0.05f, 0.56f),
            kneeOffset = JointPoint(0.05f, 0.72f),
            ankleOffset = JointPoint(0.05f, 0.88f)
        )
        val mid = RigPose.symmetric(
            headY = 0.19f, neckY = 0.26f,
            shoulderOffset = JointPoint(0.08f, 0.30f),
            elbowOffset = JointPoint(0.19f, 0.31f),
            wristOffset = JointPoint(0.28f, 0.28f),
            hipOffset = JointPoint(0.06f, 0.54f),
            kneeOffset = JointPoint(0.11f, 0.71f),
            ankleOffset = JointPoint(0.13f, 0.87f)
        )
        val open = RigPose.symmetric(
            headY = 0.20f, neckY = 0.27f,
            shoulderOffset = JointPoint(0.08f, 0.31f),
            elbowOffset = JointPoint(0.15f, 0.20f),
            wristOffset = JointPoint(0.10f, 0.11f),
            hipOffset = JointPoint(0.06f, 0.55f),
            kneeOffset = JointPoint(0.14f, 0.72f),
            ankleOffset = JointPoint(0.19f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.JUMPING_JACKS, RigViewAngle.FRONT, 2500,
            cycle(
                closed, mid, open, mid,
                "Ritmo continuo", "Abre brazos y pies", "Aterriza suave", "Cierra coordinado",
                MotionArrow(JointPoint(0.20f, 0.44f), JointPoint(0.20f, 0.16f)),
                MotionArrow(JointPoint(0.20f, 0.16f), JointPoint(0.20f, 0.44f))
            )
        )
    }

    private fun burpeeSpec(): ExerciseAnimationSpec {
        val stand = RigPose.side(
            head = JointPoint(0.54f, 0.18f), neck = JointPoint(0.54f, 0.25f),
            shoulder = JointPoint(0.53f, 0.29f), elbow = JointPoint(0.55f, 0.41f), wrist = JointPoint(0.57f, 0.53f),
            hip = JointPoint(0.52f, 0.53f), knee = JointPoint(0.53f, 0.71f), ankle = JointPoint(0.52f, 0.88f)
        )
        val crouch = RigPose.side(
            head = JointPoint(0.62f, 0.49f), neck = JointPoint(0.59f, 0.54f),
            shoulder = JointPoint(0.58f, 0.57f), elbow = JointPoint(0.61f, 0.71f), wrist = JointPoint(0.63f, 0.84f),
            hip = JointPoint(0.45f, 0.67f), knee = JointPoint(0.54f, 0.75f), ankle = JointPoint(0.48f, 0.87f)
        )
        val plank = RigPose.side(
            head = JointPoint(0.74f, 0.49f), neck = JointPoint(0.69f, 0.53f),
            shoulder = JointPoint(0.66f, 0.55f), elbow = JointPoint(0.67f, 0.70f), wrist = JointPoint(0.68f, 0.84f),
            hip = JointPoint(0.44f, 0.67f), knee = JointPoint(0.31f, 0.75f), ankle = JointPoint(0.18f, 0.84f)
        )
        return spec(
            MasterMotionTemplate.BURPEE_CARDIO, RigViewAngle.SIDE, 3300,
            cycle(
                stand, crouch, plank, crouch,
                "Manos al suelo", "Atrás en plancha", "Abdomen firme", "Vuelve y extiende",
                MotionArrow(JointPoint(0.34f, 0.58f), JointPoint(0.18f, 0.78f)),
                MotionArrow(JointPoint(0.54f, 0.45f), JointPoint(0.54f, 0.20f))
            )
        )
    }

    private fun highKneesSpec(): ExerciseAnimationSpec {
        val leftUp = RigPose.side(
            head = JointPoint(0.50f, 0.18f), neck = JointPoint(0.50f, 0.25f),
            shoulder = JointPoint(0.49f, 0.29f), elbow = JointPoint(0.44f, 0.41f), wrist = JointPoint(0.54f, 0.37f),
            hip = JointPoint(0.49f, 0.53f), knee = JointPoint(0.64f, 0.52f), ankle = JointPoint(0.62f, 0.71f),
            farKnee = JointPoint(0.49f, 0.71f), farAnkle = JointPoint(0.48f, 0.88f)
        )
        val switchMid = RigPose.side(
            head = JointPoint(0.50f, 0.17f), neck = JointPoint(0.50f, 0.24f),
            shoulder = JointPoint(0.49f, 0.28f), elbow = JointPoint(0.49f, 0.40f), wrist = JointPoint(0.55f, 0.42f),
            hip = JointPoint(0.49f, 0.52f), knee = JointPoint(0.53f, 0.68f), ankle = JointPoint(0.51f, 0.85f),
            farKnee = JointPoint(0.53f, 0.68f), farAnkle = JointPoint(0.51f, 0.85f)
        )
        val rightUp = RigPose.side(
            head = JointPoint(0.50f, 0.18f), neck = JointPoint(0.50f, 0.25f),
            shoulder = JointPoint(0.49f, 0.29f), elbow = JointPoint(0.55f, 0.40f), wrist = JointPoint(0.62f, 0.36f),
            hip = JointPoint(0.49f, 0.53f), knee = JointPoint(0.49f, 0.71f), ankle = JointPoint(0.48f, 0.88f),
            farKnee = JointPoint(0.64f, 0.52f), farAnkle = JointPoint(0.62f, 0.71f)
        )
        return spec(
            MasterMotionTemplate.HIGH_KNEES_SKATERS, RigViewAngle.SIDE, 2500,
            cycle(
                leftUp, switchMid, rightUp, switchMid,
                "Rodilla a cadera", "Cambia ágil", "Braceo activo", "Punta de pie suave",
                MotionArrow(JointPoint(0.70f, 0.70f), JointPoint(0.70f, 0.48f), bidirectional = true),
                MotionArrow(JointPoint(0.70f, 0.48f), JointPoint(0.70f, 0.70f), bidirectional = true)
            )
        )
    }

    private fun shoulderMobilitySpec(): ExerciseAnimationSpec {
        val down = RigPose.symmetric(
            headY = 0.21f, neckY = 0.28f,
            shoulderOffset = JointPoint(0.09f, 0.32f),
            elbowOffset = JointPoint(0.16f, 0.34f),
            wristOffset = JointPoint(0.17f, 0.25f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val mid = RigPose.symmetric(
            headY = 0.21f, neckY = 0.28f,
            shoulderOffset = JointPoint(0.09f, 0.32f),
            elbowOffset = JointPoint(0.16f, 0.26f),
            wristOffset = JointPoint(0.14f, 0.16f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        val up = RigPose.symmetric(
            headY = 0.21f, neckY = 0.28f,
            shoulderOffset = JointPoint(0.09f, 0.32f),
            elbowOffset = JointPoint(0.11f, 0.21f),
            wristOffset = JointPoint(0.08f, 0.11f),
            hipOffset = JointPoint(0.06f, 0.56f),
            kneeOffset = JointPoint(0.07f, 0.72f),
            ankleOffset = JointPoint(0.08f, 0.88f)
        )
        return spec(
            MasterMotionTemplate.SHOULDER_MOBILITY, RigViewAngle.FRONT, 3100,
            cycle(
                down, mid, up, mid,
                "Cuello relajado", "Sube sin encoger", "Abre el pecho", "Baja en control",
                MotionArrow(JointPoint(0.24f, 0.34f), JointPoint(0.24f, 0.14f)),
                MotionArrow(JointPoint(0.24f, 0.14f), JointPoint(0.24f, 0.34f))
            )
        )
    }

    private fun spineHipMobilitySpec(): ExerciseAnimationSpec {
        val cat = RigPose.side(
            head = JointPoint(0.69f, 0.63f), neck = JointPoint(0.65f, 0.57f),
            shoulder = JointPoint(0.62f, 0.54f), elbow = JointPoint(0.63f, 0.69f), wrist = JointPoint(0.64f, 0.84f),
            hip = JointPoint(0.36f, 0.57f), knee = JointPoint(0.37f, 0.73f), ankle = JointPoint(0.24f, 0.84f)
        )
        val neutral = RigPose.side(
            head = JointPoint(0.71f, 0.54f), neck = JointPoint(0.66f, 0.56f),
            shoulder = JointPoint(0.62f, 0.57f), elbow = JointPoint(0.63f, 0.70f), wrist = JointPoint(0.64f, 0.84f),
            hip = JointPoint(0.36f, 0.58f), knee = JointPoint(0.37f, 0.73f), ankle = JointPoint(0.24f, 0.84f)
        )
        val camel = RigPose.side(
            head = JointPoint(0.72f, 0.48f), neck = JointPoint(0.67f, 0.54f),
            shoulder = JointPoint(0.62f, 0.59f), elbow = JointPoint(0.63f, 0.71f), wrist = JointPoint(0.64f, 0.84f),
            hip = JointPoint(0.36f, 0.59f), knee = JointPoint(0.37f, 0.73f), ankle = JointPoint(0.24f, 0.84f)
        )
        return spec(
            MasterMotionTemplate.SPINE_HIP_MOBILITY, RigViewAngle.SIDE, 3300,
            cycle(
                cat, neutral, camel, neutral,
                "Empuja el suelo", "Inhala lento", "Abre pecho y cadera", "Fluye sin dolor",
                MotionArrow(JointPoint(0.49f, 0.48f), JointPoint(0.49f, 0.63f), bidirectional = true),
                MotionArrow(JointPoint(0.49f, 0.63f), JointPoint(0.49f, 0.48f), bidirectional = true)
            )
        )
    }

    private fun stretchHoldSpec(): ExerciseAnimationSpec {
        val upright = RigPose.side(
            head = JointPoint(0.42f, 0.31f), neck = JointPoint(0.42f, 0.38f),
            shoulder = JointPoint(0.43f, 0.42f), elbow = JointPoint(0.49f, 0.53f), wrist = JointPoint(0.56f, 0.62f),
            hip = JointPoint(0.36f, 0.74f), knee = JointPoint(0.55f, 0.75f), ankle = JointPoint(0.75f, 0.76f)
        )
        val mid = RigPose.side(
            head = JointPoint(0.51f, 0.37f), neck = JointPoint(0.49f, 0.44f),
            shoulder = JointPoint(0.49f, 0.48f), elbow = JointPoint(0.58f, 0.56f), wrist = JointPoint(0.66f, 0.64f),
            hip = JointPoint(0.36f, 0.74f), knee = JointPoint(0.55f, 0.75f), ankle = JointPoint(0.75f, 0.76f)
        )
        val deep = RigPose.side(
            head = JointPoint(0.59f, 0.44f), neck = JointPoint(0.55f, 0.50f),
            shoulder = JointPoint(0.54f, 0.53f), elbow = JointPoint(0.65f, 0.62f), wrist = JointPoint(0.75f, 0.70f),
            hip = JointPoint(0.36f, 0.74f), knee = JointPoint(0.55f, 0.75f), ankle = JointPoint(0.75f, 0.76f)
        )
        return spec(
            MasterMotionTemplate.STRETCH_HOLD, RigViewAngle.SIDE, 3800,
            cycle(
                upright, mid, deep, mid,
                "Espalda larga", "Exhala al estirar", "Tensión suave 2s", "Relaja y vuelve",
                MotionArrow(JointPoint(0.55f, 0.44f), JointPoint(0.73f, 0.58f)),
                MotionArrow(JointPoint(0.73f, 0.58f), JointPoint(0.55f, 0.44f))
            )
        )
    }
}
