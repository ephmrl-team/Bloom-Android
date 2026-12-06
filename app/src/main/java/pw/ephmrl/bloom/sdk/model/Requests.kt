package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.arrayOrNull
import pw.ephmrl.bloom.sdk.internal.booleanOrNull
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.ints
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class EditRequest(
    val username: String = "",
    val hasUsername: Boolean = false,
    val displayName: String = "",
    val hasDisplayName: Boolean = false,
    val description: String = "",
    val hasDescription: Boolean = false,
)

data class EditUserRequest(
    val username: String? = null,
    val displayName: String? = null,
    val description: String? = null,
)

data class EditUserResponse(
    val success: Boolean = false,
    val user: User? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): EditUserResponse = EditUserResponse(
            success = json.booleanOrNull("success") ?: false,
            user = json.objectOrNull("user")?.let(User::fromJson),
        )
    }
}

data class CreateChatRequest(
    val userId: String = "",
)

data class CreateChatPayload(
    val type: String = "",
    val recipient: String? = null,
    val handshake: Handshake? = null,
    val title: String? = null,
    val members: List<GroupMemberRequest>? = null,
)

data class GroupMember(
    val recipientId: String = "",
    val invitedById: String = "",
    val handshake: Handshake? = null,
    val encryptedGroupKey: EncryptedGroupKey? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): GroupMember = GroupMember(
            recipientId = json.stringOrNull("recipient_id") ?: "",
            invitedById = json.stringOrNull("invited_by_id") ?: "",
            handshake = json.objectOrNull("handshake")?.let(Handshake::fromJson),
            encryptedGroupKey = json.objectOrNull("encrypted_group_key")
                ?.let(EncryptedGroupKey::fromJson),
        )
    }
}

data class GroupMemberRequest(
    val memberId: String = "",
    val handshake: Handshake? = null,
    val encryptedGroupKey: EncryptedGroupKey? = null,
)

data class SendMessageRequest(
    val version: String = "",
    val ciphertext: String = "",
    val nonce: String = "",
    val salt: String = "",
    val chatId: Int = 0,
    val replyTo: Int? = null,
    val clientMessageId: String? = null,
)

data class MarkMessagesSeenRequest(
    val chatId: Int = 0,
    val messages: List<Int> = emptyList(),
)

data class MarkMessagesSeenResponse(
    val type: String = "",
    val userId: String = "",
    val chatId: Int = 0,
    val seenAt: Instant? = null,
    val lastReadMessageId: Int = 0,
    val messages: List<Int> = emptyList(),
) {
    companion object {
        fun fromJson(json: JSONObject): MarkMessagesSeenResponse = MarkMessagesSeenResponse(
            type = json.stringOrNull("type") ?: "",
            userId = json.stringOrNull("user_id") ?: "",
            chatId = json.intOrNull("chat_id") ?: 0,
            seenAt = json.instantOrNull("seen_at"),
            lastReadMessageId = json.intOrNull("last_read_message_id") ?: 0,
            messages = json.arrayOrNull("messages")?.ints() ?: emptyList(),
        )
    }
}

data class ExchangeSession(
    val roomId: String = "",
    val fingerprint: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): ExchangeSession = ExchangeSession(
            roomId = json.stringOrNull("room_id") ?: "",
            fingerprint = json.stringOrNull("fingerprint") ?: "",
        )
    }
}

data class StartExchangeSessionResponse(
    val roomId: String = "",

    val fingerprint: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): StartExchangeSessionResponse =
            StartExchangeSessionResponse(
                roomId = json.stringOrNull("room_id") ?: "",
                fingerprint = json.stringOrNull("fingerprint") ?: "",
            )
    }
}
