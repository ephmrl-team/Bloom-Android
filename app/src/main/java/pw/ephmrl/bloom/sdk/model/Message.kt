package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.longOrNull
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class RawMessage(
    val id: Int = 0,
    val version: String = "",
    val ciphertext: String = "",
    val nonce: String = "",
    val salt: String = "",
    val chatId: Int = 0,
    val replyTo: Int? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): RawMessage = RawMessage(
            id = json.intOrNull("id") ?: 0,
            version = json.stringOrNull("version") ?: "",
            ciphertext = json.stringOrNull("ciphertext") ?: "",
            nonce = json.stringOrNull("nonce") ?: "",
            salt = json.stringOrNull("salt") ?: "",
            chatId = json.intOrNull("chat_id") ?: 0,
            replyTo = replyToId(json),
        )

        private fun replyToId(json: JSONObject): Int? {
            if (!json.has("reply_to") || json.isNull("reply_to")) return null
            return when (val value = json.opt("reply_to")) {
                is Number -> value.toInt()
                is String -> value.toIntOrNull()
                is JSONObject -> value.intOrNull("id")
                else -> null
            }
        }
    }
}

data class RawMessageWithReply(
    val rawMessage: RawMessage,
    val replyToMessage: RawMessage? = null,
) {
    val id: Int get() = rawMessage.id
    val version: String get() = rawMessage.version
    val ciphertext: String get() = rawMessage.ciphertext
    val nonce: String get() = rawMessage.nonce
    val salt: String get() = rawMessage.salt
    val chatId: Int get() = rawMessage.chatId
    val replyTo: Int? get() = rawMessage.replyTo

    companion object {
        fun fromJson(json: JSONObject): RawMessageWithReply {
            var rawMessage = RawMessage.fromJson(json)
            var replyToMessage = json.objectOrNull("reply_to_message")
                ?.let(RawMessage::fromJson)
            if (replyToMessage == null && rawMessage.replyTo != null) {
                replyToMessage = json.objectOrNull("reply_to")?.let(RawMessage::fromJson)
            }
            if (replyToMessage != null) {
                rawMessage = rawMessage.copy(replyTo = replyToMessage.id)
            }
            return RawMessageWithReply(rawMessage, replyToMessage)
        }
    }
}

data class MessageThreadInfo(
    val rootId: Int = 0,
    val replyCount: Int = 0,
    val lastReplyId: Int? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): MessageThreadInfo = MessageThreadInfo(
            rootId = json.intOrNull("root_id") ?: 0,
            replyCount = json.intOrNull("reply_count") ?: 0,
            lastReplyId = json.intOrNull("last_reply_id"),
        )
    }
}

data class DecryptedMessage(
    val id: Int = 0,
    val chatId: Int? = null,
    val clientMessageId: String? = null,

    val threadRootId: Int? = null,
    val content: String = "",
    val authorId: String = "",
    val timestamp: Long = 0,
    val createdAt: Instant? = null,

    val thread: MessageThreadInfo? = null,
) {
    val date: Instant
        get() = createdAt?.takeIf { it.isAfter(Instant.EPOCH) }
            ?: Instant.ofEpochMilli(timestamp)

    companion object {
        fun fromJson(json: JSONObject): DecryptedMessage = DecryptedMessage(
            id = json.intOrNull("id") ?: 0,
            chatId = json.intOrNull("chat_id"),
            clientMessageId = json.stringOrNull("client_message_id"),
            threadRootId = json.intOrNull("thread_root_id"),
            content = json.stringOrNull("content") ?: "",
            authorId = json.stringOrNull("author_id") ?: "",
            timestamp = json.longOrNull("timestamp") ?: 0,
            createdAt = json.instantOrNull("created_at"),
            thread = json.objectOrNull("thread")?.let(MessageThreadInfo::fromJson),
        )
    }
}

data class DecryptedMessageWithReply(
    val message: DecryptedMessage,
    val replyTo: DecryptedMessage? = null,

    val seenAt: Instant? = null,
) {

    val seen: Instant? get() = seenAt

    val id: Int get() = message.id
    val chatId: Int? get() = message.chatId
    val clientMessageId: String? get() = message.clientMessageId
    val threadRootId: Int? get() = message.threadRootId
    val thread: MessageThreadInfo? get() = message.thread
    val content: String get() = message.content
    val authorId: String get() = message.authorId
    val timestamp: Long get() = message.timestamp
    val createdAt: Instant? get() = message.createdAt
    val date: Instant get() = message.date

    companion object {
        fun fromJson(json: JSONObject): DecryptedMessageWithReply = DecryptedMessageWithReply(
            message = DecryptedMessage.fromJson(json),
            replyTo = json.objectOrNull("reply_to")?.let(DecryptedMessage::fromJson),
            seenAt = json.instantOrNull("seen_at"),
        )
    }
}

data class MessageNewEvent(
    val rawMessage: RawMessageWithReply,
    val type: String = "",
    val userId: String = "",
    val replyTo: RawMessage? = null,
) {
    val id: Int get() = rawMessage.id
    val version: String get() = rawMessage.version
    val ciphertext: String get() = rawMessage.ciphertext
    val nonce: String get() = rawMessage.nonce
    val salt: String get() = rawMessage.salt
    val chatId: Int get() = rawMessage.chatId

    companion object {
        fun fromJson(json: JSONObject): MessageNewEvent = MessageNewEvent(
            rawMessage = RawMessageWithReply.fromJson(json),
            type = json.stringOrNull("type") ?: "",
            userId = json.stringOrNull("user_id") ?: "",
            replyTo = json.objectOrNull("reply_to")?.let(RawMessage::fromJson),
        )
    }
}
