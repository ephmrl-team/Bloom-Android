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

internal fun MessagesState.receive(message: DecryptedMessageWithReply) {
    val incomingChatId = message.chatId
    if (incomingChatId != null && incomingChatId != chatId) return

    val echoIndex = message.clientMessageId?.let { clientId ->
        messages.indexOfFirst { it.id < 0 && it.clientMessageId == clientId }
    }?.takeIf { it >= 0 }

    if (echoIndex != null) {
        val pending = messages[echoIndex]
        val merged = pending.merging(message, currentUserId)
        messages = messages.toMutableList().also { it[echoIndex] = merged }
        unsentIds = unsentIds - pending.id
        noteSeen(message)
        rebuildRows()
        markIncomingAsSeen()
        return
    }

    val existingIndex = messages.indexOfFirst { it.id == message.id }
    if (existingIndex >= 0) {
        messages = messages.toMutableList().also {
            it[existingIndex] = it[existingIndex].merging(message, currentUserId)
        }
        noteSeen(message)
        rebuildRows()
        markIncomingAsSeen()
        return
    }

    val isPeer = message.authorId.isNotEmpty() && message.authorId != currentUserId

    val typingIndex = messages.indexOfFirst { it.isTyping }
    if (typingIndex >= 0) {
        typingRemovalJob?.cancel()
        typingRemovalJob = null
        peerIsTyping = false
        val typing = messages[typingIndex]
        typingRenderId?.let(::clearAppearing)
        typingRenderId = null
        val item = MessageItem.fromSdk(
            message = message,
            currentUserId = currentUserId,
            renderId = typing.renderId,
        )
        messages = messages.toMutableList().also { it[typingIndex] = item }
        noteSeen(message)
        rebuildRows()
        if (isPeer && isListAtBottom) scrollToBottomRequest++
        markIncomingAsSeen()
        return
    }

    appendItem(MessageItem.fromSdk(message, currentUserId))
    if (isPeer && isListAtBottom) scrollToBottomRequest++
    noteSeen(message)
    markIncomingAsSeen()
}

