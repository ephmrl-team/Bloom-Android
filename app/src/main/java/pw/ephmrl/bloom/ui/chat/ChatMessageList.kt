package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.R

@Composable
fun ChatMessageList(
    state: MessagesState,
    rows: List<ChatRow>,
    listState: LazyListState,
    onOpenThread: (Int) -> Unit,
    onReply: (MessageItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    isThread: Boolean = false,
) {
    if (rows.isEmpty()) {
        when {
            isThread -> ThreadEmptyState(modifier = modifier)
            !state.hasLoadedOnce -> ChatSkeleton(modifier = modifier)
            state.loadFailed -> ChatEmptyState(onRetry = onRetry, modifier = modifier)
            else -> ChatEmptyState(modifier = modifier)
        }
        return
    }

    val displayRows = remember(rows) { rows.asReversed() }
    val scope = rememberCoroutineScope()
    val atBottom by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 8
        }
    }
    val newestKey = if (isThread) rows.lastOrNull()?.key else state.newestRenderId

    LaunchedEffect(newestKey) {
        if (atBottom) listState.animateScrollToItem(0)
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 8
        }
            .distinctUntilChanged()
            .collect(state::updateListAtBottom)
    }

    LaunchedEffect(state.scrollToBottomRequest) {
        if (state.scrollToBottomRequest > 0) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(listState, isThread) {
        snapshotFlowOf(listState)
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (!isThread && total > 0 && lastVisible >= total - 4) {
                    state.loadOlder()
                }
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            reverseLayout = true,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(displayRows, key = { it.key }) { row ->
                when (row) {
                    is ChatRow.Day -> DayPill(date = row.date)
                    is ChatRow.Message -> ChatBubbleRow(
                        state = state,
                        item = row.item,
                        isGroupStart = row.isGroupStart,
                        isGroupEnd = row.isGroupEnd,
                        onOpenThread = onOpenThread,
                        onReply = onReply,
                    )
                }
            }

            if (state.isLoadingOlder) {
                item(key = "loading-older") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                }
            }
        }

        if (!isThread && !atBottom) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ios_chevron_right),
                    contentDescription = stringResource(R.string.chat_scroll_to_bottom),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(180f),
                )
            }
        }
    }
}

private suspend fun snapshotFlowOf(listState: LazyListState): Flow<Pair<Int, Int>> =
    snapshotFlow {
        val info = listState.layoutInfo
        (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
    }
