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

internal fun MessagesState.load() {
    if (chatId < 0) {
        hasLoadedOnce = true
        isLoading = false
        return
    }
    scope.launch {
        isLoading = true
        loadFailed = false
        hasMore = false

        loadCached()
        hasMore = messages.size >= MessagesState.PAGE_SIZE
        isLoading = messages.isEmpty()
        if (hasMore) loadOlder()

        loadLatest()
        isLoading = false
        if (hasMore) loadOlder()

        loadNewer()
        restoreSeenState()
        markIncomingAsSeen()
        hasLoadedOnce = true
    }
}

internal suspend fun MessagesState.loadCached() {
    try {
        val cached = backend.loadMessages(chatId, 0, MessagesState.SOURCE_STORAGE)
        if (cached.isNotEmpty()) replaceData(cached)
    } catch (error: Throwable) {
        BloomLog.e(MESSAGES_TAG, "cached messages failed", error)
    }
}

internal suspend fun MessagesState.loadLatest() {
    try {
        val latest = backend.loadMessages(chatId, 0, MessagesState.SOURCE_AUTO)
        mergeData(latest)
        hasMore = messages.size >= MessagesState.PAGE_SIZE
    } catch (error: Throwable) {
        if (messages.isEmpty()) loadFailed = true
        hasMore = messages.size >= MessagesState.PAGE_SIZE
        BloomLog.e(MESSAGES_TAG, "latest messages failed", error)
    }
}

internal suspend fun MessagesState.loadNewer() {
    val newestId = messages.filter { it.id > 0 }.maxOfOrNull { it.id } ?: return
    try {
        val newer = backend.syncMessages(chatId, newestId)
        if (newer.isNotEmpty()) mergeData(newer)
    } catch (error: Throwable) {
        BloomLog.e(MESSAGES_TAG, "newer messages failed", error)
    }
}

internal fun MessagesState.loadPreview() {
    scope.launch {
        try {
            val preview = backend.loadMessages(chatId, 0, MessagesState.SOURCE_AUTO)
            if (preview.isNotEmpty()) replaceData(preview)
        } catch (error: Throwable) {
            BloomLog.e(MESSAGES_TAG, "preview messages failed", error)
        }
    }
}

internal fun MessagesState.sync() {
    if (chatId <= 0 || isLoading || isLoadingOlder || isSyncing) return
    scope.launch {
        isSyncing = true
        try {
            val newestId = messages.filter { it.id > 0 }.maxOfOrNull { it.id } ?: return@launch
            val newer = backend.syncMessages(chatId, newestId)
            if (newer.isNotEmpty()) {
                mergeData(newer)
                markIncomingAsSeen()
            }
            val newestUnseen = newer
                .filter { it.id > 0 && it.authorId != currentUserId && it.seenAt == null }
                .maxByOrNull { it.id }
            if (newestUnseen != null) onMessageSent?.invoke(chatId, newestUnseen)
        } catch (error: Throwable) {
            BloomLog.e(MESSAGES_TAG, "sync failed", error)
        } finally {
            isSyncing = false
        }
    }
}

internal fun MessagesState.loadOlder() {
    if (!hasMore || isLoadingOlder) return
    val oldestId = messages.firstOrNull { it.id > 0 }?.id ?: return
    scope.launch {
        isLoadingOlder = true
        try {
            val older = backend.loadMessages(chatId, oldestId, MessagesState.SOURCE_AUTO)
            val known = messages.mapTo(hashSetOf()) { it.id }
            val fresh = older
                .filter { it.id > 0 && it.id !in known }
                .sortedBy { it.date }
            if (fresh.isEmpty()) {
                hasMore = false
            } else {
                hasMore = older.size >= MessagesState.PAGE_SIZE
                prependItems(
                    fresh.takeLast(MessagesState.PAGE_SIZE).map {
                        MessageItem.fromSdk(it, currentUserId)
                    },
                )
                markIncomingAsSeen()
            }
        } catch (error: Throwable) {
            BloomLog.e(MESSAGES_TAG, "older messages failed", error)
        } finally {
            isLoadingOlder = false
        }
    }
}

internal fun MessagesState.restoreSeenState() {
    lastSeenId = messages
        .filter { it.me && it.id > 0 && it.seenAt != null }
        .maxOfOrNull { it.id }
        ?: 0
}

internal fun MessagesState.noteSeen(message: DecryptedMessageWithReply) {
    val seen = message.seenAt ?: return
    if (message.id > 0) lastSeenId = maxOf(lastSeenId, message.id)
}

internal fun MessagesState.markIncomingAsSeen() {
    if (chatId <= 0) return
    val lastIncomingId = messages
        .lastOrNull { !it.me && !it.isTyping && it.id > 0 }
        ?.id
        ?: return
    if (sentSeenIds.contains(lastIncomingId)) return
    pendingSeenIds.clear()
    pendingSeenIds += lastIncomingId
    scheduleSeenFlush()
}

internal fun MessagesState.applySeen(event: MessageSeenEvent) {
    if (event.chatId != chatId || event.lastReadMessageId <= lastSeenId) return
    lastSeenId = event.lastReadMessageId
    val seenAt = event.seenAt ?: Instant.now()
    var changed = false
    val updated = messages.map { item ->
        if (item.me && item.id > 0 && item.id <= lastSeenId && item.seenAt == null) {
            changed = true
            item.copy(seenAt = seenAt)
        } else {
            item
        }
    }
    if (changed) {
        messages = updated
        rebuildRows()
    }
}

internal fun MessagesState.scheduleSeenFlush() {
    seenFlushJob?.cancel()
    seenFlushJob = scope.launch {
        delay(MessagesState.SEEN_DEBOUNCE_MS)
        flushSeen()
    }
}

internal suspend fun MessagesState.flushSeen() {
    val ids = pendingSeenIds.sorted()
    if (ids.isEmpty()) return
    pendingSeenIds.clear()
    sentSeenIds += ids
    try {
        backend.markMessagesSeen(chatId, ids)
    } catch (error: Throwable) {
        pendingSeenIds += ids
        sentSeenIds -= ids.toSet()
        BloomLog.e(MESSAGES_TAG, "mark seen failed", error)
    }
}

