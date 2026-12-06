package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.arrayOrNull
import pw.ephmrl.bloom.sdk.internal.booleanOrNull
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.objects
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class RawChat(
    val id: Int = 0,
    val members: List<User>? = null,
    val handshake: Handshake? = null,
    val title: String? = null,
    val type: String = "",
    val createdAt: Instant? = null,

    val online: Boolean? = null,
    val lastSeenAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): RawChat = RawChat(
            id = json.intOrNull("id") ?: 0,
            members = json.arrayOrNull("members")?.objects()?.map(User::fromJson),
            handshake = json.objectOrNull("handshake")?.let(Handshake::fromJson),
            title = json.stringOrNull("title"),
            type = json.stringOrNull("type") ?: "",
            createdAt = json.instantOrNull("created_at"),
            online = json.booleanOrNull("online"),
            lastSeenAt = json.instantOrNull("last_seen_at"),
        )
    }
}

data class ChatReadState(
    val lastReadMessageId: Int = 0,
    val lastReadAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): ChatReadState = ChatReadState(
            lastReadMessageId = json.intOrNull("last_read_message_id") ?: 0,
            lastReadAt = json.instantOrNull("last_read_at"),
        )
    }
}

data class Chat(
    val rawChat: RawChat,
    val lastMessage: RawMessageWithReply? = null,
    val lastReadMessage: RawMessageWithReply? = null,
    val readState: ChatReadState? = null,
    val unreadCount: Int? = null,
) {
    val id: Int get() = rawChat.id
    val members: List<User>? get() = rawChat.members
    val handshake: Handshake? get() = rawChat.handshake
    val title: String? get() = rawChat.title
    val type: String get() = rawChat.type
    val createdAt: Instant? get() = rawChat.createdAt

    companion object {
        fun fromJson(json: JSONObject): Chat = Chat(
            rawChat = RawChat.fromJson(json),
            lastMessage = json.objectOrNull("last_message")
                ?.let(RawMessageWithReply::fromJson),
            lastReadMessage = json.objectOrNull("last_read_message")
                ?.let(RawMessageWithReply::fromJson),
            readState = json.objectOrNull("read_state")?.let(ChatReadState::fromJson),
            unreadCount = json.intOrNull("unread_count"),
        )
    }
}

data class ChatResponse(
    val rawChat: RawChat,
    val me: User? = null,
    val recipient: User? = null,
    val lastMessage: DecryptedMessageWithReply? = null,
    val lastReadMessage: DecryptedMessageWithReply? = null,
    val lastReadMessageId: Int? = null,
    val unreadCount: Int = 0,
) {
    val id: Int get() = rawChat.id
    val members: List<User>? get() = rawChat.members
    val handshake: Handshake? get() = rawChat.handshake
    val title: String? get() = rawChat.title
    val type: String get() = rawChat.type
    val createdAt: Instant? get() = rawChat.createdAt
    val online: Boolean get() = rawChat.online ?: false
    val lastSeenAt: Instant? get() = rawChat.lastSeenAt

    companion object {
        fun fromJson(json: JSONObject): ChatResponse = ChatResponse(
            rawChat = RawChat.fromJson(json),
            me = embeddedUser(json.opt("me")),
            recipient = embeddedUser(json.opt("recipient")),
            lastMessage = json.objectOrNull("last_message")
                ?.let(DecryptedMessageWithReply::fromJson),
            lastReadMessage = json.objectOrNull("last_read_message")
                ?.let(DecryptedMessageWithReply::fromJson),
            lastReadMessageId = json.intOrNull("last_read_message_id"),
            unreadCount = json.intOrNull("unread_count") ?: 0,
        )
    }
}

data class ChatNewEvent(
    val chat: Chat,
    val type: String = "",
    val chatType: String = "",
    val userId: String = "",
    val role: String? = null,
    val invitedBy: User? = null,
    val handshake: Handshake? = null,
    val encryptedGroupKey: EncryptedGroupKey? = null,
) {
    val id: Int get() = chat.id
    val title: String? get() = chat.title
    val createdAt: Instant? get() = chat.createdAt

    companion object {
        fun fromJson(json: JSONObject): ChatNewEvent {
            val chat = Chat.fromJson(json)
            val chatType = json.stringOrNull("chat_type") ?: ""
            return ChatNewEvent(
                chat = if (chatType.isEmpty()) {
                    chat
                } else {
                    chat.copy(rawChat = chat.rawChat.copy(type = chatType))
                },
                type = json.stringOrNull("type") ?: "",
                chatType = chatType,
                userId = json.stringOrNull("user_id") ?: "",
                role = json.stringOrNull("role"),
                invitedBy = json.objectOrNull("invited_by")?.let(User::fromJson),
                handshake = json.objectOrNull("handshake")?.let(Handshake::fromJson),
                encryptedGroupKey = json.objectOrNull("encrypted_group_key")
                    ?.let(EncryptedGroupKey::fromJson),
            )
        }
    }
}
