package pw.ephmrl.bloom.ui.chatlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.ui.components.BloomAvatar

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChatListRow(
    chat: ChatResponse,
    currentUserId: String,
    isTyping: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val recipientName = chat.recipient?.displayName
        ?: chat.recipient?.username
        ?: stringResource(R.string.chats_unknown)
    val lastMessageText = chat.lastMessage?.content
        ?: stringResource(R.string.chats_no_messages)
    val timeText = formatTime(chat.lastMessage?.timestamp)
    val receipt = chatReceipt(chat, currentUserId)
    val hasUnread = chat.unreadCount > 0
    val scheme = MaterialTheme.colorScheme

    ListItem(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = recipientName,
                    style = if (hasUnread) {
                        MaterialTheme.typography.titleMediumEmphasized
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (timeText.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
        supportingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    if (isTyping) {
                        TypingIndicator()
                    } else {
                        Text(
                            text = lastMessageText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (receipt != null) {
                    Spacer(Modifier.width(8.dp))
                    ReceiptIcon(receipt = receipt)
                } else if (hasUnread) {
                    Spacer(Modifier.width(8.dp))
                    UnreadBadge(count = chat.unreadCount)
                }
            }
        },
        leadingContent = {
            BloomAvatar(
                id = chat.recipient?.id ?: chat.id.toString(),
                name = recipientName,
                size = 56.dp,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
