package pw.ephmrl.bloom.ui.components

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import pw.ephmrl.bloom.R
import java.time.Instant

sealed interface ChatPresence {
    data object Typing : ChatPresence
    data object Online : ChatPresence
    data object Recently : ChatPresence
    data class LastSeen(val lastSeenAt: Instant) : ChatPresence
}

fun chatPresence(
    isOnline: Boolean,
    isTyping: Boolean,
    lastSeenAt: Instant?,
    now: Instant,
): ChatPresence = when {
    isTyping -> ChatPresence.Typing
    isOnline -> ChatPresence.Online
    lastSeenAt == null -> ChatPresence.Recently
    lastSeenAt.isAfter(now.minusSeconds(60)) -> ChatPresence.Recently
    else -> ChatPresence.LastSeen(lastSeenAt)
}

@Composable
fun ChatPresenceText(
    isOnline: Boolean,
    isTyping: Boolean,
    lastSeenAt: Instant?,
    modifier: Modifier = Modifier,
) {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Instant.now()
        }
    }

    val presence = chatPresence(
        isOnline = isOnline,
        isTyping = isTyping,
        lastSeenAt = lastSeenAt,
        now = now,
    )
    val title = when (presence) {
        ChatPresence.Typing -> stringResource(R.string.chat_presence_typing)
        ChatPresence.Online -> stringResource(R.string.chat_presence_online)
        ChatPresence.Recently -> stringResource(R.string.chat_presence_recently)
        is ChatPresence.LastSeen -> stringResource(
            R.string.chat_presence_last_seen,
            relativeLastSeen(presence.lastSeenAt, now),
        )
    }
    val color by animateColorAsState(
        targetValue = if (presence == ChatPresence.Online) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(235),
        label = "chatPresenceColor",
    )
    val reduceMotion = rememberReducedMotion()

    AnimatedContent(
        targetState = title,
        modifier = modifier,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(235)) togetherWith fadeOut(tween(235))
            } else {
                val enter = fadeIn(tween(235)) +
                    slideInVertically(tween(235)) { -it }
                val exit = fadeOut(tween(235)) +
                    slideOutVertically(tween(235)) { it }
                enter togetherWith exit
            }
        },
        label = "chatPresence",
    ) { text ->
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun relativeLastSeen(lastSeenAt: Instant, now: Instant): String =
    DateUtils.getRelativeTimeSpanString(
        lastSeenAt.toEpochMilli(),
        now.toEpochMilli(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
