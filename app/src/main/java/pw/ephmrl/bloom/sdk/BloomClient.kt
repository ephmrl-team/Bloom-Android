package pw.ephmrl.bloom.sdk

import android.os.Handler
import android.os.Looper
import pw.ephmrl.bloom.core.BloomLog
import client.BloomClient as GoBloomClient
import client.Client as GoClient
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
import pw.ephmrl.bloom.sdk.model.RegisterResult
import pw.ephmrl.bloom.sdk.model.StartExchangeSessionResponse
import pw.ephmrl.bloom.sdk.model.UnsentMessage
import pw.ephmrl.bloom.sdk.model.UnsentResendResult
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.model.UserBlockState
import java.io.File

class BloomClient private constructor(
    private val sdk: GoBloomClient,
    val configuration: BloomConfiguration,
) : BloomApi {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val core = BloomCoreApi(sdk)
    private val chatParity = BloomParityChat(sdk)
    private val mediaParity = BloomParityMedia(sdk)
    private val listeners = BloomClientListeners(sdk, mainHandler)

    @Volatile
    private var initialized = false

    val isInitialized: Boolean get() = initialized

    companion object {
        private const val TAG = "BloomClient"

        fun create(configuration: BloomConfiguration): BloomClient {
            val sdk = GoClient.newClient(
                configuration.baseUrl,
                configuration.websocketUrl,
                configuration.storagePath,
                configuration.encryptionKey,
            ) ?: throw BloomSdkException.ClientUnavailable()
            return BloomClient(sdk, configuration)
        }
    }

    @Synchronized
    fun initialize() {
        if (initialized) return
        try {
            sdk.initialize()
        } catch (error: Throwable) {
            if (!BloomSdkException.isDatabaseFailure(error)) {
                throw BloomSdkException.InitializationFailed(error)
            }
            BloomLog.w(TAG, "incompatible local database, recreating it", error)
            resetDatabase()
            try {
                sdk.initialize()
            } catch (retryError: Throwable) {
                throw BloomSdkException.InitializationFailed(retryError)
            }
        }
        initialized = true
    }

    @Synchronized
    fun shutdown() {
        try {
            sdk.close()
        } catch (error: Throwable) {
            BloomLog.w(TAG, "client close failed", error)
        } finally {
            initialized = false
        }
    }

    override suspend fun register(): RegisterResult = core.register()
    override suspend fun login(rawRecoveryKey: String): LoginResult = core.login(rawRecoveryKey)
    override suspend fun restoreSession(): LoginResult = core.restoreSession()
    override suspend fun updateCredentials(userJson: ByteArray) = core.updateCredentials(userJson)
    override fun setToken(token: String?) = core.setToken(token)
    override fun clearCredentials() = core.clearCredentials()
    override suspend fun getMe(): User = core.getMe()
    override suspend fun getOrFetchMe(): User = core.getOrFetchMe()
    override suspend fun getUser(id: String): User = core.getUser(id)
    override suspend fun searchUsers(query: String): List<User> = core.searchUsers(query)
    override suspend fun editUser(request: EditRequest): EditUserResponse = core.editUser(request)
    override suspend fun createChat(userId: String): ChatResponse = core.createChat(userId)
    override suspend fun getChats(): List<ChatResponse> = core.getChats()
    override suspend fun getChatsData(): ByteArray = core.getChatsData()
    override suspend fun getLocalChats(): List<ChatResponse> = core.getLocalChats()
    override fun startChatsSync() = core.startChatsSync()
    override fun stopChatsSync() = core.stopChatsSync()

    override suspend fun loadMessages(
        chatId: Int,
        beforeId: Int,
        sourceType: String,
    ): List<DecryptedMessageWithReply> = core.loadMessages(chatId, beforeId, sourceType)

    override suspend fun syncMessages(
        chatId: Int,
        afterId: Int,
    ): List<DecryptedMessageWithReply> = core.syncMessages(chatId, afterId)

    override suspend fun loadThreadMessages(
        chatId: Int,
        messageId: Int,
        beforeId: Int,
        afterId: Int,
        count: Int,
    ): List<DecryptedMessageWithReply> = core.loadThreadMessages(chatId, messageId, beforeId, afterId, count)

    override suspend fun sendMessage(
        chatId: Int,
        replyToId: Int,
        content: String,
        clientMessageId: String,
    ): DecryptedMessageWithReply = core.sendMessage(chatId, replyToId, content, clientMessageId)

    override suspend fun markMessagesSeen(chatId: Int, messageIds: List<Int>) =
        core.markMessagesSeen(chatId, messageIds)

    override suspend fun openChat(chatId: Int) = core.openChat(chatId)
    override suspend fun closeChat(chatId: Int) = core.closeChat(chatId)
    override suspend fun startTyping(chatId: Int) = core.startTyping(chatId)
    override suspend fun stopTyping(chatId: Int) = core.stopTyping(chatId)
    override fun cancelExchange() = core.cancelExchange()
    override suspend fun exchange(type: String, roomId: String, fingerprint: String): String =
        core.exchange(type, roomId, fingerprint)
    override suspend fun startExchangeSession(type: String): StartExchangeSessionResponse =
        core.startExchangeSession(type)
    override fun generateExchangeFingerprint(): String = core.generateExchangeFingerprint()
    override suspend fun registerPushToken(token: String, environment: String) =
        core.registerPushToken(token, environment)
    override suspend fun unregisterPushToken(token: String) = core.unregisterPushToken(token)
    override fun isWebSocketConnected(): Boolean = core.isWebSocketConnected()
    override fun logFilePath(): String = core.logFilePath()
    override fun freeMemory() = core.freeMemory()
    override fun memoryUsage(): BloomMemory = core.memoryUsage()

    override fun registerChatsListener(listener: BloomChatsListener?) = listeners.registerChatsListener(listener)
    override fun registerUserListener(listener: BloomUserListener?) = listeners.registerUserListener(listener)
    override fun registerMessagesListener(listener: BloomMessagesListener?) =
        listeners.registerMessagesListener(listener)
    override fun registerMessagesSeenListener(listener: BloomMessagesSeenListener?) =
        listeners.registerMessagesSeenListener(listener)
    override fun registerMessagesDeletedListener(listener: BloomMessagesDeletedListener?) =
        listeners.registerMessagesDeletedListener(listener)
    override fun registerLinkPreviewListener(listener: BloomLinkPreviewListener?) =
        listeners.registerLinkPreviewListener(listener)
    override fun registerTypingListener(listener: BloomTypingListener?) = listeners.registerTypingListener(listener)
    override fun registerConnectionListener(listener: BloomConnectionListener?) =
        listeners.registerConnectionListener(listener)
    override fun registerReconnectListener(listener: BloomReconnectListener?) =
        listeners.registerReconnectListener(listener)
    override fun registerBackgroundErrorListener(listener: BloomBackgroundErrorListener?) =
        listeners.registerBackgroundErrorListener(listener)

    override suspend fun deleteChat(chatId: Int, scope: String) = chatParity.deleteChat(chatId, scope)
    override suspend fun pinChat(chatId: Int): ChatPinState = chatParity.pinChat(chatId)
    override suspend fun unpinChat(chatId: Int): ChatPinState = chatParity.unpinChat(chatId)
    override suspend fun muteChat(chatId: Int): ChatMuteState = chatParity.muteChat(chatId)
    override suspend fun unmuteChat(chatId: Int): ChatMuteState = chatParity.unmuteChat(chatId)

    override suspend fun sendMessageWithAttachments(
        chatId: Int,
        replyToId: Int,
        caption: String,
        attachments: List<MediaAttachment>,
        clientMessageId: String,
    ): DecryptedMessageWithReply = chatParity.sendWithAttachments(
        chatId, replyToId, caption, attachments, clientMessageId,
    )

    override suspend fun deleteMessage(messageId: Int, scope: String): MessageDeletedEvent =
        chatParity.deleteMessage(messageId, scope)
    override suspend fun syncMessageDeletions(chatId: Int) = chatParity.syncMessageDeletions(chatId)
    override suspend fun getDraft(chatId: Int): Draft = chatParity.getDraft(chatId)
    override suspend fun saveDraft(chatId: Int, content: String): Draft = chatParity.saveDraft(chatId, content)
    override suspend fun deleteDraft(chatId: Int) = chatParity.deleteDraft(chatId)
    override suspend fun getUnsentMessages(chatId: Int): List<UnsentMessage> = chatParity.getUnsentMessages(chatId)
    override suspend fun deleteUnsentMessage(id: Long) = chatParity.deleteUnsentMessage(id)
    override suspend fun resendUnsentMessage(id: Long): DecryptedMessageWithReply = chatParity.resendUnsentMessage(id)
    override suspend fun resendUnsentMessages(chatId: Int): UnsentResendResult = chatParity.resendUnsentMessages(chatId)

    override suspend fun uploadMedia(input: MediaUploadInput): MediaAttachment = mediaParity.uploadMedia(input)
    override suspend fun downloadMedia(
        attachment: MediaAttachment,
        destinationPath: String,
    ): MediaDownloadResult = mediaParity.downloadMedia(attachment, destinationPath)
    override suspend fun getMediaQuota(): MediaQuota = mediaParity.getMediaQuota()
    override suspend fun listMediaFiles(limit: Int, beforeId: Long): MediaFileList =
        mediaParity.listMediaFiles(limit, beforeId)
    override suspend fun deleteMediaFile(uploadId: Long) = mediaParity.deleteMediaFile(uploadId)
    override suspend fun deleteMediaAttachment(attachment: MediaAttachment) =
        mediaParity.deleteMediaAttachment(attachment)

    override suspend fun updateLinkPreview(chatId: Int, url: String): LinkPreviewState =
        chatParity.updateLinkPreview(chatId, url)
    override suspend fun getLinkPreview(chatId: Int): LinkPreviewState = chatParity.getLinkPreview(chatId)
    override suspend fun cancelLinkPreview(chatId: Int): LinkPreviewState = chatParity.cancelLinkPreview(chatId)

    override suspend fun uploadAvatar(
        data: ByteArray,
        contentType: String,
        thumbhash: String?,
    ): User = mediaParity.uploadAvatar(data, contentType, thumbhash)
    override suspend fun deleteAvatar(): User = mediaParity.deleteAvatar()
    override suspend fun getUserByUsername(username: String): User = mediaParity.getUserByUsername(username)
    override suspend fun blockUser(userId: String): UserBlockState = mediaParity.blockUser(userId)
    override suspend fun unblockUser(userId: String): UserBlockState = mediaParity.unblockUser(userId)
    override suspend fun getBlockedUsers(): List<User> = mediaParity.getBlockedUsers()
    override suspend fun isUserBlocked(userId: String): Boolean = mediaParity.isUserBlocked(userId)
    override suspend fun reportUser(userId: String, reason: String, details: String?) =
        mediaParity.reportUser(userId, reason, details)
    override suspend fun deleteAccount() = mediaParity.deleteAccount()

    private fun resetDatabase() {
        File(configuration.storagePath).listFiles()?.forEach { it.deleteRecursively() }
    }
}
