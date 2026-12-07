package pw.ephmrl.bloom.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val messageTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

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
        androidx.compose.runtime.snapshotFlow {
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
                    painter = painterResource(R.drawable.ic_arrow_up),
                    contentDescription = stringResource(R.string.chat_scroll_to_bottom),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(180f),
                )
            }
        }
    }
}

private suspend fun snapshotFlowOf(listState: LazyListState): kotlinx.coroutines.flow.Flow<Pair<Int, Int>> =
    androidx.compose.runtime.snapshotFlow {
        val info = listState.layoutInfo
        (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
    }

@Composable
private fun DayPill(date: LocalDate) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = dayTitle(date),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun dayTitle(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.chat_day_today)
        today.minusDays(1) -> stringResource(R.string.chat_day_yesterday)
        else -> remember(date) {
            date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubbleRow(
    state: MessagesState,
    item: MessageItem,
    isGroupStart: Boolean,
    isGroupEnd: Boolean,
    onOpenThread: (Int) -> Unit,
    onReply: (MessageItem) -> Unit,
) {
    if (item.isTyping) {
        TypingRow()
        return
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember(item.renderId) { mutableStateOf(false) }
    val showStatus = state.showsStatus(item)
    val status = state.status(item)
    val threadCount = if (item.threadRootId == null) state.replyCount(item) else 0
    val contentColor = if (item.me) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (isGroupStart) 8.dp else 2.dp),
        horizontalArrangement = if (item.me) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            horizontalAlignment = if (item.me) Alignment.End else Alignment.Start,
        ) {
            if (item.replyPreview != null || item.replyToId != null) {
                QuoteBlock(item = item, onClick = { onOpenThread(item.threadId) })
                Spacer(Modifier.height(4.dp))
            }

            Box {
                Surface(
                    shape = bubbleShape(me = item.me, isGroupEnd = isGroupEnd),
                    color = if (item.me) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = contentColor,
                    modifier = Modifier.combinedClickable(
                        onClick = {},
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        },
                    ),
                ) {
                    if (item.isOnlyEmojis) {
                        EmojiContent(
                            item = item,
                            showStatus = showStatus,
                            status = status,
                        )
                    } else {
                        TextContent(
                            item = item,
                            showStatus = showStatus,
                            status = status,
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chat_reply)) },
                        onClick = {
                            menuOpen = false
                            onReply(item)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chat_copy)) },
                        onClick = {
                            menuOpen = false
                            copyMessage(context, item.content)
                        },
                    )
                }
            }

            if (threadCount > 0) {
                ThreadBadge(
                    count = threadCount,
                    onClick = { onOpenThread(item.threadId) },
                )
            }
        }
    }
}

@Composable
private fun TextContent(
    item: MessageItem,
    showStatus: Boolean,
    status: MessageStatus,
) {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = item.content,
            style = MaterialTheme.typography.bodyLarge,
            color = androidx.compose.material3.LocalContentColor.current,
        )
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.align(Alignment.End),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = messageTimeFormatter.format(item.sentAt),
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.7f),
            )
            if (showStatus) {
                StatusIcon(status = status)
            }
        }
    }
}

@Composable
private fun EmojiContent(
    item: MessageItem,
    showStatus: Boolean,
    status: MessageStatus,
) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = item.content,
            fontSize = item.emojiSizeSp.sp,
            lineHeight = (item.emojiSizeSp * 1.1f).sp,
            color = androidx.compose.material3.LocalContentColor.current,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = messageTimeFormatter.format(item.sentAt),
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.7f),
            )
            if (showStatus) {
                StatusIcon(status = status)
            }
        }
    }
}

@Composable
private fun StatusIcon(status: MessageStatus) {
    val tint = androidx.compose.material3.LocalContentColor.current
    when (status) {
        MessageStatus.Sending -> CircularProgressIndicator(
            modifier = Modifier.size(12.dp),
            strokeWidth = 1.5.dp,
            color = tint,
        )

        MessageStatus.Sent -> Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = stringResource(R.string.chats_sent),
            modifier = Modifier.size(14.dp),
            tint = tint,
        )

        MessageStatus.Read -> Icon(
            painter = painterResource(R.drawable.ic_done_all),
            contentDescription = stringResource(R.string.chats_read),
            modifier = Modifier.size(16.dp),
            tint = tint,
        )
    }
}

@Composable
private fun QuoteBlock(item: MessageItem, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .widthIn(max = 300.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = item.replyPreview
                    ?: stringResource(R.string.chat_reply_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThreadBadge(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_chat),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = if (count == 1) {
                stringResource(R.string.chat_thread_one_reply)
            } else {
                stringResource(R.string.chat_thread_replies, count)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun TypingRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            TypingDots(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
        }
    }
}

@Composable
private fun TypingDots(modifier: Modifier = Modifier) {
    val reduceMotion = pw.ephmrl.bloom.ui.components.rememberReducedMotion()
    val progress = if (reduceMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "chatTyping").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "chatTypingProgress",
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val alpha = if (progress == null) {
                0.7f
            } else {
                val phase = (progress.value + index * 0.2f) % 1f
                0.3f + 0.7f * (1f - abs(phase * 2f - 1f))
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)),
            )
        }
    }
}

@Composable
private fun ChatSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(6) { index ->
            val me = index % 2 == 0
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (me) Arrangement.End else Arrangement.Start,
            ) {
                Box(
                    modifier = Modifier
                        .width((140 + (index % 3) * 40).dp)
                        .height(if (index % 2 == 0) 48.dp else 64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                        ),
                )
            }
        }
    }
}

@Composable
private fun ChatEmptyState(
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(88.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chat),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = stringResource(
                if (onRetry != null) R.string.chat_load_failed else R.string.chat_empty_title,
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(
                if (onRetry != null) {
                    R.string.chat_load_failed_description
                } else {
                    R.string.chat_empty_description
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onRetry) {
                Text(stringResource(R.string.chat_retry))
            }
        }
    }
}

@Composable
private fun ThreadEmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.chat_thread_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun bubbleShape(me: Boolean, isGroupEnd: Boolean): RoundedCornerShape {
    val tail = if (isGroupEnd) 6.dp else 20.dp
    return if (me) {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 20.dp,
            bottomEnd = tail,
        )
    } else {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = tail,
            bottomEnd = 20.dp,
        )
    }
}

private fun copyMessage(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Bloom message", text))
    Toast.makeText(context, R.string.chat_copied, Toast.LENGTH_SHORT).show()
}
