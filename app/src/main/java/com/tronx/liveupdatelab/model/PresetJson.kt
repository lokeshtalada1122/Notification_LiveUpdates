package com.tronx.liveupdatelab.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

object PresetJson {
    val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val pretty = Json(json) { prettyPrint = true }

    @Serializable
    data class Stored(
        val name: String = "",
        val template: String = "",
        val params: LabParams,
    )

    @Serializable
    data class Bundle(
        val presets: List<Stored> = emptyList(),
    )

    data class DecodeResult(
        val presets: List<Stored>,
        val skipped: Int,
    )

    fun encodeParams(params: LabParams): String = json.encodeToString(params)

    fun decodeParams(text: String): LabParams = json.decodeFromString(text)

    fun encodeOne(stored: Stored): String = pretty.encodeToString(stored)

    fun encodeAll(stored: List<Stored>): String = pretty.encodeToString(Bundle(stored))

    fun decode(text: String): DecodeResult {
        val element = runCatching { json.parseToJsonElement(text) }.getOrNull()
            ?: return DecodeResult(emptyList(), skipped = 1)
        val items: List<JsonElement> = when (element) {
            is JsonArray -> element
            is JsonObject -> {
                val nested = element["presets"]
                if (nested is JsonArray) nested else listOf(element)
            }
            else -> return DecodeResult(emptyList(), skipped = 1)
        }
        val presets = mutableListOf<Stored>()
        var skipped = 0
        for (item in items) {
            val stored = runCatching { json.decodeFromJsonElement(Stored.serializer(), item) }.getOrNull()
            if (stored == null || stored.name.isBlank()) skipped++ else presets += stored
        }
        return DecodeResult(presets, skipped)
    }
}

object ExtrasMapper {
    data class Result(
        val params: LabParams,
        val ignored: List<String>,
    )

    /** Copies extras onto [params] when the key is a scalar field. Unknown keys are returned. */
    fun apply(params: LabParams, extras: Map<String, Any?>): Result {
        val encoded = PresetJson.json.encodeToJsonElement(params).jsonObject.toMutableMap()
        val ignored = mutableListOf<String>()
        for ((key, raw) in extras) {
            if (key == "type") {
                ignored += key
                continue
            }
            val current = encoded[key]
            val primitive = current as? JsonPrimitive
            val updated = if (primitive == null) null else coerce(primitive, raw)
            if (updated == null) {
                ignored += key
                continue
            }
            val trial = JsonObject(encoded + (key to updated))
            val decoded = runCatching {
                PresetJson.json.decodeFromJsonElement(LabParams.serializer(), trial)
            }.getOrNull()
            if (decoded == null) {
                ignored += key
            } else {
                encoded[key] = updated
            }
        }
        val next = PresetJson.json.decodeFromJsonElement(LabParams.serializer(), JsonObject(encoded))
        return Result(next, ignored)
    }

    private fun coerce(current: JsonPrimitive, raw: Any?): JsonPrimitive? {
        if (raw == null) return null
        current.booleanOrNull?.let {
            val value = when (raw) {
                is Boolean -> raw
                is Number -> raw.toInt() != 0
                is String -> when (raw.lowercase()) {
                    "true", "1", "on", "yes" -> true
                    "false", "0", "off", "no" -> false
                    else -> return null
                }
                else -> return null
            }
            return JsonPrimitive(value)
        }
        if (current.intOrNull != null) {
            val value = when (raw) {
                is Number -> raw.toInt()
                is String -> raw.toIntOrNull() ?: return null
                else -> return null
            }
            return JsonPrimitive(value)
        }
        return JsonPrimitive(raw.toString())
    }
}
