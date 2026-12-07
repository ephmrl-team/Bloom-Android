package pw.ephmrl.bloom.sdk

import android.os.Handler
import android.os.Looper
import android.util.Log
import client.BackgroundErrorListener as GoBackgroundErrorListener
import client.BloomClient as GoBloomClient
import client.ChatsListener as GoChatsListener
import client.Client as GoClient
import client.ConnectionListener as GoConnectionListener
import client.CreateChatRequest as GoCreateChatRequest
import client.EditRequest as GoEditRequest
import client.MessagesListener as GoMessagesListener
import client.MessagesSeenListener as GoMessagesSeenListener
import client.ReconnectListener as GoReconnectListener
import client.TypingListener as GoTypingListener
import client.UserListener as GoUserListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.internal.objects
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import pw.ephmrl.bloom.sdk.model.BloomMemory
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.EditRequest
import pw.ephmrl.bloom.sdk.model.EditUserResponse
import pw.ephmrl.bloom.sdk.model.LoginResult
import pw.ephmrl.bloom.sdk.model.MessageSeenEvent
import pw.ephmrl.bloom.sdk.model.RegisterResult
import pw.ephmrl.bloom.sdk.model.StartExchangeSessionResponse
import pw.ephmrl.bloom.sdk.model.TypingUpdateEvent
import pw.ephmrl.bloom.sdk.model.User
import java.io.File

class BloomClient private constructor(
    private val sdk: GoBloomClient,
    val configuration: BloomConfiguration,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var initialized = false

    @Volatile
    private var chatsListener: BloomChatsListener? = null

    @Volatile
    private var userListener: BloomUserListener? = null

    @Volatile
    private var messagesListener: BloomMessagesListener? = null

    @Volatile
    private var messagesSeenListener: BloomMessagesSeenListener? = null

    @Volatile
    private var typingListener: BloomTypingListener? = null

    @Volatile
    private var connectionListener: BloomConnectionListener? = null

    @Volatile
    private var reconnectListener: BloomReconnectListener? = null

    @Volatile
    private var backgroundErrorListener: BloomBackgroundErrorListener? = null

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

            Log.w(TAG, "incompatible local database, recreating it", error)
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
            Log.w(TAG, "client close failed", error)
        } finally {
            initialized = false
        }
    }



    suspend fun register(): RegisterResult = run {
        val result = sdk.register(null) ?: throw BloomSdkException.MissingPayload()
        RegisterResult(
            userJson = result.userJSON,
            rawRecoveryKey = result.rawRecoveryKey,
        )
    }

    suspend fun login(rawRecoveryKey: String): LoginResult = run {
        val result = sdk.login(null, rawRecoveryKey) ?: throw BloomSdkException.MissingPayload()
        LoginResult(userJson = result.userJSON)
    }

    suspend fun restoreSession(): LoginResult = run {
        val result = sdk.restoreSession() ?: throw BloomSdkException.MissingPayload()
        LoginResult(userJson = result.userJSON)
    }

    suspend fun updateCredentials(userJson: ByteArray) = run {
        sdk.updateCredentialsUserJSON(userJson)
    }

    fun setToken(token: String?) {
        sdk.setToken(token)
    }

    fun clearCredentials() {
        sdk.clearCredentials()
    }



    suspend fun getMe(): User = run {
        parse(sdk.getMe(null), User::fromJson)
    }

    suspend fun getOrFetchMe(): User = run {
        parse(sdk.getOrFetchMe(null), User::fromJson)
    }

    suspend fun getUser(id: String): User = run {
        parse(sdk.getUser(null, id), User::fromJson)
    }

    suspend fun searchUsers(query: String): List<User> = run {
        parseList(sdk.searchUsers(null, query), User::fromJson)
    }

    suspend fun editUser(request: EditRequest): EditUserResponse = run {
        val sdkRequest = GoEditRequest().apply {
            username = request.username
            hasUsername = request.hasUsername
            displayName = request.displayName
            hasDisplayName = request.hasDisplayName
            description = request.description
            hasDescription = request.hasDescription
        }
        parse(sdk.editUser(null, sdkRequest), EditUserResponse::fromJson)
    }



    suspend fun createChat(userId: String): ChatResponse = run {
        val sdkRequest = GoCreateChatRequest().apply { userID = userId }
        parse(sdk.createChat(null, sdkRequest), ChatResponse::fromJson)
    }

    suspend fun getChats(): List<ChatResponse> = run {
        parseList(sdk.getChats(null), ChatResponse::fromJson)
    }

    suspend fun getChatsData(): ByteArray = run {
        sdk.getChats(null) ?: throw BloomSdkException.MissingPayload()
    }

    suspend fun getLocalChats(): List<ChatResponse> = run {
        parseList(sdk.getLocalChats(), ChatResponse::fromJson)
    }

    fun startChatsSync() {
        sdk.startChatsSync()
    }

    fun stopChatsSync() {
        sdk.stopChatsSync()
    }



    suspend fun loadMessages(
        chatId: Int,
        beforeId: Int = 0,
        sourceType: String = "auto",
    ): List<DecryptedMessageWithReply> = run {
        parseList(
            sdk.loadMessagesJSON(null, sourceType, chatId.toLong(), beforeId.toLong()),
            DecryptedMessageWithReply::fromJson,
        )
    }

    suspend fun syncMessages(
        chatId: Int,
        afterId: Int = 0,
    ): List<DecryptedMessageWithReply> = run {
        parseList(
            sdk.syncMessagesJSON(null, chatId.toLong(), afterId.toLong()),
            DecryptedMessageWithReply::fromJson,
        )
    }

    suspend fun loadThreadMessages(
        chatId: Int,
        messageId: Int,
        beforeId: Int = 0,
        afterId: Int = 0,
        count: Int = 100,
    ): List<DecryptedMessageWithReply> = run {
        parseList(
            sdk.loadThreadMessages(
                null,
                chatId.toLong(),
                messageId.toLong(),
                beforeId.toLong(),
                afterId.toLong(),
                count.toLong(),
            ),
            DecryptedMessageWithReply::fromJson,
        )
    }

    suspend fun sendMessage(
        chatId: Int,
        replyToId: Int = -1,
        content: String,
        clientMessageId: String,
    ): DecryptedMessageWithReply = run {
        val response = parse(
            sdk.sendMessageWithClientID(
                null,
                chatId.toLong(),
                replyToId.toLong(),
                content,
                clientMessageId,
            ),
            DecryptedMessageWithReply::fromJson,
        )
        Log.d(TAG, "sendMessage response: ${describeMessage(response)}")
        response
    }

    suspend fun markMessagesSeen(chatId: Int, messageIds: List<Int>) = run {
        val ids = JSONArray().apply { messageIds.forEach { put(it) } }
        sdk.markMessagesSeenJSON(null, chatId.toLong(), ids.toString())
    }



    suspend fun openChat(chatId: Int) = run {
        sdk.openChat(chatId.toLong())
    }

    suspend fun closeChat(chatId: Int) = run {
        sdk.closeChat(chatId.toLong())
    }

    suspend fun startTyping(chatId: Int) = run {
        sdk.startTyping(chatId.toLong())
    }

    suspend fun stopTyping(chatId: Int) = run {
        sdk.stopTyping(chatId.toLong())
    }



    fun cancelExchange() {
        sdk.cancelExchange()
    }

    suspend fun exchange(type: String, roomId: String, fingerprint: String): String = run {
        sdk.exchange(null, type, roomId, fingerprint)
    }

    suspend fun startExchangeSession(type: String): StartExchangeSessionResponse = run {
        parse(sdk.startExchangeSession(null, type), StartExchangeSessionResponse::fromJson)
    }

    fun generateExchangeFingerprint(): String = sdk.generateExchangeFingerprint()



    suspend fun registerPushToken(token: String, environment: String) = run {
        sdk.registerPushToken(null, token, environment)
        Unit
    }

    suspend fun unregisterPushToken(token: String) = run {
        sdk.unregisterPushToken(null, token)
        Unit
    }



    fun isWebSocketConnected(): Boolean = sdk.isWebSocketConnected()

    fun logFilePath(): String = sdk.logFilePath()

    fun freeMemory() {
        sdk.freeMemory()
    }

    fun memoryUsage(): BloomMemory = try {
        BloomJson.objectFrom(sdk.memoryUsageJSON())?.let(BloomMemory::fromJson)
            ?: BloomMemory.ZERO
    } catch (error: Throwable) {
        Log.e(TAG, "memory stats failed", error)
        BloomMemory.ZERO
    }



    fun registerChatsListener(listener: BloomChatsListener?) {
        chatsListener = listener
        if (listener == null) {
            sdk.unregisterChatsListener()
        } else {
            sdk.registerChatsListener(chatsAdapter)
        }
    }

    fun registerUserListener(listener: BloomUserListener?) {
        userListener = listener
        if (listener == null) {
            sdk.unregisterUserListener()
        } else {
            sdk.registerUserListener(userAdapter)
        }
    }

    fun registerMessagesListener(listener: BloomMessagesListener?) {
        messagesListener = listener
        if (listener == null) {
            sdk.unregisterMessagesListener()
        } else {
            sdk.registerMessagesListener(messagesAdapter)
        }
    }

    fun registerMessagesSeenListener(listener: BloomMessagesSeenListener?) {
        messagesSeenListener = listener
        if (listener == null) {
            sdk.unregisterMessagesSeenListener()
        } else {
            sdk.registerMessagesSeenListener(messagesSeenAdapter)
        }
    }

    fun registerTypingListener(listener: BloomTypingListener?) {
        typingListener = listener
        if (listener == null) {
            sdk.unregisterTypingListener()
        } else {
            sdk.registerTypingListener(typingAdapter)
        }
    }

    fun registerConnectionListener(listener: BloomConnectionListener?) {
        connectionListener = listener
        if (listener == null) {
            sdk.unregisterConnectionListener()
        } else {
            sdk.registerConnectionListener(connectionAdapter)
        }
    }

    fun registerReconnectListener(listener: BloomReconnectListener?) {
        reconnectListener = listener
        if (listener == null) {
            sdk.unregisterReconnectListener()
        } else {
            sdk.registerReconnectListener(reconnectAdapter)
        }
    }

    fun registerBackgroundErrorListener(listener: BloomBackgroundErrorListener?) {
        backgroundErrorListener = listener
        if (listener == null) {
            sdk.unregisterBackgroundErrorListener()
        } else {
            sdk.registerBackgroundErrorListener(backgroundErrorAdapter)
        }
    }



    private val chatsAdapter = object : GoChatsListener {
        override fun onChatsUpdated(chatsJSON: ByteArray?) {
            val listener = chatsListener ?: return
            val chats = try {
                parseList(chatsJSON, ChatResponse::fromJson)
            } catch (error: Throwable) {
                Log.e(TAG, "chats payload decode failed", error)
                return
            }
            dispatch { listener.onChatsUpdated(chats) }
        }
    }

    private val userAdapter = object : GoUserListener {
        override fun onUserUpdated(userJSON: ByteArray?) {
            val listener = userListener ?: return
            val user = try {
                parse(userJSON, User::fromJson)
            } catch (error: Throwable) {
                Log.e(TAG, "user payload decode failed", error)
                return
            }
            dispatch { listener.onUserUpdated(user) }
        }
    }

    private val messagesAdapter = object : GoMessagesListener {
        override fun onNewMessage(messageJSON: ByteArray?) {
            val listener = messagesListener ?: return
            val message = try {
                parse(messageJSON, DecryptedMessageWithReply::fromJson)
            } catch (error: Throwable) {
                Log.e(TAG, "message payload decode failed", error)
                return
            }
            Log.d(TAG, "WS message: ${describeMessage(message)}")
            dispatch { listener.onNewMessage(message) }
        }
    }

    private val messagesSeenAdapter = object : GoMessagesSeenListener {
        override fun onMessagesSeen(messagesSeenJSON: ByteArray?) {
            val listener = messagesSeenListener ?: return
            val event = try {
                parse(messagesSeenJSON, MessageSeenEvent::fromJson)
            } catch (error: Throwable) {
                Log.e(TAG, "messages seen payload decode failed", error)
                return
            }
            dispatch { listener.onMessagesSeen(event) }
        }
    }

    private val typingAdapter = object : GoTypingListener {
        override fun onTypingUpdated(typingJSON: ByteArray?) {
            val listener = typingListener ?: return
            val event = try {
                parse(typingJSON, TypingUpdateEvent::fromJson)
            } catch (error: Throwable) {
                Log.e(TAG, "typing payload decode failed", error)
                return
            }
            dispatch { listener.onTypingUpdated(event) }
        }
    }

    private val connectionAdapter = object : GoConnectionListener {
        override fun onConnected() {
            val listener = connectionListener ?: return
            dispatch { listener.onConnected() }
        }

        override fun onDisconnected() {
            val listener = connectionListener ?: return
            dispatch { listener.onDisconnected() }
        }
    }

    private val reconnectAdapter = object : GoReconnectListener {
        override fun onReconnect() {
            val listener = reconnectListener ?: return
            dispatch { listener.onReconnect() }
        }
    }

    private val backgroundErrorAdapter = object : GoBackgroundErrorListener {
        override fun onBackgroundError(errorJSON: ByteArray?) {
            val listener = backgroundErrorListener ?: return
            val message = try {
                BloomJson.objectFrom(errorJSON)?.stringOrNull("error")
            } catch (error: Throwable) {
                Log.e(TAG, "background error payload decode failed", error)
                null
            } ?: "Unknown background error"

            dispatch { listener.onBackgroundError(BloomSdkException.Background(message)) }
        }
    }

    private fun describeMessage(message: DecryptedMessageWithReply): String =
        "id=${message.id}, chatId=${message.chatId}, " +
            "clientMessageId=${message.clientMessageId}, authorId=${message.authorId}, " +
            "timestamp=${message.timestamp}, createdAt=${message.createdAt}, " +
            "date=${message.date}, threadRootId=${message.threadRootId}, " +
            "replyToId=${message.replyTo?.id}, seenAt=${message.seenAt}, " +
            "contentLength=${message.content.length}"

    private fun dispatch(action: () -> Unit) {
        mainHandler.post {
            try {
                action()
            } catch (error: Throwable) {
                Log.e(TAG, "listener callback failed", error)
            }
        }
    }

    private fun resetDatabase() {
        File(configuration.storagePath).listFiles()?.forEach { it.deleteRecursively() }
    }

    private suspend fun <T> run(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (error: BloomSdkException) {
            throw error
        } catch (error: Throwable) {
            throw BloomSdkException.OperationFailed(error)
        }
    }

    private fun <T> parse(bytes: ByteArray?, decoder: (JSONObject) -> T): T {
        val json = try {
            BloomJson.objectFrom(bytes)
        } catch (error: Throwable) {
            throw BloomSdkException.Decoding(error)
        } ?: throw BloomSdkException.MissingPayload()

        return try {
            decoder(json)
        } catch (error: Throwable) {
            throw BloomSdkException.Decoding(error)
        }
    }

    private fun <T> parseList(bytes: ByteArray?, decoder: (JSONObject) -> T): List<T> {
        val array = try {
            BloomJson.arrayFrom(bytes)
        } catch (error: Throwable) {
            throw BloomSdkException.Decoding(error)
        } ?: return emptyList()

        return try {
            array.objects().map(decoder)
        } catch (error: Throwable) {
            throw BloomSdkException.Decoding(error)
        }
    }
}
