package pw.ephmrl.bloom.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.BloomBackgroundErrorListener
import pw.ephmrl.bloom.sdk.BloomConnectionListener
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.ui.chat.ChatScreen
import pw.ephmrl.bloom.ui.chatlist.ChatListScreen
import pw.ephmrl.bloom.ui.chatlist.ChatsState
import pw.ephmrl.bloom.ui.newmessage.NewMessageScreen
import pw.ephmrl.bloom.ui.settings.SettingsDetailScreen
import pw.ephmrl.bloom.ui.settings.SettingsRoute
import pw.ephmrl.bloom.ui.settings.SettingsScreen

private const val TAB_SAVED = 0
private const val TAB_CHATS = 1
private const val TAB_SETTINGS = 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    user: User,
    chatsState: ChatsState,
    onLogout: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_CHATS) }
    var settingsRoute by remember { mutableStateOf<SettingsRoute?>(null) }
    var openChatId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingChat by remember { mutableStateOf<ChatResponse?>(null) }
    var showNewMessage by rememberSaveable { mutableStateOf(false) }
    val client = BloomSdk.client
    val isOnline = rememberIsOnline()
    var isConnected by remember(client) {
        mutableStateOf(client?.isWebSocketConnected() == true)
    }
    var hasError by remember(client) { mutableStateOf(false) }

    DisposableEffect(client) {
        if (client == null) {
            return@DisposableEffect onDispose {}
        }

        val connectionListener = object : BloomConnectionListener {
            override fun onConnected() {
                isConnected = true
                hasError = false
            }

            override fun onDisconnected() {
                isConnected = false
                chatsState.clearTyping()
            }
        }
        val errorListener = BloomBackgroundErrorListener { hasError = true }

        client.registerConnectionListener(connectionListener)
        client.registerBackgroundErrorListener(errorListener)

        onDispose {
            client.registerConnectionListener(null)
            client.registerBackgroundErrorListener(null)
        }
    }

    val headerState = chatHeaderState(
        isOnline = isOnline,
        isConnected = isConnected,
        hasError = hasError || chatsState.hasError,
    )
    val detailRoute = settingsRoute
    val openChat = openChatId?.let { id ->
        chatsState.chats.firstOrNull { it.id == id }
            ?: pendingChat?.takeIf { it.id == id }
    }

    BackHandler(enabled = detailRoute != null && openChat == null && !showNewMessage) {
        settingsRoute = null
    }

    BackHandler(enabled = openChat != null) {
        if (pendingChat?.id == openChatId) pendingChat = null
        openChatId = null
    }

    if (showNewMessage) {
        NewMessageScreen(
            client = client,
            onClose = { showNewMessage = false },
            onUserSelected = { selected ->
                val existing = chatsState.chats.firstOrNull {
                    it.recipient?.id == selected.id
                }
                if (existing != null) {
                    pendingChat = null
                    openChatId = existing.id
                } else {
                    val pending = chatsState.findPendingChat(selected.id)
                        ?: chatsState.createPendingChat(selected, user)
                    pendingChat = pending
                    openChatId = pending.id
                }
                showNewMessage = false
            },
        )
        return
    }

    if (openChat != null) {
        ChatScreen(
            chat = openChat,
            currentUserId = user.id,
            chatsState = chatsState,
            isConnected = isConnected,
            isOnline = isOnline,
            isTyping = openChat.id in chatsState.typingChatIds,
            onBack = {
                if (pendingChat?.id == openChatId) pendingChat = null
                openChatId = null
            },
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            when {
                selectedTab == TAB_CHATS -> CenterAlignedTopAppBar(
                    title = { ChatHeader(state = headerState) },
                    navigationIcon = {
                        FilledTonalIconButton(onClick = { showNewMessage = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_search),
                                contentDescription = stringResource(R.string.new_message_search_people),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )

                selectedTab == TAB_SETTINGS && detailRoute != null -> CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(detailRoute.titleRes),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { settingsRoute = null }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.settings_back),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )

                else -> CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(tabTitle(selectedTab)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                NavigationBarItem(
                    selected = selectedTab == TAB_SAVED,
                    onClick = {
                        selectedTab = TAB_SAVED
                        settingsRoute = null
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_saved),
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(R.string.nav_saved)) },
                )
                NavigationBarItem(
                    selected = selectedTab == TAB_CHATS,
                    onClick = {
                        selectedTab = TAB_CHATS
                        settingsRoute = null
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_chat),
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(R.string.nav_chats)) },
                )
                NavigationBarItem(
                    selected = selectedTab == TAB_SETTINGS,
                    onClick = {
                        selectedTab = TAB_SETTINGS
                        settingsRoute = null
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(R.string.nav_settings)) },
                )
            }
        },
    ) { padding ->
        when {
            selectedTab == TAB_SAVED -> SavedTab(modifier = Modifier.padding(padding))

            selectedTab == TAB_CHATS -> ChatListScreen(
                state = chatsState,
                currentUserId = user.id,
                onChatClick = { openChatId = it.id },
                modifier = Modifier.padding(padding),
            )

            selectedTab == TAB_SETTINGS && detailRoute != null -> SettingsDetailScreen(
                route = detailRoute,
                user = user,
                modifier = Modifier.padding(padding),
            )

            else -> SettingsScreen(
                user = user,
                onNavigate = { settingsRoute = it },
                onLogout = onLogout,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun SavedTab(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(96.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_saved),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.saved_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.saved_empty_description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
    }
}

private fun tabTitle(tab: Int): Int = when (tab) {
    TAB_SAVED -> R.string.nav_saved
    TAB_CHATS -> R.string.nav_chats
    else -> R.string.nav_settings
}
