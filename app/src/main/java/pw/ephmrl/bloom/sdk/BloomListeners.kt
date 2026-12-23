package pw.ephmrl.bloom.sdk

import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.LinkPreviewState
import pw.ephmrl.bloom.sdk.model.MessageDeletedEvent
import pw.ephmrl.bloom.sdk.model.MessageSeenEvent
import pw.ephmrl.bloom.sdk.model.TypingUpdateEvent
import pw.ephmrl.bloom.sdk.model.User

fun interface BloomChatsListener {
    fun onChatsUpdated(chats: List<ChatResponse>)
}

fun interface BloomUserListener {
    fun onUserUpdated(user: User)
}

fun interface BloomMessagesListener {
    fun onNewMessage(message: DecryptedMessageWithReply)
}

fun interface BloomMessagesSeenListener {
    fun onMessagesSeen(event: MessageSeenEvent)
}

fun interface BloomMessagesDeletedListener {
    fun onMessagesDeleted(event: MessageDeletedEvent)
}

fun interface BloomLinkPreviewListener {
    fun onLinkPreviewUpdated(state: LinkPreviewState)
}

fun interface BloomTypingListener {
    fun onTypingUpdated(event: TypingUpdateEvent)
}

fun interface BloomBackgroundErrorListener {
    fun onBackgroundError(error: BloomSdkException)
}

fun interface BloomReconnectListener {
    fun onReconnect()
}

interface BloomConnectionListener {
    fun onConnected()
    fun onDisconnected()
}
