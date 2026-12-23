package pw.ephmrl.bloom.ui.chatlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.ui.components.TypingDots
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    .withZone(ZoneId.systemDefault())

internal enum class ChatReceipt {
    Sent,
    Read,
}

@Composable
internal fun TypingIndicator() {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.chats_typing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TypingDots(dotSize = 6.dp)
    }
}

@Composable
internal fun ReceiptIcon(receipt: ChatReceipt) {
    Icon(
        painter = painterResource(
            if (receipt == ChatReceipt.Read) R.drawable.ic_ios_checkmark else R.drawable.ic_ios_checkmark,
        ),
        contentDescription = stringResource(
            if (receipt == ChatReceipt.Read) R.string.chats_read else R.string.chats_sent,
        ),
        modifier = Modifier.size(18.dp),
        tint = MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun UnreadBadge(count: Int) {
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

internal fun chatReceipt(chat: ChatResponse, currentUserId: String): ChatReceipt? {
    val lastMessage = chat.lastMessage ?: return null
    val authorId = currentUserId.ifBlank { chat.me?.id ?: "" }
    if (lastMessage.authorId != authorId) return null
    return if (lastMessage.seen == null) ChatReceipt.Sent else ChatReceipt.Read
}

internal fun formatTime(timestamp: Long?): String {
    timestamp ?: return ""
    return timeFormatter.format(Instant.ofEpochMilli(timestamp))
}
