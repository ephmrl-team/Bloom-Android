package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class User(
    val id: String = "",
    val username: String = "",
    val displayName: String? = null,
    val description: String? = null,
    val avatar: String? = null,
    val avatarThumbhash: String? = null,
    val isBlocked: Boolean = false,
    val mlKem768PublicKey: String = "",
    val x448PublicKey: String = "",
    val ed448PublicKey: String = "",
    val date: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): User = User(
            id = json.stringOrNull("id") ?: "",
            username = json.stringOrNull("username") ?: "",
            displayName = json.stringOrNull("display_name"),
            description = json.stringOrNull("description"),
            avatar = json.stringOrNull("avatar"),
            avatarThumbhash = json.stringOrNull("avatar_thumbhash"),
            isBlocked = json.optBoolean("is_blocked", false),
            mlKem768PublicKey = json.stringOrNull("ml_kem768_public_key") ?: "",
            x448PublicKey = json.stringOrNull("x448_public_key") ?: "",
            ed448PublicKey = json.stringOrNull("ed448_public_key") ?: "",
            date = json.instantOrNull("date"),
        )
    }
}

internal fun embeddedUser(value: Any?): User? = when (value) {
    null, JSONObject.NULL -> null
    is JSONObject -> User.fromJson(value)
    is String -> runCatching {
        val decoded = BloomJson.decodeBase64(value) ?: return@runCatching null
        User.fromJson(JSONObject(String(decoded, Charsets.UTF_8)))
    }.getOrNull()
    else -> null
}
