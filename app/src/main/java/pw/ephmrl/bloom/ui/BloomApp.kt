package pw.ephmrl.bloom.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.storage.BloomStorage
import pw.ephmrl.bloom.ui.auth.AuthFlow
import pw.ephmrl.bloom.ui.chatlist.rememberChatsState
import pw.ephmrl.bloom.ui.main.MainScreen
import pw.ephmrl.bloom.ui.navigation.LocalRouter
import pw.ephmrl.bloom.ui.navigation.Route

private enum class SessionState {
    Loading,
    Authenticated,
    Unauthenticated,
}

@Composable
fun BloomApp() {
    var state by remember { mutableStateOf(SessionState.Loading) }
    var user by remember { mutableStateOf<User?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val router = LocalRouter.current

    LaunchedEffect(Unit) {
        val client = BloomSdk.client
        if (client == null) {
            state = SessionState.Unauthenticated
            router.setRoot(Route.Auth)
            return@LaunchedEffect
        }

        val restored = runCatching { client.restoreSession() }.getOrNull()
        val restoredUser = restored?.userJson?.toUser()
            ?: runCatching { client.getMe() }.getOrNull()

        if (restoredUser != null) {
            user = restoredUser
            state = SessionState.Authenticated
            router.setRoot(Route.Main)
        } else {
            state = SessionState.Unauthenticated
            router.setRoot(Route.Auth)
        }
    }

    when (router.current) {
        Route.Auth -> AuthFlow(
            onAuthenticated = { authenticated ->
                user = authenticated
                state = SessionState.Authenticated
                router.setRoot(Route.Main)
            },
        )

        Route.Main -> {
            val currentUser = user
            if (state == SessionState.Loading || currentUser == null) {
                SplashScreen()
            } else {
                val chatsState = rememberChatsState(BloomSdk.client)
                MainScreen(
                    user = currentUser,
                    chatsState = chatsState,
                    onLogout = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching { BloomSdk.client?.clearCredentials() }
                                BloomStorage.clearRecoveryKey(context)
                            }
                            user = null
                            state = SessionState.Unauthenticated
                            router.setRoot(Route.Auth)
                        }
                    },
                )
            }
        }

        else -> {
            if (state == SessionState.Loading) {
                SplashScreen()
            } else {
                router.setRoot(if (state == SessionState.Authenticated) Route.Main else Route.Auth)
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(R.drawable.ic_bloom_logo),
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.auth_restoring),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

private fun ByteArray.toUser(): User? = runCatching {
    User.fromJson(JSONObject(String(this, Charsets.UTF_8)))
}.getOrNull()
