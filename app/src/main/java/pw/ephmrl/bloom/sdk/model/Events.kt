package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.internal.arrayOrNull
import pw.ephmrl.bloom.sdk.internal.booleanOrNull
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.ints
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class MessageSeenEvent(
    val type: String = "",
    val userId: String = "",
    val chatId: Int = 0,
    val seenAt: Instant? = null,
    val lastReadMessageId: Int = 0,
    val messages: List<Int> = emptyList(),
) {
    companion object {
        fun fromJson(json: JSONObject): MessageSeenEvent = MessageSeenEvent(
            type = json.stringOrNull("type") ?: "",
            userId = json.stringOrNull("user_id") ?: "",
            chatId = json.intOrNull("chat_id") ?: 0,
            seenAt = json.instantOrNull("seen_at"),
            lastReadMessageId = json.intOrNull("last_read_message_id") ?: 0,
            messages = json.arrayOrNull("messages")?.ints() ?: emptyList(),
        )
    }
}

data class TypingUpdateEvent(
    val type: String = "",
    val chatId: Int = 0,
    val userId: String = "",
    val isTyping: Boolean = false,
) {
    companion object {
        fun fromJson(json: JSONObject): TypingUpdateEvent = TypingUpdateEvent(
            type = json.stringOrNull("type") ?: "",
            chatId = json.intOrNull("chat_id") ?: 0,
            userId = json.stringOrNull("user_id") ?: "",
            isTyping = json.booleanOrNull("is_typing") ?: false,
        )
    }
}

data class PresenceUpdateEvent(
    val type: String = "",
    val chatId: Int = 0,
    val userId: String = "",
    val online: Boolean = false,
    val lastSeenAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): PresenceUpdateEvent = PresenceUpdateEvent(
            type = json.stringOrNull("type") ?: "",
            chatId = json.intOrNull("chat_id") ?: 0,
            userId = json.stringOrNull("user_id") ?: "",
            online = json.booleanOrNull("online") ?: false,
            lastSeenAt = json.instantOrNull("last_seen_at"),
        )
    }
}

data class WsEvent(
    val type: String = "",
    val data: ByteArray = ByteArray(0),
) {
    companion object {
        fun fromJson(json: JSONObject): WsEvent = WsEvent(
            type = json.stringOrNull("type") ?: "",
            data = json.stringOrNull("data")?.let(BloomJson::decodeBase64) ?: ByteArray(0),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WsEvent) return false
        return type == other.type && data.contentEquals(other.data)
    }

    override fun hashCode(): Int = 31 * type.hashCode() + data.contentHashCode()
}
