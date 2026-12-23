package pw.ephmrl.bloom.sdk

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.model.BloomMemory
import pw.ephmrl.bloom.sdk.model.ChatMuteState
import pw.ephmrl.bloom.sdk.model.ChatPinState
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.Draft
import pw.ephmrl.bloom.sdk.model.EditRequest
import pw.ephmrl.bloom.sdk.model.EditUserResponse
import pw.ephmrl.bloom.sdk.model.LinkPreviewState
import pw.ephmrl.bloom.sdk.model.LoginResult
import pw.ephmrl.bloom.sdk.model.MediaAttachment
import pw.ephmrl.bloom.sdk.model.MediaDownloadResult
import pw.ephmrl.bloom.sdk.model.MediaFileList
import pw.ephmrl.bloom.sdk.model.MediaQuota
import pw.ephmrl.bloom.sdk.model.MediaUploadInput
import pw.ephmrl.bloom.sdk.model.MessageDeletedEvent
import pw.ephmrl.bloom.sdk.model.RawChat
import pw.ephmrl.bloom.sdk.model.RegisterResult
import pw.ephmrl.bloom.sdk.model.StartExchangeSessionResponse
import pw.ephmrl.bloom.sdk.model.UnsentMessage
import pw.ephmrl.bloom.sdk.model.UnsentResendResult
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.model.UserBlockState
import java.time.Instant

enum class MockScenario { Empty, Error, Large }

/** In-memory backend for mock mode and tests. */
class MockBloomApi(
    private val scenario: MockScenario = MockScenario.Empty,
    private val clock: () -> Instant = { Instant.now() },
) : BloomApi {
    private val store = MockBloomStore(scenario, clock)
    private var me: User get() = store.me
        set(value) { store.me = value }
    private val chats get() = store.chats
    private val messages get() = store.messages
    private val unsent get() = store.unsent
    private val blocked get() = store.blocked
    private var nextChatId: Int get() = store.nextChatId
        set(value) { store.nextChatId = value }
    private var chatsListener: BloomChatsListener? get() = store.chatsListener
        set(value) { store.chatsListener = value }
    private var messagesListener: BloomMessagesListener? get() = store.messagesListener
        set(value) { store.messagesListener = value }
    private var deletedListener: BloomMessagesDeletedListener? get() = store.deletedListener
        set(value) { store.deletedListener = value }
    private var previewListener: BloomLinkPreviewListener? get() = store.previewListener
        set(value) { store.previewListener = value }
    private val connected get() = store.connected
    private fun ensureOk() = store.ensureOk()
    private fun message(chatId: Int, authorId: String, content: String, at: Instant) =
        store.message(chatId, authorId, content, at)
    private fun emitChats() = store.emitChats()
    private fun findUser(id: String) = store.findUser(id)
    private fun userJson(user: User) = store.userJson(user)

    override suspend fun register(): RegisterResult {
        ensureOk()
        return RegisterResult(userJson = userJson(me), rawRecoveryKey = "mock-recovery-key")
    }

    override suspend fun login(rawRecoveryKey: String): LoginResult {
        ensureOk()
        return LoginResult(userJson = userJson(me))
    }

    override suspend fun restoreSession(): LoginResult {
        ensureOk()
        return LoginResult(userJson = userJson(me))
    }

    override suspend fun updateCredentials(userJson: ByteArray) = ensureOk()
    override fun setToken(token: String?) = Unit
    override fun clearCredentials() = Unit
    override suspend fun getMe(): User { ensureOk(); return me }
    override suspend fun getOrFetchMe(): User = getMe()
    override suspend fun getUser(id: String): User { ensureOk(); return findUser(id) }
    override suspend fun getUserByUsername(username: String): User {
        ensureOk()
        return chats.mapNotNull { it.recipient }.firstOrNull { it.username == username }
            ?: User(id = "user-$username", username = username)
    }

    override suspend fun searchUsers(query: String): List<User> {
        ensureOk()
        if (scenario == MockScenario.Empty) return emptyList()
        return chats.mapNotNull { it.recipient }
            .filter { query.isBlank() || it.username.contains(query, true) || it.displayName?.contains(query, true) == true }
    }

    override suspend fun editUser(request: EditRequest): EditUserResponse {
        ensureOk()
        me = me.copy(
            username = request.username?.takeIf { request.hasUsername } ?: me.username,
            displayName = request.displayName?.takeIf { request.hasDisplayName } ?: me.displayName,
            description = request.description?.takeIf { request.hasDescription } ?: me.description,
        )
        return EditUserResponse(success = true, user = me)
    }

    override suspend fun createChat(userId: String): ChatResponse {
        ensureOk()
        val existing = chats.firstOrNull { it.recipient?.id == userId }
        if (existing != null) return existing
        val peer = findUser(userId)
        val chat = ChatResponse(
            rawChat = RawChat(id = nextChatId++, type = "direct", members = listOf(me, peer), createdAt = clock()),
            me = me,
            recipient = peer,
        )
        chats.add(0, chat)
        messages[chat.id] = mutableListOf()
        emitChats()
        return chat
    }

    override suspend fun getChats(): List<ChatResponse> { ensureOk(); return chats.toList() }
    override suspend fun getChatsData(): ByteArray = "[]".toByteArray()
    override suspend fun getLocalChats(): List<ChatResponse> = getChats()
    override fun startChatsSync() = Unit
    override fun stopChatsSync() = Unit

    override suspend fun deleteChat(chatId: Int, scope: String) {
        ensureOk()
        chats.removeAll { it.id == chatId }
        emitChats()
    }

    override suspend fun pinChat(chatId: Int): ChatPinState { ensureOk(); return ChatPinState(chatId, true) }
    override suspend fun unpinChat(chatId: Int): ChatPinState { ensureOk(); return ChatPinState(chatId, false) }
    override suspend fun muteChat(chatId: Int): ChatMuteState { ensureOk(); return ChatMuteState(chatId, true) }
    override suspend fun unmuteChat(chatId: Int): ChatMuteState { ensureOk(); return ChatMuteState(chatId, false) }

    override suspend fun loadMessages(chatId: Int, beforeId: Int, sourceType: String): List<DecryptedMessageWithReply> {
        ensureOk()
        val list = messages[chatId].orEmpty()
        return if (beforeId <= 0) list.toList() else list.filter { it.id < beforeId }
    }

    override suspend fun syncMessages(chatId: Int, afterId: Int): List<DecryptedMessageWithReply> {
        ensureOk()
        return messages[chatId].orEmpty().filter { it.id > afterId }
    }

    override suspend fun loadThreadMessages(
        chatId: Int,
        messageId: Int,
        beforeId: Int,
        afterId: Int,
        count: Int,
    ): List<DecryptedMessageWithReply> {
        ensureOk()
        return messages[chatId].orEmpty().filter { it.threadRootId == messageId }
    }

    override suspend fun sendMessage(
        chatId: Int,
        replyToId: Int,
        content: String,
        clientMessageId: String,
    ): DecryptedMessageWithReply {
        ensureOk()
        val sent = message(chatId, me.id, content, clock())
        messages.getOrPut(chatId) { mutableListOf() }.add(sent)
        messagesListener?.onNewMessage(sent)
        emitChats()
        return sent
    }

    override suspend fun sendMessageWithAttachments(
        chatId: Int,
        replyToId: Int,
        caption: String,
        attachments: List<MediaAttachment>,
        clientMessageId: String,
    ): DecryptedMessageWithReply = sendMessage(chatId, replyToId, caption, clientMessageId)

    override suspend fun deleteMessage(messageId: Int, scope: String): MessageDeletedEvent =
        store.deleteMessage(messageId, scope)

    override suspend fun syncMessageDeletions(chatId: Int) = ensureOk()
    override suspend fun markMessagesSeen(chatId: Int, messageIds: List<Int>) = ensureOk()

    override suspend fun getDraft(chatId: Int): Draft = store.draft(chatId)
    override suspend fun saveDraft(chatId: Int, content: String): Draft = store.saveDraft(chatId, content)
    override suspend fun deleteDraft(chatId: Int) = store.deleteDraft(chatId)
    override suspend fun getUnsentMessages(chatId: Int): List<UnsentMessage> = store.unsent(chatId)
    override suspend fun deleteUnsentMessage(id: Long) = store.deleteUnsent(id)
    override suspend fun resendUnsentMessage(id: Long): DecryptedMessageWithReply {
        ensureOk()
        val item = unsent.values.flatten().firstOrNull { it.id == id }
            ?: throw BloomSdkException.MissingPayload()
        store.deleteUnsent(id)
        return sendMessage(item.chatId, item.replyToId ?: -1, item.content, item.clientMessageId)
    }
    override suspend fun resendUnsentMessages(chatId: Int): UnsentResendResult = UnsentResendResult()

    override suspend fun uploadMedia(input: MediaUploadInput): MediaAttachment = store.uploadMedia(input)
    override suspend fun downloadMedia(attachment: MediaAttachment, destinationPath: String): MediaDownloadResult =
        store.downloadMedia(attachment, destinationPath)
    override suspend fun getMediaQuota(): MediaQuota = MediaQuota()
    override suspend fun listMediaFiles(limit: Int, beforeId: Long): MediaFileList = MediaFileList()
    override suspend fun deleteMediaFile(uploadId: Long) = ensureOk()
    override suspend fun deleteMediaAttachment(attachment: MediaAttachment) = ensureOk()

    override suspend fun updateLinkPreview(chatId: Int, url: String): LinkPreviewState =
        store.updateLinkPreview(chatId, url)
    override suspend fun getLinkPreview(chatId: Int): LinkPreviewState = LinkPreviewState(chatId)
    override suspend fun cancelLinkPreview(chatId: Int): LinkPreviewState = LinkPreviewState(chatId)

    override suspend fun uploadAvatar(data: ByteArray, contentType: String, thumbhash: String?): User =
        store.uploadAvatar()
    override suspend fun deleteAvatar(): User = store.deleteAvatar()
    override suspend fun blockUser(userId: String): UserBlockState = store.blockUser(userId)
    override suspend fun unblockUser(userId: String): UserBlockState = store.unblockUser(userId)
    override suspend fun getBlockedUsers(): List<User> = blocked.map(::findUser)
    override suspend fun isUserBlocked(userId: String): Boolean = userId in blocked
    override suspend fun reportUser(userId: String, reason: String, details: String?) = ensureOk()
    override suspend fun deleteAccount() { ensureOk(); clearCredentials() }

    override suspend fun openChat(chatId: Int) = ensureOk()
    override suspend fun closeChat(chatId: Int) = ensureOk()
    override suspend fun startTyping(chatId: Int) = ensureOk()
    override suspend fun stopTyping(chatId: Int) = ensureOk()
    override fun cancelExchange() = Unit
    override suspend fun exchange(type: String, roomId: String, fingerprint: String): String = "mock-recovery-key"
    override suspend fun startExchangeSession(type: String): StartExchangeSessionResponse =
        StartExchangeSessionResponse.fromJson(JSONObject().put("room_id", "mock-room").put("fingerprint", "mock-fingerprint"))
    override fun generateExchangeFingerprint(): String = "mock-fingerprint"
    override suspend fun registerPushToken(token: String, environment: String) = Unit
    override suspend fun unregisterPushToken(token: String) = Unit
    override fun isWebSocketConnected(): Boolean = connected && scenario != MockScenario.Error
    override fun logFilePath(): String = ""
    override fun freeMemory() = Unit
    override fun memoryUsage(): BloomMemory = BloomMemory.ZERO
    override fun registerChatsListener(listener: BloomChatsListener?) { chatsListener = listener }
    override fun registerUserListener(listener: BloomUserListener?) = Unit
    override fun registerMessagesListener(listener: BloomMessagesListener?) { messagesListener = listener }
    override fun registerMessagesSeenListener(listener: BloomMessagesSeenListener?) = Unit
    override fun registerMessagesDeletedListener(listener: BloomMessagesDeletedListener?) { deletedListener = listener }
    override fun registerLinkPreviewListener(listener: BloomLinkPreviewListener?) { previewListener = listener }
    override fun registerTypingListener(listener: BloomTypingListener?) = Unit
    override fun registerConnectionListener(listener: BloomConnectionListener?) = Unit
    override fun registerReconnectListener(listener: BloomReconnectListener?) = Unit
    override fun registerBackgroundErrorListener(listener: BloomBackgroundErrorListener?) = Unit
}
