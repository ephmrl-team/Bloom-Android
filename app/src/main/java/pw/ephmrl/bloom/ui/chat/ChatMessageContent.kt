package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pw.ephmrl.bloom.R
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val messageTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

@Composable
internal fun TextContent(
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
            color = LocalContentColor.current,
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
                color = LocalContentColor.current.copy(alpha = 0.7f),
            )
            if (showStatus) {
                StatusIcon(status = status)
            }
        }
    }
}

@Composable
internal fun EmojiContent(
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
            color = LocalContentColor.current,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = messageTimeFormatter.format(item.sentAt),
                style = MaterialTheme.typography.labelSmall,
                color = LocalContentColor.current.copy(alpha = 0.7f),
            )
            if (showStatus) {
                StatusIcon(status = status)
            }
        }
    }
}

@Composable
internal fun StatusIcon(status: MessageStatus) {
    val tint = LocalContentColor.current
    when (status) {
        MessageStatus.Sending -> CircularProgressIndicator(
            modifier = Modifier.size(12.dp),
            strokeWidth = 1.5.dp,
            color = tint,
        )

        MessageStatus.Sent -> Icon(
            painter = painterResource(R.drawable.ic_ios_checkmark),
            contentDescription = stringResource(R.string.chats_sent),
            modifier = Modifier.size(14.dp),
            tint = tint,
        )

        MessageStatus.Read -> Icon(
            painter = painterResource(R.drawable.ic_ios_checkmark),
            contentDescription = stringResource(R.string.chats_read),
            modifier = Modifier.size(16.dp),
            tint = tint,
        )
    }
}

@Composable
internal fun QuoteBlock(item: MessageItem, onClick: () -> Unit) {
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
internal fun ThreadBadge(count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_ios_chat_bubbles),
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
            painter = painterResource(R.drawable.ic_ios_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
