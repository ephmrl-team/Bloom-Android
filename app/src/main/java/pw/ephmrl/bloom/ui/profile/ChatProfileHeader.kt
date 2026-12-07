package pw.ephmrl.bloom.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.ui.components.BloomAvatar
import pw.ephmrl.bloom.ui.components.ChatPresenceText
import java.time.Instant

@Composable
internal fun ChatProfileHeader(
    user: User,
    isOnline: Boolean,
    isTyping: Boolean,
    lastSeenAt: Instant?,
    showPresence: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val fallback = stringResource(R.string.main_unknown_user)
    val name = profileDisplayName(user, fallback)
    val username = profileUsername(user)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BloomAvatar(
            id = user.id,
            name = name,
            size = 128.dp,
            fontSize = 46.sp,
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = name,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (username != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.profile_username, username),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (showPresence) {
            Spacer(Modifier.height(6.dp))

            ChatPresenceText(
                isOnline = isOnline,
                isTyping = isTyping,
                lastSeenAt = lastSeenAt,
            )
        }
    }
}
