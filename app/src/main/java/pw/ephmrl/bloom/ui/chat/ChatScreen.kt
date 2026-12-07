package pw.ephmrl.bloom.ui.chat

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.ui.chatlist.ChatsState
import pw.ephmrl.bloom.ui.components.BloomAvatar
import pw.ephmrl.bloom.ui.components.ChatPresenceText
import pw.ephmrl.bloom.ui.profile.ChatProfileScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chat: ChatResponse,
    currentUserId: String,
    chatsState: ChatsState,
    isConnected: Boolean,
    isOnline: Boolean,
    isTyping: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val client = BloomSdk.client
    if (client == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.auth_sdk_unavailable),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val focusRequester = remember { FocusRequester() }
    val mainListState = rememberLazyListState()
    val state = remember(client, chat.id) {
        MessagesState(
            initialChatId = chat.id,
            initialChat = chat,
            backend = client,
            currentUserId = currentUserId,
            pendingRecipient = if (chat.id < 0) chat.recipient else null,
            onChatCreated = { oldId, created ->
                chatsState.promotePendingChat(oldId, created)
            },
            onMessageSent = { _, message -> chatsState.applyMessage(message) },
        )
    }
    var showProfile by rememberSaveable(chat.id) { mutableStateOf(false) }

    val name = chat.title
        ?: chat.recipient?.displayName
        ?: chat.recipient?.username
        ?: stringResource(R.string.chat_title_fallback)
    val avatarId = chat.recipient?.id ?: chat.id.toString()

    LaunchedEffect(chat) { state.updateChat(chat) }
    LaunchedEffect(isTyping) { state.setPeerTyping(isTyping) }
    LaunchedEffect(isConnected) {
        if (isConnected) {
            state.sync()
            state.retryUnsentMessages()
        }
    }
    LaunchedEffect(isOnline) {
        if (isOnline) {
            state.sync()
            if (state.hasMore) state.loadOlder()
            state.retryUnsentMessages()
        }
    }
    LaunchedEffect(state.replyTarget) {
        if (state.replyTarget != null) {
            runCatching { focusRequester.requestFocus() }
            runCatching { mainListState.animateScrollToItem(0) }
        }
    }
    LaunchedEffect(state) { state.load() }

    LaunchedEffect(client, state.chatId) {
        val activeChatId = state.chatId
        if (activeChatId <= 0) return@LaunchedEffect
        runCatching { client.openChat(activeChatId) }
        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable) {
                runCatching { client.closeChat(activeChatId) }
            }
        }
    }

    DisposableEffect(client, state) {
        chatsState.attachMessages(state)
        onDispose {
            chatsState.detachMessages(state)
            state.dispose()
        }
    }

    DisposableEffect(activity, client, state, state.chatId) {
        if (activity == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val activeChatId = state.chatId
                    if (activeChatId > 0) {
                        scope.launch { runCatching { client.openChat(activeChatId) } }
                    }
                    state.sync()
                    state.retryUnsentMessages()
                }

                Lifecycle.Event.ON_PAUSE -> {
                    val activeChatId = state.chatId
                    if (activeChatId > 0) {
                        scope.launch { runCatching { client.closeChat(activeChatId) } }
                    }
                }

                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = showProfile) {
        showProfile = false
    }

    val threadRoot = state.threadRootId
    if (threadRoot != null) {
        ChatThreadScreen(
            state = state,
            rootId = threadRoot,
            title = name,
            onClose = state::closeThread,
            modifier = modifier,
        )
        return
    }

    if (showProfile) {
        val recipient = chat.recipient
        if (recipient != null) {
            ChatProfileScreen(
                user = recipient,
                isOnline = chat.online,
                isTyping = isTyping || state.peerIsTyping,
                lastSeenAt = chat.lastSeenAt,
                onBack = { showProfile = false },
                modifier = modifier,
            )
            return
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                enabled = chat.recipient != null,
                                onClickLabel = stringResource(R.string.profile_open),
                                onClick = { showProfile = true },
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BloomAvatar(
                            id = avatarId,
                            name = name,
                            size = 40.dp,
                            fontSize = 14.sp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ChatPresenceText(
                                isOnline = chat.online,
                                isTyping = isTyping || state.peerIsTyping,
                                lastSeenAt = chat.lastSeenAt,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.chat_back),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Column(modifier = Modifier.imePadding()) {
                state.replyTarget?.let { target ->
                    ReplyBanner(target = target, onCancel = state::cancelReply)
                }
                ChatFooter(
                    chatId = state.chatId,
                    enabled = !(state.messages.isEmpty() && (state.isLoading || state.loadFailed)),
                    focusRequester = focusRequester,
                    onSend = { text ->
                        state.send(text)
                        scope.launch { mainListState.animateScrollToItem(0) }
                    },
                    onTypingStart = state::startTyping,
                    onTypingStop = state::stopTyping,
                )
            }
        },
    ) { padding ->
        ChatMessageList(
            state = state,
            rows = state.rows,
            listState = mainListState,
            onOpenThread = state::openThread,
            onReply = state::beginReply,
            onRetry = state::load,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }
}

@Composable
internal fun ReplyBanner(target: MessageItem, onCancel: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.chat_replying_to),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = target.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onCancel) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.chat_reply_cancel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun Context.findActivity(): ComponentActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return null
}
