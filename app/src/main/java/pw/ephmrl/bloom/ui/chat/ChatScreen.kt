package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.ui.components.BloomAvatar
import pw.ephmrl.bloom.ui.components.ChatPresenceText
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chat: ChatResponse,
    isTyping: Boolean,
    onMessageSent: (DecryptedMessageWithReply) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val client = BloomSdk.client
    val scope = rememberCoroutineScope()
    val name = chat.title
        ?: chat.recipient?.displayName
        ?: chat.recipient?.username
        ?: stringResource(R.string.chat_title_fallback)
    val avatarId = chat.recipient?.id ?: chat.id.toString()

    LaunchedEffect(client, chat.id) {
        if (client == null || chat.id <= 0) return@LaunchedEffect

        runCatching { client.openChat(chat.id) }
        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable) {
                runCatching { client.closeChat(chat.id) }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BloomAvatar(
                            id = avatarId,
                            name = name,
                            size = 40.dp,
                            fontSize = 14.sp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ChatPresenceText(
                                isOnline = chat.online,
                                isTyping = isTyping,
                                lastSeenAt = chat.lastSeenAt,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.chat_back),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(modifier = Modifier.weight(1f))

            ChatFooter(
                chatId = chat.id,
                onSend = { text ->
                    client?.let { api ->
                        if (chat.id > 0) {
                            scope.launch {
                                runCatching {
                                    api.sendMessage(
                                        chat.id,
                                        -1,
                                        text,
                                        UUID.randomUUID().toString(),
                                    )
                                }.onSuccess(onMessageSent)
                            }
                        }
                    }
                },
                onTypingStart = {
                    client?.let { api ->
                        if (chat.id > 0) {
                            scope.launch {
                                runCatching { api.startTyping(chat.id) }
                            }
                        }
                    }
                },
                onTypingStop = {
                    client?.let { api ->
                        if (chat.id > 0) {
                            scope.launch {
                                runCatching { api.stopTyping(chat.id) }
                            }
                        }
                    }
                },
            )
        }
    }
}
