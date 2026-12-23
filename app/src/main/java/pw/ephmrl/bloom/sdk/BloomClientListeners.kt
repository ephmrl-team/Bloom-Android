package pw.ephmrl.bloom.sdk

import android.os.Handler

import pw.ephmrl.bloom.core.BloomLog
import client.BackgroundErrorListener as GoBackgroundErrorListener
import client.BloomClient as GoBloomClient
import client.ChatsListener as GoChatsListener
import client.ConnectionListener as GoConnectionListener
import client.LinkPreviewListener as GoLinkPreviewListener
import client.MessagesDeletedListener as GoMessagesDeletedListener
import client.MessagesListener as GoMessagesListener
import client.MessagesSeenListener as GoMessagesSeenListener
import client.ReconnectListener as GoReconnectListener
import client.TypingListener as GoTypingListener
import client.UserListener as GoUserListener
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import pw.ephmrl.bloom.sdk.model.LinkPreviewState
import pw.ephmrl.bloom.sdk.model.MessageDeletedEvent
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.MessageSeenEvent
import pw.ephmrl.bloom.sdk.model.TypingUpdateEvent
import pw.ephmrl.bloom.sdk.model.User

internal class BloomClientListeners(
    private val sdk: GoBloomClient,
    private val mainHandler: Handler,
) {
@Volatile
private var chatsListener: BloomChatsListener? = null

@Volatile
private var userListener: BloomUserListener? = null

@Volatile
private var messagesListener: BloomMessagesListener? = null

@Volatile
private var messagesSeenListener: BloomMessagesSeenListener? = null

@Volatile
private var messagesDeletedListener: BloomMessagesDeletedListener? = null

@Volatile
private var linkPreviewListener: BloomLinkPreviewListener? = null

@Volatile
private var typingListener: BloomTypingListener? = null

@Volatile
private var connectionListener: BloomConnectionListener? = null

@Volatile
private var reconnectListener: BloomReconnectListener? = null

@Volatile
private var backgroundErrorListener: BloomBackgroundErrorListener? = null

fun registerChatsListener(listener: BloomChatsListener?) {
    chatsListener = listener
    if (listener == null) sdk.unregisterChatsListener() else sdk.registerChatsListener(chatsAdapter)
}

fun registerUserListener(listener: BloomUserListener?) {
    userListener = listener
    if (listener == null) sdk.unregisterUserListener() else sdk.registerUserListener(userAdapter)
}

fun registerMessagesListener(listener: BloomMessagesListener?) {
    messagesListener = listener
    if (listener == null) sdk.unregisterMessagesListener() else sdk.registerMessagesListener(messagesAdapter)
}

fun registerMessagesSeenListener(listener: BloomMessagesSeenListener?) {
    messagesSeenListener = listener
    if (listener == null) sdk.unregisterMessagesSeenListener() else sdk.registerMessagesSeenListener(messagesSeenAdapter)
}

fun registerTypingListener(listener: BloomTypingListener?) {
    typingListener = listener
    if (listener == null) sdk.unregisterTypingListener() else sdk.registerTypingListener(typingAdapter)
}

fun registerConnectionListener(listener: BloomConnectionListener?) {
    connectionListener = listener
    if (listener == null) sdk.unregisterConnectionListener() else sdk.registerConnectionListener(connectionAdapter)
}

fun registerReconnectListener(listener: BloomReconnectListener?) {
    reconnectListener = listener
    if (listener == null) sdk.unregisterReconnectListener() else sdk.registerReconnectListener(reconnectAdapter)
}

fun registerBackgroundErrorListener(listener: BloomBackgroundErrorListener?) {
    backgroundErrorListener = listener
    if (listener == null) sdk.unregisterBackgroundErrorListener() else sdk.registerBackgroundErrorListener(backgroundErrorAdapter)
}
fun registerMessagesDeletedListener(listener: BloomMessagesDeletedListener?) {
    messagesDeletedListener = listener
    if (listener == null) sdk.unregisterMessagesDeletedListener()
    else sdk.registerMessagesDeletedListener(messagesDeletedAdapter)
}

fun registerLinkPreviewListener(listener: BloomLinkPreviewListener?) {
    linkPreviewListener = listener
    if (listener == null) sdk.unregisterLinkPreviewListener()
    else sdk.registerLinkPreviewListener(linkPreviewAdapter)
}

private val messagesDeletedAdapter = object : GoMessagesDeletedListener {
    override fun onMessagesDeleted(messagesDeletedJSON: ByteArray?) {
        val listener = messagesDeletedListener ?: return
        val event = try {
            sdkParse(messagesDeletedJSON, MessageDeletedEvent::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "messages deleted payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onMessagesDeleted(event) }
    }
}

private val linkPreviewAdapter = object : GoLinkPreviewListener {
    override fun onLinkPreviewUpdated(linkPreviewJSON: ByteArray?) {
        val listener = linkPreviewListener ?: return
        val state = try {
            sdkParse(linkPreviewJSON, LinkPreviewState::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "link preview payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onLinkPreviewUpdated(state) }
    }
}

private val chatsAdapter = object : GoChatsListener {
    override fun onChatsUpdated(chatsJSON: ByteArray?) {
        val listener = chatsListener ?: return
        val chats = try {
            sdkParseList(chatsJSON, ChatResponse::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "chats payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onChatsUpdated(chats) }
    }
}

private val userAdapter = object : GoUserListener {
    override fun onUserUpdated(userJSON: ByteArray?) {
        val listener = userListener ?: return
        val user = try {
            sdkParse(userJSON, User::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "user payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onUserUpdated(user) }
    }
}

private val messagesAdapter = object : GoMessagesListener {
    override fun onNewMessage(messageJSON: ByteArray?) {
        val listener = messagesListener ?: return
        val message = try {
            sdkParse(messageJSON, DecryptedMessageWithReply::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "message payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onNewMessage(message) }
    }
}

private val messagesSeenAdapter = object : GoMessagesSeenListener {
    override fun onMessagesSeen(messagesSeenJSON: ByteArray?) {
        val listener = messagesSeenListener ?: return
        val event = try {
            sdkParse(messagesSeenJSON, MessageSeenEvent::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "messages seen payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onMessagesSeen(event) }
    }
}

private val typingAdapter = object : GoTypingListener {
    override fun onTypingUpdated(typingJSON: ByteArray?) {
        val listener = typingListener ?: return
        val event = try {
            sdkParse(typingJSON, TypingUpdateEvent::fromJson)
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "typing payload decode failed", error)
            return
        }
        sdkDispatch(mainHandler) { listener.onTypingUpdated(event) }
    }
}

private val connectionAdapter = object : GoConnectionListener {
    override fun onConnected() {
        val listener = connectionListener ?: return
        sdkDispatch(mainHandler) { listener.onConnected() }
    }

    override fun onDisconnected() {
        val listener = connectionListener ?: return
        sdkDispatch(mainHandler) { listener.onDisconnected() }
    }
}

private val reconnectAdapter = object : GoReconnectListener {
    override fun onReconnect() {
        val listener = reconnectListener ?: return
        sdkDispatch(mainHandler) { listener.onReconnect() }
    }
}

private val backgroundErrorAdapter = object : GoBackgroundErrorListener {
    override fun onBackgroundError(errorJSON: ByteArray?) {
        val listener = backgroundErrorListener ?: return
        val message = try {
            BloomJson.objectFrom(errorJSON)?.stringOrNull("error")
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "background error payload decode failed", error)
            null
        } ?: "Unknown background error"

        sdkDispatch(mainHandler) { listener.onBackgroundError(BloomSdkException.Background(message)) }
    }
}
}

