package pw.ephmrl.bloom.sdk

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessage
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.Draft
import pw.ephmrl.bloom.sdk.model.LinkPreviewState
import pw.ephmrl.bloom.sdk.model.MediaAttachment
import pw.ephmrl.bloom.sdk.model.MediaDownloadResult
import pw.ephmrl.bloom.sdk.model.MediaUploadInput
import pw.ephmrl.bloom.sdk.model.MessageDeletedEvent
import pw.ephmrl.bloom.sdk.model.RawChat
import pw.ephmrl.bloom.sdk.model.UnsentMessage
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.model.UserBlockState
import java.time.Instant
import java.util.UUID

internal class MockBloomStore(
    val scenario: MockScenario,
    val clock: () -> Instant,
) {
    var me = User(id = "me", username = "bloom_user", displayName = "Bloom User")
    val chats = mutableListOf<ChatResponse>()
    val messages = mutableMapOf<Int, MutableList<DecryptedMessageWithReply>>()
    val drafts = mutableMapOf<Int, Draft>()
    val unsent = mutableMapOf<Int, MutableList<UnsentMessage>>()
    val blocked = mutableSetOf<String>()
    var nextChatId = 100
    var nextMessageId = 1000
    var chatsListener: BloomChatsListener? = null
    var messagesListener: BloomMessagesListener? = null
    var deletedListener: BloomMessagesDeletedListener? = null
    var previewListener: BloomLinkPreviewListener? = null
    var connected = true

    init {
        if (scenario != MockScenario.Empty) {
            val now = clock()
            val count = if (scenario == MockScenario.Large) 30 else 1
            repeat(count) { index ->
                val peer = User(
                    id = "peer-$index",
                    username = "friend_$index",
                    displayName = "Friend $index",
                    description = if (index == 0) "Hello from mock mode" else null,
                )
                val chatId = nextChatId++
                val last = message(chatId, peer.id, "Mock message $index", now.minusSeconds(60L * (index + 1)))
                val chat = ChatResponse(
                    rawChat = RawChat(
                        id = chatId,
                        type = "direct",
                        members = listOf(me, peer),
                        createdAt = now.minusSeconds(3600L * (index + 1)),
                    ),
                    me = me,
                    recipient = peer,
                    lastMessage = last,
                    lastReadMessageId = nextMessageId,
                )
                chats += chat
                messages[chatId] = mutableListOf(last)
            }
        }
    }

    fun ensureOk() {
        if (scenario == MockScenario.Error) {
            throw BloomSdkException.OperationFailed(IllegalStateException("Mock backend error"))
        }
    }

    fun message(chatId: Int, authorId: String, content: String, at: Instant) =
        DecryptedMessageWithReply(
            DecryptedMessage(
                id = nextMessageId++,
                chatId = chatId,
                clientMessageId = "mock-${UUID.randomUUID()}",
                content = content,
                authorId = authorId,
                timestamp = at.toEpochMilli(),
                createdAt = at,
            ),
        )

    fun emitChats() {
        chatsListener?.onChatsUpdated(chats.toList())
    }

    fun peerFor(chat: ChatResponse) = chat.recipient ?: me

    fun findUser(id: String): User =
        chats.mapNotNull { it.recipient }.firstOrNull { it.id == id } ?: User(id = id, username = id)

    fun userJson(user: User) = JSONObject().apply {
        put("id", user.id)
        put("username", user.username)
        put("display_name", user.displayName ?: "")
    }.toString().toByteArray()

    fun draft(chatId: Int): Draft = drafts[chatId] ?: Draft(chatId)

    fun saveDraft(chatId: Int, content: String): Draft {
        val draft = Draft(chatId, content, clock())
        if (content.isEmpty()) drafts.remove(chatId) else drafts[chatId] = draft
        return draft
    }

    fun deleteDraft(chatId: Int) {
        drafts.remove(chatId)
    }

    fun unsent(chatId: Int): List<UnsentMessage> = unsent[chatId].orEmpty().toList()

    fun deleteUnsent(id: Long) {
        unsent.values.forEach { it.removeAll { message -> message.id == id } }
    }

    fun deleteMessage(messageId: Int, scope: String): MessageDeletedEvent {
        ensureOk()
        val chatId = messages.entries.firstOrNull { entry ->
            entry.value.any { it.id == messageId }
        }?.key ?: 0
        messages[chatId]?.removeAll { it.id == messageId }
        val event = MessageDeletedEvent(
            "message.deleted",
            messageId,
            chatId,
            listOf(messageId),
            scope == "everyone",
            clock(),
        )
        deletedListener?.onMessagesDeleted(event)
        return event
    }

    fun uploadMedia(input: MediaUploadInput): MediaAttachment {
        ensureOk()
        return MediaAttachment(
            id = "media-${UUID.randomUUID()}",
            kind = input.kind.ifEmpty { "file" },
            name = input.name,
            mimeType = input.mimeType,
            size = 1,
            fileUrl = "mock://file",
        )
    }

    fun downloadMedia(attachment: MediaAttachment, destinationPath: String): MediaDownloadResult {
        ensureOk()
        return MediaDownloadResult(destinationPath, attachment.size, cached = false)
    }

    fun updateLinkPreview(chatId: Int, url: String): LinkPreviewState {
        val state = LinkPreviewState(chatId, url, LinkPreviewState.STATUS_IDLE)
        previewListener?.onLinkPreviewUpdated(state)
        return state
    }

    fun uploadAvatar(): User {
        ensureOk()
        me = me.copy(avatar = "mock://avatar")
        return me
    }

    fun deleteAvatar(): User {
        ensureOk()
        me = me.copy(avatar = null)
        return me
    }

    fun blockUser(userId: String): UserBlockState {
        blocked += userId
        return UserBlockState(userId, true)
    }

    fun unblockUser(userId: String): UserBlockState {
        blocked -= userId
        return UserBlockState(userId, false)
    }
}
