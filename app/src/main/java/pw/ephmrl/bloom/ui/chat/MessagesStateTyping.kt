package pw.ephmrl.bloom.ui.chat

import pw.ephmrl.bloom.core.BloomLog
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.sdk.BloomApi
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.MessageSeenEvent
import pw.ephmrl.bloom.sdk.model.User
import java.time.Instant
import java.util.UUID
private const val MESSAGES_TAG = "MessagesState"

internal fun MessagesState.setPeerTyping(typing: Boolean) {
    if (chatId < 0) return
    if (typing) beginTyping() else endTyping()
}

internal fun MessagesState.beginTyping() {
    typingRemovalJob?.cancel()
    typingRemovalJob = null
    if (peerIsTyping) return
    peerIsTyping = true
    if (messages.any { it.isTyping }) return
    val item = MessageItem(
        id = MessagesState.TYPING_ITEM_ID,
        content = "",
        me = false,
        isTyping = true,
    )
    typingRenderId = item.renderId
    markAppearing(item.renderId)
    appendItem(item)
}

internal fun MessagesState.endTyping() {
    if (!peerIsTyping) return
    peerIsTyping = false
    typingRemovalJob?.cancel()
    typingRemovalJob = scope.launch {
        delay(MessagesState.TYPING_REMOVAL_MS)
        removeTypingItem()
    }
}

internal fun MessagesState.removeTypingItem() {
    typingRemovalJob = null
    if (peerIsTyping) return
    val index = messages.indexOfFirst { it.isTyping }
    if (index < 0) return
    typingRenderId?.let(::clearAppearing)
    typingRenderId = null
    removeItem(index)
}

internal fun MessagesState.startTyping() {
    if (chatId <= 0) return
    scope.launch {
        try {
            backend.startTyping(chatId)
        } catch (error: Throwable) {
            BloomLog.e(MESSAGES_TAG, "start typing failed", error)
        }
    }
}

internal fun MessagesState.stopTyping() {
    if (chatId <= 0) return
    scope.launch {
        try {
            backend.stopTyping(chatId)
        } catch (error: Throwable) {
            BloomLog.e(MESSAGES_TAG, "stop typing failed", error)
        }
    }
}

