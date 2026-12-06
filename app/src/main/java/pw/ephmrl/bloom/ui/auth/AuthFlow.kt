package pw.ephmrl.bloom.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.internal.Mnemonic
import pw.ephmrl.bloom.sdk.storage.BloomStorage

private sealed interface AuthDestination {
    data object Welcome : AuthDestination
    data object Success : AuthDestination
}

@Composable
fun AuthFlow() {
    var destination by remember { mutableStateOf<AuthDestination>(AuthDestination.Welcome) }
    var restoring by remember { mutableStateOf(true) }
    var showMnemonicSheet by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var recoveryPhrase by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val chatsMessage = stringResource(R.string.auth_chats_coming_soon)
    val sdkUnavailable = stringResource(R.string.auth_sdk_unavailable)
    val invalidMnemonic = stringResource(R.string.auth_invalid_mnemonic)
    val loginFailed = stringResource(R.string.auth_login_failed)
    val registrationFailed = stringResource(R.string.auth_registration_failed)

    LaunchedEffect(Unit) {
        val client = BloomSdk.client
        if (client == null) {
            restoring = false
            snackbarHostState.showSnackbar(sdkUnavailable)
            return@LaunchedEffect
        }

        val restored = runCatching { client.restoreSession() }.isSuccess
        restoring = false
        if (restored) destination = AuthDestination.Success
    }

    fun authorize(phrase: String) {
        if (isBusy) return
        val client = BloomSdk.client
        if (client == null) {
            errorMessage = sdkUnavailable
            return
        }

        scope.launch {
            isBusy = true
            errorMessage = null
            try {
                val rawKey = Mnemonic.rawKey(phrase)
                client.login(rawKey)
                runCatching { BloomStorage.saveRecoveryKey(context, rawKey) }
                showMnemonicSheet = false
                destination = AuthDestination.Success
            } catch (_: IllegalArgumentException) {
                errorMessage = invalidMnemonic
            } catch (_: Throwable) {
                errorMessage = loginFailed
            } finally {
                isBusy = false
            }
        }
    }

    fun register() {
        if (isBusy) return
        val client = BloomSdk.client
        if (client == null) {
            errorMessage = sdkUnavailable
            return
        }

        scope.launch {
            isBusy = true
            errorMessage = null
            try {
                val result = client.register()
                runCatching { BloomStorage.saveRecoveryKey(context, result.rawRecoveryKey) }
                val phrase = Mnemonic.phrase(result.rawRecoveryKey)
                recoveryPhrase = phrase
                showMnemonicSheet = false
            } catch (_: Throwable) {
                errorMessage = registrationFailed
            } finally {
                isBusy = false
            }
        }
    }

    if (restoring) {
        AuthLoadingScreen()
        return
    }

    BackHandler(enabled = destination != AuthDestination.Welcome && !showMnemonicSheet) {
        destination = AuthDestination.Welcome
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = destination,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 8 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 8 })
            },
            label = "auth",
        ) { screen ->
            when (screen) {
                AuthDestination.Welcome -> AuthWelcomeScreen(
                    onAuthorize = {
                        errorMessage = null
                        showMnemonicSheet = true
                    },
                )

                AuthDestination.Success -> AuthSuccessScreen(
                    onContinue = {
                        scope.launch {
                            snackbarHostState.showSnackbar(chatsMessage)
                        }
                    },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp),
        )
    }

    if (showMnemonicSheet) {
        AuthMnemonicSheet(
            isBusy = isBusy,
            errorMessage = errorMessage,
            onDismiss = {
                if (!isBusy) {
                    showMnemonicSheet = false
                    errorMessage = null
                }
            },
            onAuthorize = ::authorize,
            onNoAccount = ::register,
        )
    }

    recoveryPhrase?.let { phrase ->
        AuthRecoveryPhraseDialog(
            phrase = phrase,
            onSaved = {
                recoveryPhrase = null
                destination = AuthDestination.Success
            },
        )
    }
}

@Composable
private fun AuthLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.auth_restoring),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
