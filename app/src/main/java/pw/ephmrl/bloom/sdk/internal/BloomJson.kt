package pw.ephmrl.bloom.sdk.internal

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

internal object BloomJson {
    /** Bounded decoding: BloomRoot payloads are untrusted and must stay small. */
    const val MAX_PAYLOAD_BYTES = 16 * 1024 * 1024

    fun objectFrom(bytes: ByteArray?): JSONObject? {
        val text = textFrom(bytes) ?: return null
        return JSONObject(text)
    }

    fun arrayFrom(bytes: ByteArray?): JSONArray? {
        val text = textFrom(bytes) ?: return null
        return JSONArray(text)
    }

    fun parseObject(text: String): JSONObject = JSONObject(text)

    fun parseArray(text: String): JSONArray = JSONArray(text)

    fun parseInstant(raw: String): Instant? {
        val value = raw.trim()
        if (value.isEmpty() || value == "null") return null

        value.toDoubleOrNull()?.let { return epochInstant(it) }

        return try {
            Instant.parse(value)
        } catch (_: DateTimeParseException) {
            try {
                OffsetDateTime.parse(value).toInstant()
            } catch (_: DateTimeParseException) {
                try {
                    LocalDateTime.parse(value).toInstant(ZoneOffset.UTC)
                } catch (_: DateTimeParseException) {
                    null
                }
            }
        }
    }

    fun epochInstant(value: Double): Instant {
        val millis = if (value > 1_000_000_000_000) value else value * 1_000
        return Instant.ofEpochMilli(millis.toLong())
    }

    fun decodeBase64(raw: String): ByteArray? = try {
        Base64.decode(raw, Base64.DEFAULT)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun textFrom(bytes: ByteArray?): String? {
        if (bytes == null) return null
        require(bytes.size <= MAX_PAYLOAD_BYTES) { "payload too large" }
        val text = String(bytes, Charsets.UTF_8).trim()
        if (text.isEmpty() || text == "null") return null
        return text
    }
}

internal fun JSONObject.stringOrNull(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key)

internal fun JSONObject.intOrNull(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return when (val value = opt(key)) {
        is Number -> value.toInt()
        is String -> value.toIntOrNull()
        else -> null
    }
}

internal fun JSONObject.longOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return when (val value = opt(key)) {
        is Number -> value.toLong()
        is String -> value.toLongOrNull()
        else -> null
    }
}

internal fun JSONObject.booleanOrNull(key: String): Boolean? {
    if (!has(key) || isNull(key)) return null
    return when (val value = opt(key)) {
        is Boolean -> value
        is Number -> value.toInt() != 0
        is String -> value.equals("true", ignoreCase = true) || value == "1"
        else -> null
    }
}

internal fun JSONObject.objectOrNull(key: String): JSONObject? =
    if (!has(key) || isNull(key)) null else optJSONObject(key)

internal fun JSONObject.arrayOrNull(key: String): JSONArray? =
    if (!has(key) || isNull(key)) null else optJSONArray(key)

internal fun JSONObject.instantOrNull(key: String): Instant? {
    if (!has(key) || isNull(key)) return null
    return when (val value = opt(key)) {
        is Number -> BloomJson.epochInstant(value.toDouble())
        is String -> BloomJson.parseInstant(value)
        else -> null
    }
}

internal fun JSONArray.objects(): List<JSONObject> = buildList {
    for (index in 0 until length()) {
        optJSONObject(index)?.let(::add)
    }
}

internal fun JSONArray.ints(): List<Int> = buildList {
    for (index in 0 until length()) {
        when (val value = opt(index)) {
            is Number -> add(value.toInt())
            is String -> value.toIntOrNull()?.let(::add)
        }
    }
}

internal fun JSONArray.strings(): List<String> = buildList {
    for (index in 0 until length()) {
        optString(index).takeIf { it.isNotEmpty() }?.let(::add)
    }
}
