package com.example

import com.example.domain.model.ExerciseModel
import com.example.ui.animation.ExerciseKeyframesRegistry
import com.example.ui.animation.MasterMotionTemplate
import com.example.ui.animation.RigToSvgExporter
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciseAnimationEngineTest {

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
    fun all120ExercisesMapOneToOneToMasterTemplatesAndExportValidSvg() {
        val homeExercises = json.decodeFromString<List<ExerciseModel>>(
            loadAssetFile("exercises_home.json").readText(Charsets.UTF_8)
        )
        val gymExercises = json.decodeFromString<List<ExerciseModel>>(
            loadAssetFile("exercises_gym.json").readText(Charsets.UTF_8)
        )
        val allExercises = homeExercises + gymExercises
        assertEquals(120, allExercises.size)

        // All 35 master biomechanical templates exist
        assertEquals(35, MasterMotionTemplate.entries.size)

        // Every exercise animationTemplateId resolves explicitly (no fallback missing entries)
        allExercises.forEach { exercise ->
            assertTrue(
                "Unmapped animationTemplateId: ${exercise.animationTemplateId} (${exercise.id})",
                ExerciseKeyframesRegistry.isExplicitlyMapped(exercise.animationTemplateId)
            )

            val spec = ExerciseKeyframesRegistry.resolve(exercise.animationTemplateId)
            assertTrue(
                "cycleDurationMs out of 2500..4000 range for ${exercise.id}: ${spec.cycleDurationMs}",
                spec.cycleDurationMs in 2500..4000
            )
            assertTrue("${exercise.id} needs >= 4 keyframes", spec.keyframes.size >= 4)

            // Verify smooth normalized coordinate sampling across the cycle
            listOf(0.0f, 0.25f, 0.5f, 0.75f, 0.99f).forEach { t ->
                val sampled = spec.sampleAt(t)
                assertTrue(sampled.phaseLabel.isNotBlank())
                assertTrue(sampled.pose.head.x in 0f..1f && sampled.pose.head.y in 0f..1f)
                assertTrue(sampled.pose.leftHip.x in 0f..1f && sampled.pose.leftHip.y in 0f..1f)
                assertTrue(sampled.pose.leftAnkle.x in 0f..1f && sampled.pose.leftAnkle.y in 0f..1f)
            }

            // Verify SMIL SVG export produces valid Alto Voltaje SVG markup
            val svg = RigToSvgExporter.exportToSvg(
                spec = spec,
                muscleGroup = exercise.muscleGroup,
                title = exercise.name
            )
            assertTrue(svg.startsWith("<svg "))
            assertTrue(svg.endsWith("</svg>"))
            assertTrue(svg.contains("#0F1115"))
            assertTrue(svg.contains("#E6FF2B"))
            assertTrue(svg.contains("<animate "))
        }
    }
}
