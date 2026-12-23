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

enum class MessageStatus {
    Sending,
    Sent,
    Read,
}

class MessagesState(
    initialChatId: Int,
    initialChat: ChatResponse?,
    internal val backend: BloomApi,
    internal val currentUserId: String,
    internal var pendingRecipient: User? = null,
    internal val onChatCreated: ((Int, ChatResponse) -> Unit)? = null,
    internal val onMessageSent: ((Int, DecryptedMessageWithReply) -> Unit)? = null,
) {
    var chatId by mutableIntStateOf(initialChatId)
        internal set

    var chat by mutableStateOf(initialChat)
        internal set

    var messages by mutableStateOf<List<MessageItem>>(emptyList())
        internal set

    var rows by mutableStateOf<List<ChatRow>>(emptyList())
        internal set

    var appearingIds by mutableStateOf<Set<String>>(emptySet())
        internal set

    var isLoading by mutableStateOf(false)
        internal set

    var isLoadingOlder by mutableStateOf(false)
        internal set

    var isSyncing by mutableStateOf(false)
        internal set

    var loadFailed by mutableStateOf(false)
        internal set

    var hasMore by mutableStateOf(false)
        internal set

    var hasLoadedOnce by mutableStateOf(false)
        internal set

    var lastSeenId by mutableIntStateOf(0)
        internal set

    var peerIsTyping by mutableStateOf(false)
        internal set

    var typingRenderId by mutableStateOf<String?>(null)
        internal set

    var replyTarget by mutableStateOf<MessageItem?>(null)
        internal set

    var threadRootId by mutableStateOf<Int?>(null)
        internal set

    var unsentIds by mutableStateOf<Set<Int>>(emptySet())
        internal set

    var isListAtBottom by mutableStateOf(true)
        internal set

    var scrollToBottomRequest by mutableIntStateOf(0)
        internal set

    fun updateListAtBottom(value: Boolean) {
        isListAtBottom = value
    }

    internal val pendingSeenIds = linkedSetOf<Int>()
    internal val sentSeenIds = linkedSetOf<Int>()
    internal var seenFlushJob: Job? = null
    internal var typingRemovalJob: Job? = null
    internal var nextPendingId = -1
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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

    internal companion object {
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
