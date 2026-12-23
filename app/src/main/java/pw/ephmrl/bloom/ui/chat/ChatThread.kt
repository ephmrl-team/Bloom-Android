package pw.ephmrl.bloom.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
    state: MessagesState,
    rootId: Int,
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    val threadMessages = remember(state.messages, rootId, state.peerIsTyping) {
        state.messages.filter { item ->
            item.id == rootId ||
                item.threadRootId == rootId ||
                (item.isTyping && state.peerIsTyping)
        }
    }
    val rows = remember(threadMessages) { ChatGrouping.rows(threadMessages) }

    LaunchedEffect(rootId) { state.loadThread(rootId) }
    LaunchedEffect(state.replyTarget) {
        if (state.replyTarget != null) {
            runCatching { focusRequester.requestFocus() }
            runCatching { listState.animateScrollToItem(0) }
        }
    }

    BackHandler(onBack = onClose)

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.chat_thread_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ios_chevron_left),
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
                    chatId = rootId,
                    focusRequester = focusRequester,
                    onSend = { text ->
                        state.send(text)
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onTypingStart = state::startTyping,
                    onTypingStop = state::stopTyping,
                )
            }
        },
    ) { padding ->
        ChatMessageList(
            state = state,
            rows = rows,
            listState = listState,
            onOpenThread = state::openThread,
            onReply = state::beginReply,
            onRetry = { state.loadThread(rootId) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            isThread = true,
        )
    }
}
