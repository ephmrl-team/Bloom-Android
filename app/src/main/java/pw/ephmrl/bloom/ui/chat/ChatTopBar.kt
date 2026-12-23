package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.ui.components.BloomAvatar
import pw.ephmrl.bloom.ui.components.ChatPresenceText
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GlassScope.ChatTopBar(
    chat: ChatResponse,
    name: String,
    avatarId: String,
    isTyping: Boolean,
    peerIsTyping: Boolean,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = BloomThemeTokens.glass
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        TopAppBar(
            modifier = Modifier
                .fillMaxWidth()
                .glass(
                    cornerRadius = 32.dp,
                    tint = glass.containerTint(MaterialTheme.colorScheme.surfaceContainer),
                ),
            title = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = chat.recipient != null, onClick = onOpenProfile),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BloomAvatar(id = avatarId, name = name, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        ChatPresenceText(
                            isOnline = chat.online,
                            isTyping = isTyping || peerIsTyping,
                            lastSeenAt = chat.lastSeenAt,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_left),
                        contentDescription = stringResource(R.string.chat_back),
                    )
                }
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
        )
    }
}
