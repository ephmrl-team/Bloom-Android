package pw.ephmrl.bloom.ui.chatlist

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.sdk.BloomChatsListener
import pw.ephmrl.bloom.sdk.BloomApi
import pw.ephmrl.bloom.sdk.BloomMessagesListener
import pw.ephmrl.bloom.sdk.BloomMessagesSeenListener
import pw.ephmrl.bloom.sdk.BloomTypingListener
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.MessageSeenEvent
import pw.ephmrl.bloom.sdk.model.RawChat
import pw.ephmrl.bloom.sdk.model.TypingUpdateEvent
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.ui.chat.MessagesState
import pw.ephmrl.bloom.ui.chat.applySeen
import pw.ephmrl.bloom.ui.chat.receive
import pw.ephmrl.bloom.ui.chat.setPeerTyping
import java.time.Instant

class ChatsState {
    var chats by mutableStateOf<List<ChatResponse>>(emptyList())
        private set

    var hasLoaded by mutableStateOf(false)
        private set

    var hasError by mutableStateOf(false)
        private set

    var typingChatIds by mutableStateOf<Set<Int>>(emptySet())
        private set

    private val handler = Handler(Looper.getMainLooper())
    private val typingExpiry = mutableMapOf<Int, Runnable>()
    private var activeMessages: MessagesState? = null
    private val pendingChats = mutableMapOf<Int, ChatResponse>()
    private var nextPendingChatId = -1

    private val chatOrder = compareByDescending<ChatResponse> {
        it.lastMessage?.date ?: it.createdAt ?: Instant.EPOCH
    }.thenByDescending { it.id }

    fun attachMessages(state: MessagesState) {
        activeMessages = state
    }

    fun detachMessages(state: MessagesState) {
        if (activeMessages === state) activeMessages = null
    }

    fun applyChats(chats: List<ChatResponse>) {
        val previous = this.chats.associateBy { it.id }
        val merged = chats.distinctBy { it.id }.map { chat ->
            val old = previous[chat.id]
            chat.copy(
                rawChat = chat.rawChat.copy(
                    members = chat.rawChat.members ?: old?.rawChat?.members,
                    handshake = chat.rawChat.handshake ?: old?.rawChat?.handshake,
                    title = chat.rawChat.title ?: old?.rawChat?.title,
                    createdAt = chat.rawChat.createdAt ?: old?.rawChat?.createdAt,
                    online = chat.rawChat.online ?: old?.rawChat?.online,
                    lastSeenAt = chat.rawChat.lastSeenAt ?: old?.rawChat?.lastSeenAt,
                ),
                me = chat.me ?: old?.me,
                recipient = chat.recipient ?: old?.recipient,
                lastMessage = chat.lastMessage ?: old?.lastMessage,
                lastReadMessage = chat.lastReadMessage ?: old?.lastReadMessage,
                lastReadMessageId = chat.lastReadMessageId ?: old?.lastReadMessageId,
            )
        }
        this.chats = merged.sortedWith(chatOrder)
        hasLoaded = true
        hasError = false
    }

    fun findPendingChat(userId: String): ChatResponse? =
        pendingChats.values.firstOrNull { it.recipient?.id == userId }

    fun createPendingChat(recipient: User, me: User?): ChatResponse {
        findPendingChat(recipient.id)?.let { return it }

        val tempId = nextPendingChatId
        nextPendingChatId -= 1
        val chat = ChatResponse(
            rawChat = RawChat(
                id = tempId,
                members = listOf(recipient),
                type = "direct",
                createdAt = Instant.now(),
            ),
            me = me,
            recipient = recipient,
        )
        pendingChats[tempId] = chat
        return chat
    }

    fun promotePendingChat(oldId: Int, created: ChatResponse) {
        pendingChats.remove(oldId)
        val index = chats.indexOfFirst { it.id == created.id }
        val updated = if (index >= 0) {
            chats.toMutableList().also { it[index] = created }
        } else {
            listOf(created) + chats
        }
        chats = updated.sortedWith(chatOrder)
        hasLoaded = true
        hasError = false
    }

    fun fail() {
        hasLoaded = true
        hasError = true
    }

    fun applyMessage(message: DecryptedMessageWithReply) {
        val chatId = message.chatId ?: return
        activeMessages?.takeIf { it.chatId == chatId }?.receive(message)
        val index = chats.indexOfFirst { it.id == chatId }
        if (index == -1) return

        val updated = chats[index].copy(lastMessage = message)
        chats = buildList {
            add(updated)
            chats.forEachIndexed { chatIndex, chat ->
                if (chatIndex != index) add(chat)
            }
        }
    }

    fun applySeen(event: MessageSeenEvent) {
        activeMessages?.takeIf { it.chatId == event.chatId }?.applySeen(event)
    }

    fun applyTyping(event: TypingUpdateEvent) {
        if (event.chatId <= 0) return

        activeMessages?.takeIf { it.chatId == event.chatId }?.setPeerTyping(event.isTyping)
        clearTyping(event.chatId)
        if (!event.isTyping) return

        typingChatIds = typingChatIds + event.chatId
        val expiry = Runnable {
            typingChatIds = typingChatIds - event.chatId
            typingExpiry.remove(event.chatId)
        }
        typingExpiry[event.chatId] = expiry
        handler.postDelayed(expiry, 5000)
    }

    fun clearTyping() {
        typingExpiry.values.forEach(handler::removeCallbacks)
        typingExpiry.clear()
        typingChatIds = emptySet()
        activeMessages?.setPeerTyping(false)
    }

    fun dispose() {
        clearTyping()
        pendingChats.clear()
        activeMessages = null
    }

    private fun clearTyping(chatId: Int) {
        typingExpiry.remove(chatId)?.let(handler::removeCallbacks)
        typingChatIds = typingChatIds - chatId
    }
}

@Composable
fun rememberChatsState(client: BloomApi?): ChatsState {
    val state = remember(client) { ChatsState() }
    val scope = rememberCoroutineScope()

    DisposableEffect(client, state) {
        if (client == null) {
            state.fail()
            return@DisposableEffect onDispose { state.dispose() }
        }

        val chatsListener = BloomChatsListener { state.applyChats(it) }
        val messagesListener = BloomMessagesListener { state.applyMessage(it) }
        val messagesSeenListener = BloomMessagesSeenListener { state.applySeen(it) }
        val typingListener = BloomTypingListener { state.applyTyping(it) }

        client.registerChatsListener(chatsListener)
        client.registerMessagesListener(messagesListener)
        client.registerMessagesSeenListener(messagesSeenListener)
        client.registerTypingListener(typingListener)
        client.startChatsSync()

        val job = scope.launch {
            try {
                state.applyChats(client.getChats())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.fail()
            }
        }

        onDispose {
            job.cancel()
            client.registerChatsListener(null)
            client.registerMessagesListener(null)
            client.registerMessagesSeenListener(null)
            client.registerTypingListener(null)
            client.stopChatsSync()
            state.dispose()
        }
    }

    return state
}
