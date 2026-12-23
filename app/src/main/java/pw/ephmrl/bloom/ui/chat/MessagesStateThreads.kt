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

internal fun MessagesState.loadThread(messageId: Int, count: Int = MessagesState.THREAD_PAGE_SIZE) {
    if (chatId <= 0 || messageId <= 0) return
    scope.launch {
        try {
            val thread = backend.loadThreadMessages(
                chatId = chatId,
                messageId = messageId,
                count = count,
            )
            if (thread.isNotEmpty()) {
                mergeData(thread)
                markIncomingAsSeen()
                val resolved = threadRoot(messageId)
                if (threadRootId != null && resolved != threadRootId) {
                    threadRootId = resolved
                }
            }
        } catch (error: Throwable) {
            BloomLog.e(MESSAGES_TAG, "thread load failed", error)
        }
    }
}

internal fun MessagesState.openThread(messageId: Int) {
    if (messageId <= 0) return
    val root = threadRoot(messageId)
    threadRootId = root
    loadThread(messageId)
}

internal fun MessagesState.closeThread() {
    threadRootId = null
    replyTarget = null
}

internal fun MessagesState.beginReply(item: MessageItem) {
    replyTarget = item
}

internal fun MessagesState.cancelReply() {
    replyTarget = null
}

internal fun MessagesState.threadRoot(forId: Int): Int {
    var current = forId
    val seen = hashSetOf<Int>()
    while (seen.add(current)) {
        val item = messages.firstOrNull { it.id == current } ?: return current
        val parent = item.replyToId
        if (parent == null || parent == current) {
            return item.threadRootId ?: current
        }
        if (messages.none { it.id == parent }) {
            return item.threadRootId ?: parent
        }
        current = parent
    }
    return current
}

internal fun MessagesState.resolvedThreadRoots(): List<MessageItem>? {
    if (messages.none { it.id > 0 && it.replyToId != null }) return null
    val byId = messages.filter { it.id > 0 }.associateBy { it.id }.toMutableMap()
    val roots = mutableMapOf<Int, Int>()
    var changed = false
    val items = messages.toMutableList()
    for (index in items.indices) {
        if (resolveRoot(index, items, byId, roots)) changed = true
    }
    return if (changed) items else null
}

internal fun MessagesState.resolveRoot(
    index: Int,
    items: MutableList<MessageItem>,
    byId: MutableMap<Int, MessageItem>,
    roots: MutableMap<Int, Int>,
): Boolean {
    val item = items[index]
    if (item.id <= 0) return false
    val parentId = item.replyToId ?: return false
    if (parentId == item.id) return false
    val rootId = item.threadRootId
    if (rootId != null && byId[rootId]?.threadRootId == null) return false
    val root = resolveThreadRoot(item.id, byId, roots, hashSetOf()) ?: return false
    if (root == item.id) return false
    items[index] = item.withThreadRootId(root)
    byId[item.id] = items[index]
    return true
}

internal fun MessagesState.resolveThreadRoot(
    id: Int,
    byId: Map<Int, MessageItem>,
    roots: MutableMap<Int, Int>,
    path: MutableSet<Int>,
): Int? {
    roots[id]?.let { return it }
    val item = byId[id] ?: return null
    val parentId = item.replyToId
    if (parentId == null || parentId == id || !path.add(id)) {
        val root = item.threadRootId ?: id
        roots[id] = root
        return root
    }
    if (byId[parentId] != null) {
        val root = resolveThreadRoot(parentId, byId, roots, path) ?: return null
        roots[id] = root
        return root
    }
    val root = item.threadRootId ?: parentId
    roots[id] = root
    return root
}

internal fun MessagesState.appendItem(item: MessageItem) {
    val list = messages.toMutableList()
    if (!item.isTyping) {
        val typingIndex = list.indexOfFirst { it.isTyping }
        if (typingIndex >= 0) list.add(typingIndex, item) else list.add(item)
    } else {
        list.add(item)
    }
    messages = list
    rebuildRows()
}

internal fun MessagesState.prependItems(items: List<MessageItem>) {
    if (items.isEmpty()) return
    messages = items + messages
    rebuildRows()
}

internal fun MessagesState.removeItem(index: Int) {
    if (index !in messages.indices) return
    messages = messages.toMutableList().also { it.removeAt(index) }
    rebuildRows()
}

