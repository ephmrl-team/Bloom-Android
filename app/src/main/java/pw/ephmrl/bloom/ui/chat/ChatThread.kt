package pw.ephmrl.bloom.ui.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.ui.components.BloomGlassScope
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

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
            item.id == rootId || item.threadRootId == rootId || (item.isTyping && state.peerIsTyping)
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

    BloomGlassScope(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { ThreadTopBar(title = title, onClose = onClose) },
            bottomBar = {
                ChatBottomBar(
                    state = state,
                    focusRequester = focusRequester,
                    onSend = { text ->
                        state.send(text)
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                )
            },
        ) { innerPadding ->
            ChatMessageList(
                state = state,
                rows = rows,
                listState = listState,
                onOpenThread = state::openThread,
                onReply = state::beginReply,
                onRetry = { state.loadThread(rootId) },
                modifier = Modifier.fillMaxSize(),
                isThread = true,
                contentPadding = innerPadding,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassScope.ThreadTopBar(
    title: String,
    onClose: () -> Unit,
) {
    val glass = BloomThemeTokens.glass
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        TopAppBar(
            modifier = Modifier
                .fillMaxWidth()
                .glass(
                    cornerRadius = 32.dp,
                    tint = glass.containerTint(MaterialTheme.colorScheme.surfaceContainer),
                ),
            title = {
                Column {
                    Text(
                        text = stringResource(R.string.chat_thread_title),
                        style = MaterialTheme.typography.titleMedium,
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
                        painter = painterResource(R.drawable.ic_chevron_left),
                        contentDescription = stringResource(R.string.chat_back),
                    )
                }
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
        )
    }
}
