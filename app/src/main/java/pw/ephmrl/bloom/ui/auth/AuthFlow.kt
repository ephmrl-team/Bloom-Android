package pw.ephmrl.bloom.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pw.ephmrl.bloom.R

private sealed interface AuthDestination {
    data object Welcome : AuthDestination
    data object Success : AuthDestination
}

@Composable
fun AuthFlow() {
    var destination by remember { mutableStateOf<AuthDestination>(AuthDestination.Welcome) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val chatsMessage = stringResource(R.string.auth_chats_coming_soon)
    val registrationMessage = stringResource(R.string.auth_registration_coming_soon)

    BackHandler(enabled = destination != AuthDestination.Welcome) {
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
                    onAuthorized = { destination = AuthDestination.Success },
                    onNoAccount = {
                        scope.launch {
                            snackbarHostState.showSnackbar(registrationMessage)
                        }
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
}
