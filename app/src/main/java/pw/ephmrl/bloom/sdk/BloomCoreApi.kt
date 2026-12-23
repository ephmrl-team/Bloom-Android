package pw.ephmrl.bloom.sdk

import pw.ephmrl.bloom.core.BloomLog
import client.BloomClient as GoBloomClient
import client.CreateChatRequest as GoCreateChatRequest
import client.EditRequest as GoEditRequest
import org.json.JSONArray
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.model.BloomMemory
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.EditRequest
import pw.ephmrl.bloom.sdk.model.EditUserResponse
import pw.ephmrl.bloom.sdk.model.LoginResult
import pw.ephmrl.bloom.sdk.model.RegisterResult
import pw.ephmrl.bloom.sdk.model.StartExchangeSessionResponse
import pw.ephmrl.bloom.sdk.model.User

internal class BloomCoreApi(private val sdk: GoBloomClient) {
suspend fun register(): RegisterResult = sdkRun {
    val result = sdk.register(null) ?: throw BloomSdkException.MissingPayload()
    RegisterResult(
        userJson = result.userJSON,
        rawRecoveryKey = result.rawRecoveryKey,
    )
}

suspend fun login(rawRecoveryKey: String): LoginResult = sdkRun {
    val result = sdk.login(null, rawRecoveryKey) ?: throw BloomSdkException.MissingPayload()
    LoginResult(userJson = result.userJSON)
}

suspend fun restoreSession(): LoginResult = sdkRun {
    val result = sdk.restoreSession() ?: throw BloomSdkException.MissingPayload()
    LoginResult(userJson = result.userJSON)
}

suspend fun updateCredentials(userJson: ByteArray) = sdkRun {
    sdk.updateCredentialsUserJSON(userJson)
}

fun setToken(token: String?) {
    sdk.setToken(token)
}

fun clearCredentials() {
    sdk.clearCredentials()
}



suspend fun getMe(): User = sdkRun {
    sdkParse(sdk.getMe(null), User::fromJson)
}

suspend fun getOrFetchMe(): User = sdkRun {
    sdkParse(sdk.getOrFetchMe(null), User::fromJson)
}

suspend fun getUser(id: String): User = sdkRun {
    sdkParse(sdk.getUser(null, id), User::fromJson)
}

suspend fun searchUsers(query: String): List<User> = sdkRun {
    sdkParseList(sdk.searchUsers(null, query), User::fromJson)
}

suspend fun editUser(request: EditRequest): EditUserResponse = sdkRun {
    val sdkRequest = GoEditRequest().apply {
        username = request.username
        hasUsername = request.hasUsername
        displayName = request.displayName
        hasDisplayName = request.hasDisplayName
        description = request.description
        hasDescription = request.hasDescription
    }
    sdkParse(sdk.editUser(null, sdkRequest), EditUserResponse::fromJson)
}



suspend fun createChat(userId: String): ChatResponse = sdkRun {
    val sdkRequest = GoCreateChatRequest().apply { userID = userId }
    sdkParse(sdk.createChat(null, sdkRequest), ChatResponse::fromJson)
}

suspend fun getChats(): List<ChatResponse> = sdkRun {
    sdkParseList(sdk.getChats(null), ChatResponse::fromJson)
}

suspend fun getChatsData(): ByteArray = sdkRun {
    sdk.getChats(null) ?: throw BloomSdkException.MissingPayload()
}

suspend fun getLocalChats(): List<ChatResponse> = sdkRun {
    sdkParseList(sdk.getLocalChats(), ChatResponse::fromJson)
}

fun startChatsSync() {
    sdk.startChatsSync()
}

fun stopChatsSync() {
    sdk.stopChatsSync()
}



suspend fun loadMessages(
    chatId: Int,
    beforeId: Int,
    sourceType: String,
): List<DecryptedMessageWithReply> = sdkRun {
    sdkParseList(
        sdk.loadMessagesJSON(null, sourceType, chatId.toLong(), beforeId.toLong()),
        DecryptedMessageWithReply::fromJson,
    )
}

suspend fun syncMessages(
    chatId: Int,
    afterId: Int,
): List<DecryptedMessageWithReply> = sdkRun {
    sdkParseList(
        sdk.syncMessagesJSON(null, chatId.toLong(), afterId.toLong()),
        DecryptedMessageWithReply::fromJson,
    )
}

suspend fun loadThreadMessages(
    chatId: Int,
    messageId: Int,
    beforeId: Int,
    afterId: Int,
    count: Int,
): List<DecryptedMessageWithReply> = sdkRun {
    sdkParseList(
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
    replyToId: Int,
    content: String,
    clientMessageId: String,
): DecryptedMessageWithReply = sdkRun {
    val response = sdkParse(
        sdk.sendMessageWithClientID(
            null,
            chatId.toLong(),
            replyToId.toLong(),
            content,
            clientMessageId,
        ),
        DecryptedMessageWithReply::fromJson,
    )
    response
}

suspend fun markMessagesSeen(chatId: Int, messageIds: List<Int>) {
    sdkRun {
        val ids = JSONArray().apply { messageIds.forEach { put(it) } }
        sdk.markMessagesSeenJSON(null, chatId.toLong(), ids.toString())
        Unit
    }
}



suspend fun openChat(chatId: Int) = sdkRun {
    sdk.openChat(chatId.toLong())
}

suspend fun closeChat(chatId: Int) = sdkRun {
    sdk.closeChat(chatId.toLong())
}

suspend fun startTyping(chatId: Int) = sdkRun {
    sdk.startTyping(chatId.toLong())
}

suspend fun stopTyping(chatId: Int) = sdkRun {
    sdk.stopTyping(chatId.toLong())
}



fun cancelExchange() {
    sdk.cancelExchange()
}

suspend fun exchange(type: String, roomId: String, fingerprint: String): String = sdkRun {
    sdk.exchange(null, type, roomId, fingerprint)
}

suspend fun startExchangeSession(type: String): StartExchangeSessionResponse = sdkRun {
    sdkParse(sdk.startExchangeSession(null, type), StartExchangeSessionResponse::fromJson)
}

fun generateExchangeFingerprint(): String = sdk.generateExchangeFingerprint()



suspend fun registerPushToken(token: String, environment: String) = sdkRun {
    sdk.registerPushToken(null, token, environment)
    Unit
}

suspend fun unregisterPushToken(token: String) = sdkRun {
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
    BloomLog.e(BLOOM_TAG, "memory stats failed", error)
    BloomMemory.ZERO
}
}
