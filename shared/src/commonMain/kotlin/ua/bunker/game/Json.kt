package ua.bunker.game

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

// Невеликі помічники для JSON з Firebase (працюють на JVM і в браузері).

fun parseJsonObject(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

fun JsonObject.optJSONObject(k: String): JsonObject? = this[k] as? JsonObject
fun JsonObject.optString(k: String, def: String = ""): String = when (val v = this[k]) {
    null, is JsonNull -> def
    is JsonPrimitive -> v.content
    else -> v.toString()
}
fun JsonObject.optInt(k: String, def: Int = 0): Int = (this[k] as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toDoubleOrNull()?.toInt() } ?: def
fun JsonObject.optLong(k: String, def: Long = 0): Long = (this[k] as? JsonPrimitive)?.let { it.longOrNull ?: it.content.toDoubleOrNull()?.toLong() } ?: def
fun JsonObject.optBoolean(k: String, def: Boolean = false): Boolean = (this[k] as? JsonPrimitive)?.booleanOrNull ?: def

/** Перетворює Kotlin-значення (Map/List/примітиви/null) на JSON для Firebase. */
fun toJson(v: Any?): JsonElement = when (v) {
    null -> JsonNull
    is JsonElement -> v
    is Map<*, *> -> JsonObject(v.entries.associate { (k, x) -> k.toString() to toJson(x) })
    is Collection<*> -> JsonArray(v.map { toJson(it) })
    is Boolean -> JsonPrimitive(v)
    is Number -> JsonPrimitive(v)
    else -> JsonPrimitive(v.toString())
}

/** «e0007»: номер з нулями попереду (замість String.format, якого немає в браузері). */
fun pad4(prefix: String, n: Int) = prefix + n.toString().padStart(4, '0')
