package pw.ephmrl.bloom.sdk

import pw.ephmrl.bloom.sdk.model.BloomMemory
import pw.ephmrl.bloom.sdk.model.ChatPinState
import pw.ephmrl.bloom.sdk.model.ChatMuteState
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
import pw.ephmrl.bloom.sdk.model.RegisterResult
import pw.ephmrl.bloom.sdk.model.StartExchangeSessionResponse
import pw.ephmrl.bloom.sdk.model.UnsentMessage
import pw.ephmrl.bloom.sdk.model.UnsentResendResult
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.model.UserBlockState

/** Backend contract used by state holders and tests. BloomClient is the production implementation. */
interface BloomApi {
    suspend fun register(): RegisterResult
    suspend fun login(rawRecoveryKey: String): LoginResult
    suspend fun restoreSession(): LoginResult
    suspend fun updateCredentials(userJson: ByteArray)
    fun setToken(token: String?)
    fun clearCredentials()

    suspend fun getMe(): User
    suspend fun getOrFetchMe(): User
    suspend fun getUser(id: String): User
    suspend fun getUserByUsername(username: String): User
    suspend fun searchUsers(query: String): List<User>
    suspend fun editUser(request: EditRequest): EditUserResponse

    suspend fun createChat(userId: String): ChatResponse
    suspend fun getChats(): List<ChatResponse>
    suspend fun getChatsData(): ByteArray
    suspend fun getLocalChats(): List<ChatResponse>
    fun startChatsSync()
    fun stopChatsSync()
    suspend fun deleteChat(chatId: Int, scope: String = "me")
    suspend fun pinChat(chatId: Int): ChatPinState
    suspend fun unpinChat(chatId: Int): ChatPinState
    suspend fun muteChat(chatId: Int): ChatMuteState
    suspend fun unmuteChat(chatId: Int): ChatMuteState

    suspend fun loadMessages(
        chatId: Int,
        beforeId: Int = 0,
        sourceType: String = "auto",
    ): List<DecryptedMessageWithReply>

    suspend fun syncMessages(chatId: Int, afterId: Int = 0): List<DecryptedMessageWithReply>
    suspend fun loadThreadMessages(
        chatId: Int,
        messageId: Int,
        beforeId: Int = 0,
        afterId: Int = 0,
        count: Int = 100,
    ): List<DecryptedMessageWithReply>

    suspend fun sendMessage(
        chatId: Int,
        replyToId: Int = -1,
        content: String,
        clientMessageId: String,
    ): DecryptedMessageWithReply

    suspend fun sendMessageWithAttachments(
        chatId: Int,
        replyToId: Int,
        caption: String,
        attachments: List<MediaAttachment>,
        clientMessageId: String,
    ): DecryptedMessageWithReply

    suspend fun deleteMessage(messageId: Int, scope: String = "me"): MessageDeletedEvent
    suspend fun syncMessageDeletions(chatId: Int)
    suspend fun markMessagesSeen(chatId: Int, messageIds: List<Int>)

    suspend fun getDraft(chatId: Int): Draft
    suspend fun saveDraft(chatId: Int, content: String): Draft
    suspend fun deleteDraft(chatId: Int)
    suspend fun getUnsentMessages(chatId: Int): List<UnsentMessage>
    suspend fun deleteUnsentMessage(id: Long)
    suspend fun resendUnsentMessage(id: Long): DecryptedMessageWithReply
    suspend fun resendUnsentMessages(chatId: Int): UnsentResendResult

    suspend fun uploadMedia(input: MediaUploadInput): MediaAttachment
    suspend fun downloadMedia(
        attachment: MediaAttachment,
        destinationPath: String,
    ): MediaDownloadResult

    suspend fun getMediaQuota(): MediaQuota
    suspend fun listMediaFiles(limit: Int = 50, beforeId: Long = 0): MediaFileList
    suspend fun deleteMediaFile(uploadId: Long)
    suspend fun deleteMediaAttachment(attachment: MediaAttachment)

    suspend fun updateLinkPreview(chatId: Int, url: String): LinkPreviewState
    suspend fun getLinkPreview(chatId: Int): LinkPreviewState
    suspend fun cancelLinkPreview(chatId: Int): LinkPreviewState

    suspend fun uploadAvatar(
        data: ByteArray,
        contentType: String,
        thumbhash: String? = null,
    ): User

    suspend fun deleteAvatar(): User
    suspend fun blockUser(userId: String): UserBlockState
    suspend fun unblockUser(userId: String): UserBlockState
    suspend fun getBlockedUsers(): List<User>
    suspend fun isUserBlocked(userId: String): Boolean
    suspend fun reportUser(userId: String, reason: String, details: String? = null)
    suspend fun deleteAccount()

    suspend fun openChat(chatId: Int)
    suspend fun closeChat(chatId: Int)
    suspend fun startTyping(chatId: Int)
    suspend fun stopTyping(chatId: Int)

    fun cancelExchange()
    suspend fun exchange(type: String, roomId: String, fingerprint: String): String
    suspend fun startExchangeSession(type: String): StartExchangeSessionResponse
    fun generateExchangeFingerprint(): String

    suspend fun registerPushToken(token: String, environment: String)
    suspend fun unregisterPushToken(token: String)

    fun isWebSocketConnected(): Boolean
    fun logFilePath(): String
    fun freeMemory()
    fun memoryUsage(): BloomMemory

    fun registerChatsListener(listener: BloomChatsListener?)
    fun registerUserListener(listener: BloomUserListener?)
    fun registerMessagesListener(listener: BloomMessagesListener?)
    fun registerMessagesSeenListener(listener: BloomMessagesSeenListener?)
    fun registerMessagesDeletedListener(listener: BloomMessagesDeletedListener?)
    fun registerLinkPreviewListener(listener: BloomLinkPreviewListener?)
    fun registerTypingListener(listener: BloomTypingListener?)
    fun registerConnectionListener(listener: BloomConnectionListener?)
    fun registerReconnectListener(listener: BloomReconnectListener?)
    fun registerBackgroundErrorListener(listener: BloomBackgroundErrorListener?)
}
