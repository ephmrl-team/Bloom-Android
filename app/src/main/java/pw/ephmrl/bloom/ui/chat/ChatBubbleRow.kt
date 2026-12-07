package pw.ephmrl.bloom.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatBubbleRow(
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
