package pw.ephmrl.bloom.ui.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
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
import org.json.JSONObject
import pw.ephmrl.bloom.BloomSdk
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.internal.Mnemonic
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.storage.BloomStorage

@Composable
fun AuthFlow(
    onAuthenticated: (User) -> Unit,
) {
    var showMnemonicSheet by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val sdkUnavailable = stringResource(R.string.auth_sdk_unavailable)
    val invalidMnemonic = stringResource(R.string.auth_invalid_mnemonic)
    val loginFailed = stringResource(R.string.auth_login_failed)
    val registrationFailed = stringResource(R.string.auth_registration_failed)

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
                val result = client.login(rawKey)
                val user = result.userJson?.toUser() ?: client.getMe()
                runCatching { BloomStorage.saveRecoveryKey(context, rawKey) }
                showMnemonicSheet = false
                onAuthenticated(user)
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
                val user = result.userJson?.toUser() ?: client.getMe()
                runCatching { BloomStorage.saveRecoveryKey(context, result.rawRecoveryKey) }
                showMnemonicSheet = false
                onAuthenticated(user)
            } catch (_: Throwable) {
                errorMessage = registrationFailed
            } finally {
                isBusy = false
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AuthWelcomeScreen(
            onAuthorize = {
                if (BloomSdk.client == null) {
                    scope.launch {
                        snackbarHostState.showSnackbar(sdkUnavailable)
                    }
                } else {
                    errorMessage = null
                    showMnemonicSheet = true
                }
            },
        )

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
}

private fun ByteArray.toUser(): User? = runCatching {
    User.fromJson(JSONObject(String(this, Charsets.UTF_8)))
}.getOrNull()
