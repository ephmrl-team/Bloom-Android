package pw.ephmrl.bloom.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.sdk.BloomBackgroundErrorListener
import pw.ephmrl.bloom.sdk.BloomConnectionListener
import pw.ephmrl.bloom.sdk.model.ChatResponse
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.ui.chat.ChatScreen
import pw.ephmrl.bloom.ui.chatlist.ChatListScreen
import pw.ephmrl.bloom.ui.chatlist.ChatsState
import pw.ephmrl.bloom.ui.components.BloomGlassScope
import pw.ephmrl.bloom.ui.newmessage.NewMessageScreen
import pw.ephmrl.bloom.ui.settings.SettingsDetailScreen
import pw.ephmrl.bloom.ui.settings.SettingsRoute
import pw.ephmrl.bloom.ui.settings.SettingsScreen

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
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val client = BloomSdk.client
    val isOnline = rememberIsOnline()
    var isConnected by remember(client) {
        mutableStateOf(client?.isWebSocketConnected() == true)
    }
    var hasError by remember(client) { mutableStateOf(false) }

    DisposableEffect(client) {
        if (client == null) return@DisposableEffect onDispose {}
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
        chatsState.chats.firstOrNull { it.id == id } ?: pendingChat?.takeIf { it.id == id }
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
                val existing = chatsState.chats.firstOrNull { it.recipient?.id == selected.id }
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

    BloomGlassScope(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                MainTopBar(
                    selectedTab = selectedTab,
                    detailRoute = detailRoute,
                    headerState = headerState,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onBack = { settingsRoute = null },
                )
            },
            bottomBar = {
                MainBottomBar(
                    selectedTab = selectedTab,
                    showFab = selectedTab == TAB_CHATS && detailRoute == null,
                    onFabClick = { showNewMessage = true },
                    onSelectTab = { tab ->
                        selectedTab = tab
                        settingsRoute = null
                    },
                )
            },
        ) { innerPadding ->
            val motionScheme = MaterialTheme.motionScheme
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val spatial = motionScheme.defaultSpatialSpec<IntOffset>()
                    val effects = motionScheme.defaultEffectsSpec<Float>()
                    val enter = slideInHorizontally(spatial) { width ->
                        if (forward) width else -width
                    } + fadeIn(effects)
                    val exit = slideOutHorizontally(spatial) { width ->
                        if (forward) -width else width
                    } + fadeOut(effects)
                    enter togetherWith exit
                },
                label = "tabTransition",
            ) { tab ->
                when {
                    tab == TAB_SAVED -> SavedTab(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )

                    tab == TAB_CHATS -> ChatListScreen(
                        state = chatsState,
                        currentUserId = user.id,
                        onChatClick = { openChatId = it.id },
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = innerPadding,
                        query = searchQuery,
                    )

                    tab == TAB_SETTINGS && detailRoute != null -> SettingsDetailScreen(
                        route = detailRoute,
                        user = user,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    )

                    else -> SettingsScreen(
                        user = user,
                        onNavigate = { settingsRoute = it },
                        onLogout = onLogout,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = innerPadding,
                    )
                }
            }
        }
    }
}
