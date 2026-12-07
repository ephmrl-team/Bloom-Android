package pw.ephmrl.bloom.ui.chat

import android.util.Log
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
import pw.ephmrl.bloom.sdk.BloomClient
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.MessageSeenEvent
import pw.ephmrl.bloom.sdk.model.User
import java.time.Instant
import java.util.UUID

enum class MessageStatus {
    Sending,
    Sent,
    Read,
}

/**
 * The Android counterpart of the iOS `MessagesStore`. It owns the message list,
 * loading, sending, receipts, typing and threads for one chat.
 */
class MessagesState(
    initialChatId: Int,
    initialChat: ChatResponse?,
    private val backend: BloomClient,
    private val currentUserId: String,
    private var pendingRecipient: User? = null,
    private val onChatCreated: ((Int, ChatResponse) -> Unit)? = null,
    private val onMessageSent: ((Int, DecryptedMessageWithReply) -> Unit)? = null,
) {
    var chatId by mutableIntStateOf(initialChatId)
        private set

    var chat by mutableStateOf(initialChat)
        private set

    var messages by mutableStateOf<List<MessageItem>>(emptyList())
        private set

    var rows by mutableStateOf<List<ChatRow>>(emptyList())
        private set

    var appearingIds by mutableStateOf<Set<String>>(emptySet())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var isLoadingOlder by mutableStateOf(false)
        private set

    var isSyncing by mutableStateOf(false)
        private set

    var loadFailed by mutableStateOf(false)
        private set

    var hasMore by mutableStateOf(false)
        private set

    var hasLoadedOnce by mutableStateOf(false)
        private set

    var lastSeenId by mutableIntStateOf(0)
        private set

    var peerIsTyping by mutableStateOf(false)
        private set

    var typingRenderId by mutableStateOf<String?>(null)
        private set

    var replyTarget by mutableStateOf<MessageItem?>(null)
        private set

    var threadRootId by mutableStateOf<Int?>(null)
        private set

    var unsentIds by mutableStateOf<Set<Int>>(emptySet())
        private set

    var isListAtBottom by mutableStateOf(true)
        private set

    var scrollToBottomRequest by mutableIntStateOf(0)
        private set

    fun updateListAtBottom(value: Boolean) {
        isListAtBottom = value
    }

    private val pendingSeenIds = linkedSetOf<Int>()
    private val sentSeenIds = linkedSetOf<Int>()
    private var seenFlushJob: Job? = null
    private var typingRemovalJob: Job? = null
    private var nextPendingId = -1
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        if (initialChatId < 0) {
            hasLoadedOnce = true
        }
    }

    val newestRenderId: String?
        get() = messages.lastOrNull()?.renderId

    val lastOwnId: Int?
        get() = messages.lastOrNull { it.me && !it.isTyping }?.id

    val lastReadOwnId: Int?
        get() = messages.lastOrNull {
            it.me && !it.isTyping && (
                it.seenAt != null || (it.id > 0 && it.id <= lastSeenId)
                )
        }?.id

    fun updateChat(value: ChatResponse) {
        chat = value
    }

    fun status(item: MessageItem): MessageStatus = when {
        item.id < 0 -> MessageStatus.Sending
        item.seenAt != null -> MessageStatus.Read
        item.id > 0 && item.id <= lastSeenId -> MessageStatus.Read
        else -> MessageStatus.Sent
    }

    fun showsStatus(item: MessageItem): Boolean =
        item.me && (item.id == lastOwnId || item.id == lastReadOwnId)

    fun replyCount(item: MessageItem): Int {
        val loaded = messages.count { it.threadRootId == item.id && !it.isTyping }
        return maxOf(item.threadReplyCount ?: 0, loaded)
    }

    // ---------------------------------------------------------------- loading

    fun load() {
        if (chatId < 0) {
            // A pending chat has no server-side history yet. Mark the local empty
            // state as loaded so the chat screen shows its empty state instead of
            // a permanent skeleton.
            hasLoadedOnce = true
            isLoading = false
            return
        }
        scope.launch {
            isLoading = true
            loadFailed = false
            hasMore = false

            loadCached()
            hasMore = messages.size >= PAGE_SIZE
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

    private suspend fun loadCached() {
        try {
            val cached = backend.loadMessages(chatId, 0, SOURCE_STORAGE)
            if (cached.isNotEmpty()) replaceData(cached)
        } catch (error: Throwable) {
            Log.e(TAG, "cached messages failed", error)
        }
    }

    private suspend fun loadLatest() {
        try {
            val latest = backend.loadMessages(chatId, 0, SOURCE_AUTO)
            mergeData(latest)
            hasMore = messages.size >= PAGE_SIZE
        } catch (error: Throwable) {
            if (messages.isEmpty()) loadFailed = true
            hasMore = messages.size >= PAGE_SIZE
            Log.e(TAG, "latest messages failed", error)
        }
    }

    private suspend fun loadNewer() {
        val newestId = messages.filter { it.id > 0 }.maxOfOrNull { it.id } ?: return
        try {
            val newer = backend.syncMessages(chatId, newestId)
            if (newer.isNotEmpty()) mergeData(newer)
        } catch (error: Throwable) {
            Log.e(TAG, "newer messages failed", error)
        }
    }

    fun loadPreview() {
        scope.launch {
            try {
                val preview = backend.loadMessages(chatId, 0, SOURCE_AUTO)
                if (preview.isNotEmpty()) replaceData(preview)
            } catch (error: Throwable) {
                Log.e(TAG, "preview messages failed", error)
            }
        }
    }

    fun sync() {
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
                Log.e(TAG, "sync failed", error)
            } finally {
                isSyncing = false
            }
        }
    }

    fun loadOlder() {
        if (!hasMore || isLoadingOlder) return
        val oldestId = messages.firstOrNull { it.id > 0 }?.id ?: return
        scope.launch {
            isLoadingOlder = true
            try {
                val older = backend.loadMessages(chatId, oldestId, SOURCE_AUTO)
                val known = messages.mapTo(hashSetOf()) { it.id }
                val fresh = older
                    .filter { it.id > 0 && it.id !in known }
                    .sortedBy { it.date }
                if (fresh.isEmpty()) {
                    hasMore = false
                } else {
                    hasMore = older.size >= PAGE_SIZE
                    prependItems(
                        fresh.takeLast(PAGE_SIZE).map {
                            MessageItem.fromSdk(it, currentUserId)
                        },
                    )
                    markIncomingAsSeen()
                }
            } catch (error: Throwable) {
                Log.e(TAG, "older messages failed", error)
            } finally {
                isLoadingOlder = false
            }
        }
    }

    private fun restoreSeenState() {
        lastSeenId = messages
            .filter { it.me && it.id > 0 && it.seenAt != null }
            .maxOfOrNull { it.id }
            ?: 0
    }

    // ---------------------------------------------------------------- receive

    fun receive(message: DecryptedMessageWithReply) {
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

    private fun noteSeen(message: DecryptedMessageWithReply) {
        val seen = message.seenAt ?: return
        if (message.id > 0) lastSeenId = maxOf(lastSeenId, message.id)
    }

    // ---------------------------------------------------------------- seen

    fun markIncomingAsSeen() {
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

    fun applySeen(event: MessageSeenEvent) {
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

    private fun scheduleSeenFlush() {
        seenFlushJob?.cancel()
        seenFlushJob = scope.launch {
            delay(SEEN_DEBOUNCE_MS)
            flushSeen()
        }
    }

    private suspend fun flushSeen() {
        val ids = pendingSeenIds.sorted()
        if (ids.isEmpty()) return
        pendingSeenIds.clear()
        sentSeenIds += ids
        try {
            backend.markMessagesSeen(chatId, ids)
        } catch (error: Throwable) {
            pendingSeenIds += ids
            sentSeenIds -= ids.toSet()
            Log.e(TAG, "mark seen failed", error)
        }
    }

    // ---------------------------------------------------------------- send

    fun send(text: String) {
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

    private fun pendingMessage(body: String, id: Int): MessageItem {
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

    private suspend fun deliver(item: MessageItem) {
        try {
            createPendingChatIfNeeded()
        } catch (error: Throwable) {
            finishSendFailure(item, error)
            return
        }
        deliverMessage(item)
    }

    private suspend fun deliverMessage(item: MessageItem) {
        val parentId = item.replyToId ?: -1
        repeat(SEND_ATTEMPTS) { attempt ->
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
                if (attempt + 1 >= SEND_ATTEMPTS) {
                    finishSendFailure(item, error)
                    return
                }
                delay(SEND_RETRY_DELAY_MS * (attempt + 1))
            }
        }
    }

    private suspend fun finishSendFailure(item: MessageItem, error: Throwable) {
        unsentIds = unsentIds + item.id
        Log.e(TAG, "message send failed", error)
        sync()
    }

    fun retryUnsentMessages() {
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

    private fun resolvePending(item: MessageItem, message: DecryptedMessageWithReply) {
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

    private fun mergeEcho(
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

    private suspend fun createPendingChatIfNeeded() {
        if (chatId >= 0) return
        val recipient = pendingRecipient ?: return
        val created = backend.createChat(recipient.id)
        val oldId = chatId
        chatId = created.id
        chat = created
        pendingRecipient = null
        onChatCreated?.invoke(oldId, created)
    }

    // ---------------------------------------------------------------- typing

    fun setPeerTyping(typing: Boolean) {
        if (chatId < 0) return
        if (typing) beginTyping() else endTyping()
    }

    private fun beginTyping() {
        typingRemovalJob?.cancel()
        typingRemovalJob = null
        if (peerIsTyping) return
        peerIsTyping = true
        if (messages.any { it.isTyping }) return
        val item = MessageItem(
            id = TYPING_ITEM_ID,
            content = "",
            me = false,
            isTyping = true,
        )
        typingRenderId = item.renderId
        markAppearing(item.renderId)
        appendItem(item)
    }

    private fun endTyping() {
        if (!peerIsTyping) return
        peerIsTyping = false
        typingRemovalJob?.cancel()
        typingRemovalJob = scope.launch {
            delay(TYPING_REMOVAL_MS)
            removeTypingItem()
        }
    }

    private fun removeTypingItem() {
        typingRemovalJob = null
        if (peerIsTyping) return
        val index = messages.indexOfFirst { it.isTyping }
        if (index < 0) return
        typingRenderId?.let(::clearAppearing)
        typingRenderId = null
        removeItem(index)
    }

    fun startTyping() {
        if (chatId <= 0) return
        scope.launch {
            try {
                backend.startTyping(chatId)
            } catch (error: Throwable) {
                Log.e(TAG, "start typing failed", error)
            }
        }
    }

    fun stopTyping() {
        if (chatId <= 0) return
        scope.launch {
            try {
                backend.stopTyping(chatId)
            } catch (error: Throwable) {
                Log.e(TAG, "stop typing failed", error)
            }
        }
    }

    // ---------------------------------------------------------------- threads

    fun loadThread(messageId: Int, count: Int = THREAD_PAGE_SIZE) {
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
                Log.e(TAG, "thread load failed", error)
            }
        }
    }

    fun openThread(messageId: Int) {
        if (messageId <= 0) return
        val root = threadRoot(messageId)
        threadRootId = root
        loadThread(messageId)
    }

    fun closeThread() {
        threadRootId = null
        replyTarget = null
    }

    fun beginReply(item: MessageItem) {
        replyTarget = item
    }

    fun cancelReply() {
        replyTarget = null
    }

    fun threadRoot(forId: Int): Int {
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

    private fun resolvedThreadRoots(): List<MessageItem>? {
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

    private fun resolveRoot(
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

    private fun resolveThreadRoot(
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

    // ---------------------------------------------------------------- list ops

    private fun appendItem(item: MessageItem) {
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

    private fun prependItems(items: List<MessageItem>) {
        if (items.isEmpty()) return
        messages = items + messages
        rebuildRows()
    }

    private fun removeItem(index: Int) {
        if (index !in messages.indices) return
        messages = messages.toMutableList().also { it.removeAt(index) }
        rebuildRows()
    }

    private fun rebuildRows() {
        val resolved = resolvedThreadRoots()
        if (resolved != null) messages = resolved
        rows = ChatGrouping.rows(messages)
    }

    private fun replaceData(incoming: List<DecryptedMessageWithReply>) {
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

    private fun mergeData(incoming: List<DecryptedMessageWithReply>) {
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

    // ---------------------------------------------------------------- appearance

    fun markAppearing(renderId: String) {
        appearingIds = appearingIds + renderId
    }

    fun clearAppearing(renderId: String) {
        appearingIds = appearingIds - renderId
    }

    fun didShow(renderId: String) {
        appearingIds = appearingIds - renderId
    }

    fun dispose() {
        seenFlushJob?.cancel()
        typingRemovalJob?.cancel()
        scope.cancel()
    }

    private companion object {
        const val TAG = "MessagesState"
        const val PAGE_SIZE = 20
        const val THREAD_PAGE_SIZE = 100
        const val TYPING_ITEM_ID = Int.MIN_VALUE
        const val SEND_ATTEMPTS = 3
        const val SEND_RETRY_DELAY_MS = 400L
        const val SEEN_DEBOUNCE_MS = 300L
        const val TYPING_REMOVAL_MS = 300L
        const val SOURCE_STORAGE = "storage"
        const val SOURCE_AUTO = "auto"
    }
}
