package pw.ephmrl.bloom.ui.chatlist

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.ui.components.BloomAvatar
import pw.ephmrl.bloom.ui.components.rememberReducedMotion
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    .withZone(ZoneId.systemDefault())

private enum class ChatReceipt {
    Sent,
    Read,
}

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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BloomAvatar(
            id = chat.recipient?.id ?: chat.id.toString(),
            name = recipientName,
            modifier = Modifier.padding(vertical = 12.dp),
            size = 56.dp,
        )

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = recipientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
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

            Row(verticalAlignment = Alignment.Top) {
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
                } else if (chat.unreadCount > 0) {
                    Spacer(Modifier.width(8.dp))
                    UnreadBadge(count = chat.unreadCount)
                }
            }
        }
    }
}

@Composable
private fun TypingIndicator() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.chats_typing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TypingDots()
    }
}

@Composable
private fun TypingDots() {
    val reduceMotion = rememberReducedMotion()
    val progress = if (reduceMotion) {
        null
    } else {
        rememberInfiniteTransition(label = "chatListTyping").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "chatListTypingProgress",
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { index ->
            val alpha = if (progress == null) {
                0.7f
            } else {
                val phase = (progress.value + index * 0.2f) % 1f
                0.3f + 0.7f * (1f - abs(phase * 2f - 1f))
            }
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)),
            )
        }
    }
}

@Composable
private fun ReceiptIcon(receipt: ChatReceipt) {
    Icon(
        painter = painterResource(
            if (receipt == ChatReceipt.Read) R.drawable.ic_done_all else R.drawable.ic_check,
        ),
        contentDescription = stringResource(
            if (receipt == ChatReceipt.Read) R.string.chats_read else R.string.chats_sent,
        ),
        modifier = Modifier.size(18.dp),
        tint = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun UnreadBadge(count: Int) {
    val description = stringResource(R.string.chats_unread, count)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 6.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = count.toString(),
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

private fun chatReceipt(chat: ChatResponse, currentUserId: String): ChatReceipt? {
    val lastMessage = chat.lastMessage ?: return null
    val authorId = currentUserId.ifBlank { chat.me?.id ?: "" }
    if (lastMessage.authorId != authorId) return null
    return if (lastMessage.seen == null) ChatReceipt.Sent else ChatReceipt.Read
}

private fun formatTime(timestamp: Long?): String {
    timestamp ?: return ""
    return timeFormatter.format(Instant.ofEpochMilli(timestamp))
}
