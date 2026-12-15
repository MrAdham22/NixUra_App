package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.math.abs
import kotlin.test.assertTrue

/**
 * The app widens scene layers by name, and a null layer of the same name would scale its children a second time.
 * Checks the real scene files: every name [WorkoutGrowth] grows is a shape layer in every scene that has it, never a
 * null, each scene has the front arm layers, and their own scale is never a tiny percent that
 * [WorkoutGrowth.grownAxis] would read as a factor.
 */
class WorkoutGrowthLayersTest {

    private val nullLayer = 3
    private val shapeLayer = 4

    @Test
    fun grownLayersAreShapesInEveryScene() {
        val grown = WorkoutGrowth.Part.entries.flatMap { it.layers }.toSet()
        WorkoutCardScene.entries.forEach { scene ->
            val raw = Json.parseToJsonElement(File("src/commonMain/composeResources/${scene.file}").readText())
                .jsonObject.getValue("layers").jsonArray.map { it.jsonObject }
            val layers = raw.map { it.getValue("nm").jsonPrimitive.content to it.getValue("ty").jsonPrimitive.int }
            raw.filter { it.getValue("nm").jsonPrimitive.content in grown }.forEach { layer ->
                val tiny = scaleValues(layer).filter { it != 0f && abs(it) <= 5f }
                assertTrue(tiny.isEmpty(), "$scene ${layer.getValue("nm")}: tiny scale $tiny")
            }
            val clashes = layers.filter { (name, type) -> name in grown && type != shapeLayer }
            assertTrue(clashes.isEmpty(), "$scene: grown names on non-shape layers $clashes (type $nullLayer is a null)")
            val names = layers.map { it.first }.toSet()
            WorkoutGrowth.Part.entries.filter { it != WorkoutGrowth.Part.SIDE_TORSO }.forEach { part ->
                assertTrue(part.layers.all { it in names }, "$scene is missing $part layers")
            }
        }
    }

    /** Every value the layer's own scale takes: the static one, or each keyframe's start value. */
    private fun scaleValues(layer: JsonObject): List<Float> {
        val scale = (layer.getValue("ks") as JsonObject)["s"] as? JsonObject ?: return emptyList()
        val k: JsonElement = scale.getValue("k")
        val animated = scale["a"]?.jsonPrimitive?.int == 1
        val vectors = if (animated) (k as JsonArray).mapNotNull { (it as JsonObject)["s"] as? JsonArray } else listOf(k as JsonArray)
        return vectors.flatMap { v -> v.take(2).map { it.jsonPrimitive.float } }
    }
}
