package pw.ephmrl.bloom.ui.chatlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.ChatResponse
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    .withZone(ZoneId.systemDefault())

internal enum class ChatReceipt {
    Sent,
    Read,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TypingIndicator() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LoadingIndicator(modifier = Modifier.size(16.dp))
        Text(
            text = stringResource(R.string.chats_typing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun ReceiptIcon(receipt: ChatReceipt) {
    Icon(
        painter = painterResource(R.drawable.ic_checkmark),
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
    Badge(
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(text = count.toString(), style = MaterialTheme.typography.labelSmall)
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
