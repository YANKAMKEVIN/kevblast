package dev.kevin.kevblast.conformance

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/** Lecture des fixtures de conformité produites par le jeu web (natif/spec, voir natif/outils/fixtures.mjs). */
object Fixtures {
    private val dir = File(System.getProperty("kev.spec") ?: "../spec")

    fun load(name: String): JsonElement = Json.parseToJsonElement(File(dir, "$name.json").readText())
}

val JsonElement.obj: JsonObject get() = jsonObject
val JsonElement.arr: JsonArray get() = jsonArray
val JsonElement.i: Int get() = jsonPrimitive.int
val JsonElement.d: Double get() = jsonPrimitive.double
val JsonElement.b: Boolean get() = jsonPrimitive.boolean
val JsonElement.s: String get() = jsonPrimitive.content

operator fun JsonElement.get(key: String): JsonElement = obj.getValue(key)

fun JsonElement.ints(): List<Int> = arr.map { it.i }

/** Grille écrite par le jeu web : une chaîne de chiffres par rangée. */
fun JsonElement.grid(): Array<IntArray> = arr.map { row -> row.s.map { it.digitToInt() }.toIntArray() }.toTypedArray()
