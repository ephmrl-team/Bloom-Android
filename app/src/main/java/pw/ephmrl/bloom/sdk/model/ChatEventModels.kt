package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.arrayOrNull
import pw.ephmrl.bloom.sdk.internal.booleanOrNull
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.longOrNull
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.objects
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class LinkPreview(
    val url: String = "",
    val title: String = "",
    val description: String = "",
    val siteName: String = "",
    val image: MediaAttachment? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): LinkPreview = LinkPreview(
            url = json.stringOrNull("url") ?: "",
            title = json.stringOrNull("title") ?: "",
            description = json.stringOrNull("description") ?: "",
            siteName = json.stringOrNull("site_name") ?: "",
            image = json.objectOrNull("image")?.let(MediaAttachment::fromJson),
        )
    }
}

data class LinkPreviewState(
    val chatId: Int = 0,
    val url: String = "",
    val status: String = STATUS_IDLE,
    val preview: LinkPreview? = null,
    val error: String = "",
) {
    companion object {
        const val STATUS_IDLE = "idle"
        const val STATUS_FETCHING = "fetching"
        const val STATUS_FETCHING_IMAGE = "fetching_image"
        const val STATUS_READY = "ready"
        const val STATUS_FAILED = "failed"

        fun fromJson(json: JSONObject): LinkPreviewState = LinkPreviewState(
            chatId = json.intOrNull("chat_id") ?: 0,
            url = json.stringOrNull("url") ?: "",
            status = json.stringOrNull("status") ?: STATUS_IDLE,
            preview = json.objectOrNull("preview")?.let(LinkPreview::fromJson),
            error = json.stringOrNull("error") ?: "",
        )
    }
}

data class UnsentMessage(
    val id: Long = 0,
    val chatId: Int = 0,
    val replyToId: Int? = null,
    val content: String = "",
    val attachments: List<MediaAttachment> = emptyList(),
    val preview: LinkPreview? = null,
    val clientMessageId: String = "",
    val timestamp: Long = 0,
    val createdAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): UnsentMessage = UnsentMessage(
            id = json.longOrNull("id") ?: 0,
            chatId = json.intOrNull("chat_id") ?: 0,
            replyToId = json.intOrNull("reply_to"),
            content = json.stringOrNull("content") ?: "",
            attachments = json.arrayOrNull("attachments")?.objects()?.map(MediaAttachment::fromJson)
                ?: emptyList(),
            preview = json.objectOrNull("preview")?.let(LinkPreview::fromJson),
            clientMessageId = json.stringOrNull("client_message_id") ?: "",
            timestamp = json.longOrNull("timestamp") ?: 0,
            createdAt = json.instantOrNull("created_at"),
        )
    }
}

data class MessageDeletedEvent(
    val type: String = "",
    val id: Int = 0,
    val chatId: Int = 0,
    val messageIds: List<Int> = emptyList(),
    val forEveryone: Boolean = false,
    val deletedAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): MessageDeletedEvent = MessageDeletedEvent(
            type = json.stringOrNull("type") ?: "",
            id = json.intOrNull("id") ?: 0,
            chatId = json.intOrNull("chat_id") ?: 0,
            messageIds = json.arrayOrNull("message_ids")?.let { array ->
                buildList {
                    for (i in 0 until array.length()) add(array.optInt(i))
                }
            } ?: emptyList(),
            forEveryone = json.booleanOrNull("for_everyone") ?: false,
            deletedAt = json.instantOrNull("deleted_at"),
        )
    }
}

data class ChatDeletedEvent(
    val type: String = "",
    val chatId: Int = 0,
    val forEveryone: Boolean = false,
    val deletedAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): ChatDeletedEvent = ChatDeletedEvent(
            type = json.stringOrNull("type") ?: "",
            chatId = json.intOrNull("chat_id") ?: 0,
            forEveryone = json.booleanOrNull("for_everyone") ?: false,
            deletedAt = json.instantOrNull("deleted_at"),
        )
    }
}

data class ChatMuteState(val chatId: Int = 0, val isMuted: Boolean = false) {
    companion object {
        fun fromJson(json: JSONObject) = ChatMuteState(
            chatId = json.intOrNull("chat_id") ?: 0,
            isMuted = json.booleanOrNull("is_muted") ?: false,
        )
    }
}

data class ChatPinState(val chatId: Int = 0, val isPinned: Boolean = false) {
    companion object {
        fun fromJson(json: JSONObject) = ChatPinState(
            chatId = json.intOrNull("chat_id") ?: 0,
            isPinned = json.booleanOrNull("is_pinned") ?: false,
        )
    }
}

data class UserBlockState(val userId: String = "", val isBlocked: Boolean = false) {
    companion object {
        fun fromJson(json: JSONObject) = UserBlockState(
            userId = json.stringOrNull("user_id") ?: "",
            isBlocked = json.booleanOrNull("is_blocked") ?: false,
        )
    }
}

data class UnsentResendFailure(val id: Long = 0, val chatId: Int = 0, val error: String = "") {
    companion object {
        fun fromJson(json: JSONObject) = UnsentResendFailure(
            id = json.longOrNull("id") ?: 0,
            chatId = json.intOrNull("chat_id") ?: 0,
            error = json.stringOrNull("error") ?: "",
        )
    }
}

data class UnsentResendResult(
    val sent: List<DecryptedMessageWithReply> = emptyList(),
    val failed: List<UnsentResendFailure> = emptyList(),
) {
    companion object {
        fun fromJson(json: JSONObject) = UnsentResendResult(
            sent = json.arrayOrNull("sent")?.objects()?.map(DecryptedMessageWithReply::fromJson)
                ?: emptyList(),
            failed = json.arrayOrNull("failed")?.objects()?.map(UnsentResendFailure::fromJson)
                ?: emptyList(),
        )
    }
}

enum class ReportReason(val wire: String) {
    Spam("spam"),
    Abuse("abuse"),
    Other("other"),
}
