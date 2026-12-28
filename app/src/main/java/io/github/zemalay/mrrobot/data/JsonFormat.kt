package io.github.zemalay.mrrobot.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Turns a value into text and back. The first format is version 1, and `upgrades[0]` turns it into version 2.
 * Values from a newer version are read as far as they are understood.
 */
class JsonFormat<T>(
    private val serializer: KSerializer<T>,
    private val upgrades: List<(JsonObject) -> JsonObject>,
    private val valid: (T) -> T,
) {
    /** Null when the text cannot be used. */
    fun read(text: String): T? = try {
        val stored = json.parseToJsonElement(text).jsonObject
        val version = stored[VERSION]?.jsonPrimitive?.int ?: 1
        val current = upgrades.drop((version - 1).coerceAtLeast(0)).fold(stored) { old, upgrade -> upgrade(old) }
        valid(json.decodeFromJsonElement(serializer, current))
    } catch (_: IllegalArgumentException) { // includes everything the JSON library throws
        null
    } catch (_: NoSuchElementException) {
        null
    }

    fun write(value: T): String {
        val fields = json.encodeToJsonElement(serializer, value).jsonObject
        val version = VERSION to JsonPrimitive(upgrades.size + 1)
        return json.encodeToString(JsonObject.serializer(), JsonObject(mapOf(version) + fields))
    }

    private companion object {
        const val VERSION = "version"

        @OptIn(ExperimentalSerializationApi::class)
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true // an unknown choice becomes the default
            encodeDefaults = true // so a later change of defaults never changes someone's page
            prettyPrint = true
            prettyPrintIndent = "  "
        }
    }
}
