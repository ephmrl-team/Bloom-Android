package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class Draft(
    val chatId: Int = 0,
    val content: String = "",
    val updatedAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): Draft = Draft(
            chatId = json.intOrNull("chat_id") ?: 0,
            content = json.stringOrNull("content") ?: "",
            updatedAt = json.instantOrNull("updated_at"),
        )
    }
}
