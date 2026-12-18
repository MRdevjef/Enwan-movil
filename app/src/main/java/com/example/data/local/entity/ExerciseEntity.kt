package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.CameraPosture
import com.example.domain.model.EquipmentType
import com.example.domain.model.ExerciseEnvironment
import com.example.domain.model.ExerciseModel
import com.example.domain.model.ExercisePhase
import com.example.domain.model.MovementPattern
import com.example.domain.model.MuscleGroup
import com.example.domain.model.PoseJoint
import com.example.domain.model.PoseTrackingConfig
import com.example.domain.model.TrackingType

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val environment: String,
    val phase: String,
    val muscleGroup: String,
    val movementPattern: String,
    val difficulty: Int,
    val equipmentCsv: String,
    val progressionGroupId: String,
    val progressionOrder: Int,
    val swapGroup: String,
    val metValue: Double,
    val trackingType: String,
    val isUnilateral: Boolean,
    val jointA: String,
    val jointB: String,
    val jointC: String,
    val downAngle: Int,
    val upAngle: Int,
    val cameraPosture: String,
    val shortInstruction: String,
    val animationTemplateId: String,
    val baseStrengthRatioMale: Double?,
    val baseStrengthRatioFemale: Double?,
    val minStartWeightKg: Double?,
    val weightIncrementKg: Double?,
    val minSecondsPerRep: Double?
) {
    fun toModel(): ExerciseModel {
        val equipment = equipmentCsv.split(",")
            .mapNotNull { token -> EquipmentType.entries.firstOrNull { it.name == token.trim() } }
            .ifEmpty { listOf(EquipmentType.BODYWEIGHT) }

        return ExerciseModel(
            id = id,
            name = name,
            environment = ExerciseEnvironment.valueOf(environment),
            phase = ExercisePhase.valueOf(phase),
            muscleGroup = MuscleGroup.valueOf(muscleGroup),
            movementPattern = MovementPattern.valueOf(movementPattern),
            difficulty = difficulty,
            equipmentRequired = equipment,
            progressionGroupId = progressionGroupId,
            progressionOrder = progressionOrder,
            swapGroup = swapGroup,
            metValue = metValue,
            trackingType = TrackingType.valueOf(trackingType),
            isUnilateral = isUnilateral,
            mlKitConfig = PoseTrackingConfig(
                jointA = PoseJoint.valueOf(jointA),
                jointB = PoseJoint.valueOf(jointB),
                jointC = PoseJoint.valueOf(jointC),
                downAngle = downAngle,
                upAngle = upAngle,
                cameraPosture = CameraPosture.valueOf(cameraPosture)
            ),
            shortInstruction = shortInstruction,
            animationTemplateId = animationTemplateId,
            baseStrengthRatioMale = baseStrengthRatioMale,
            baseStrengthRatioFemale = baseStrengthRatioFemale,
            minStartWeightKg = minStartWeightKg,
            weightIncrementKg = weightIncrementKg,
            minSecondsPerRep = minSecondsPerRep
        )
    }

    companion object {
        fun fromModel(model: ExerciseModel): ExerciseEntity {
            return ExerciseEntity(
                id = model.id,
                name = model.name,
                environment = model.environment.name,
                phase = model.phase.name,
                muscleGroup = model.muscleGroup.name,
                movementPattern = model.movementPattern.name,
                difficulty = model.difficulty,
                equipmentCsv = model.equipmentRequired.joinToString(",") { it.name },
                progressionGroupId = model.progressionGroupId,
                progressionOrder = model.progressionOrder,
                swapGroup = model.swapGroup,
                metValue = model.metValue,
                trackingType = model.trackingType.name,
                isUnilateral = model.isUnilateral,
                jointA = model.mlKitConfig.jointA.name,
                jointB = model.mlKitConfig.jointB.name,
                jointC = model.mlKitConfig.jointC.name,
                downAngle = model.mlKitConfig.downAngle,
                upAngle = model.mlKitConfig.upAngle,
                cameraPosture = model.mlKitConfig.cameraPosture.name,
                shortInstruction = model.shortInstruction,
                animationTemplateId = model.animationTemplateId,
                baseStrengthRatioMale = model.baseStrengthRatioMale,
                baseStrengthRatioFemale = model.baseStrengthRatioFemale,
                minStartWeightKg = model.minStartWeightKg,
                weightIncrementKg = model.weightIncrementKg,
                minSecondsPerRep = model.minSecondsPerRep
            )
        }
    }
}
