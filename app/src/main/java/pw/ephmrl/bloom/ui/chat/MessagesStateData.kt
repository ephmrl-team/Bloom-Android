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

internal fun MessagesState.rebuildRows() {
    val resolved = resolvedThreadRoots()
    if (resolved != null) messages = resolved
    rows = ChatGrouping.rows(messages)
}

internal fun MessagesState.replaceData(incoming: List<DecryptedMessageWithReply>) {
    val existingById = messages.filter { it.id > 0 }.associateBy { it.id }
    val pending = messages.filter { it.id < 0 && !it.isTyping }
    val pendingByClient = pending
        .mapNotNull { item -> item.clientMessageId?.let { it to item } }
        .toMap()
    val typing = messages.firstOrNull { it.isTyping }
    val hasIncoming = incoming.any { it.id > 0 && it.authorId != currentUserId }

    val confirmed = incoming
        .map { message ->
            val base = existingById[message.id]
                ?: message.clientMessageId?.let { pendingByClient[it] }
            base?.merging(message, currentUserId)
                ?: MessageItem.fromSdk(message, currentUserId)
        }
        .filter { it.id > 0 }
        .distinctBy { it.id }
        .sortedBy { it.sentAt }

    val incomingIds = incoming.mapTo(hashSetOf()) { it.id }
    val incomingClients = incoming.mapNotNullTo(hashSetOf()) { it.clientMessageId }
    val remainingPending = pending.filter {
        it.id !in incomingIds && (it.clientMessageId == null || it.clientMessageId !in incomingClients)
    }

    messages = buildList {
        addAll(confirmed)
        addAll(remainingPending)
        if (typing != null && !hasIncoming) add(typing)
    }
    rebuildRows()
}

internal fun MessagesState.mergeData(incoming: List<DecryptedMessageWithReply>) {
    if (incoming.isEmpty()) return
    val unique = incoming.distinctBy { it.id }
    val existingById = messages.filter { it.id > 0 }.associateBy { it.id }
    val pendingByClient = messages
        .filter { it.id < 0 && !it.isTyping }
        .mapNotNull { item -> item.clientMessageId?.let { it to item } }
        .toMap()

    var addedIncoming = false
    val merged = unique.map { message ->
        val existing = existingById[message.id]
            ?: message.clientMessageId?.let { pendingByClient[it] }
        if (existing != null) {
            existing.merging(message, currentUserId)
        } else {
            if (message.id > 0 && message.authorId != currentUserId) addedIncoming = true
            MessageItem.fromSdk(message, currentUserId)
        }
    }

    val incomingIds = unique.mapTo(hashSetOf()) { it.id }
    val incomingClients = unique.mapNotNullTo(hashSetOf()) { it.clientMessageId }
    val confirmed = (messages.filter { it.id > 0 && it.id !in incomingIds } + merged)
        .distinctBy { it.id }
        .sortedBy { it.sentAt }
    val pending = messages.filter {
        it.id < 0 &&
            !it.isTyping &&
            it.id !in incomingIds &&
            (it.clientMessageId == null || it.clientMessageId !in incomingClients)
    }
    val typing = if (addedIncoming) null else messages.firstOrNull { it.isTyping }

    messages = buildList {
        addAll(confirmed)
        addAll(pending)
        if (typing != null) add(typing)
    }
    rebuildRows()
}

