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

internal fun MessagesState.send(text: String) {
    val body = text.trim()
    if (body.isEmpty()) return
    if (chatId < 0 && pendingRecipient == null) return

    val pendingId = nextPendingId
    nextPendingId -= 1
    val item = pendingMessage(body, pendingId)
    markAppearing(item.renderId)
    appendItem(item)
    scope.launch { deliver(item) }
}

internal fun MessagesState.pendingMessage(body: String, id: Int): MessageItem {
    val target = replyTarget
    replyTarget = null
    val targetId = target?.id?.takeIf { it > 0 }
    val rootId = targetId?.let { threadRoot(it) } ?: threadRootId
    val replyToId = targetId ?: threadRootId
    val rootItem = rootId?.let { root -> messages.firstOrNull { it.id == root } }
    val preview = if (targetId == null) {
        if (replyToId == rootId) rootItem?.content else null
    } else {
        target?.content
    }
    return MessageItem(
        id = id,
        clientMessageId = UUID.randomUUID().toString(),
        content = body,
        sentAt = Instant.now(),
        me = true,
        replyToId = replyToId,
        replyPreview = preview,
        threadRootId = rootId,
    )
}

internal suspend fun MessagesState.deliver(item: MessageItem) {
    try {
        createPendingChatIfNeeded()
    } catch (error: Throwable) {
        finishSendFailure(item, error)
        return
    }
    deliverMessage(item)
}

internal suspend fun MessagesState.deliverMessage(item: MessageItem) {
    val parentId = item.replyToId ?: -1
    repeat(MessagesState.SEND_ATTEMPTS) { attempt ->
        if (messages.none { it.id == item.id }) return
        try {
            val message = backend.sendMessage(
                chatId = chatId,
                replyToId = if (parentId > 0) parentId else -1,
                content = item.content,
                clientMessageId = item.clientMessageId.orEmpty(),
            )
            resolvePending(item, message)
            unsentIds = unsentIds - item.id
            onMessageSent?.invoke(chatId, message)
            return
        } catch (error: Throwable) {
            if (attempt + 1 >= MessagesState.SEND_ATTEMPTS) {
                finishSendFailure(item, error)
                return
            }
            delay(MessagesState.SEND_RETRY_DELAY_MS * (attempt + 1))
        }
    }
}

internal suspend fun MessagesState.finishSendFailure(item: MessageItem, error: Throwable) {
    unsentIds = unsentIds + item.id
    BloomLog.e(MESSAGES_TAG, "message send failed", error)
    sync()
}

internal fun MessagesState.retryUnsentMessages() {
    if (unsentIds.isEmpty()) return
    val ids = unsentIds.toList()
    scope.launch {
        for (id in ids) {
            val item = messages.firstOrNull { it.id == id }
            if (item == null) {
                unsentIds = unsentIds - id
                continue
            }
            deliver(item)
        }
    }
}

internal fun MessagesState.resolvePending(item: MessageItem, message: DecryptedMessageWithReply) {
    val pendingIndex = messages.indexOfFirst { it.id == item.id }
        .takeIf { it >= 0 }
        ?: messages.indexOfFirst {
            it.id < 0 && it.clientMessageId == item.clientMessageId
        }.takeIf { it >= 0 }
    val existingIndex = messages.indexOfFirst { it.id == message.id }
        .takeIf { it >= 0 }

    unsentIds = unsentIds - item.id

    if (existingIndex != null) {
        mergeEcho(existingIndex, pendingIndex, item, message)
        noteSeen(message)
        return
    }

    if (pendingIndex == null) {
        noteSeen(message)
        return
    }

    messages = messages.toMutableList().also {
        it[pendingIndex] = it[pendingIndex].merging(message, currentUserId)
    }
    noteSeen(message)
    rebuildRows()
}

internal fun MessagesState.mergeEcho(
    existingIndex: Int,
    pendingIndex: Int?,
    item: MessageItem,
    message: DecryptedMessageWithReply,
) {
    val existing = messages[existingIndex]
    if (pendingIndex == null || pendingIndex == existingIndex) {
        messages = messages.toMutableList().also {
            it[existingIndex] = existing.merging(
                message = message,
                currentUserId = currentUserId,
                fallback = item,
            )
        }
        rebuildRows()
        return
    }

    val merged = item.merging(
        message = message,
        currentUserId = currentUserId,
        fallback = existing,
    )
    val list = messages.toMutableList()
    list[pendingIndex] = merged
    list.removeAt(existingIndex)
    messages = list
    if (existing.renderId != merged.renderId) clearAppearing(existing.renderId)
    rebuildRows()
}

internal suspend fun MessagesState.createPendingChatIfNeeded() {
    if (chatId >= 0) return
    val recipient = pendingRecipient ?: return
    val created = backend.createChat(recipient.id)
    val oldId = chatId
    chatId = created.id
    chat = created
    pendingRecipient = null
    onChatCreated?.invoke(oldId, created)
}
