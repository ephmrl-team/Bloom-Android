package pw.ephmrl.bloom.ui.main

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pw.ephmrl.bloom.R

enum class ChatHeaderState {
    Online,
    Connecting,
    Offline,
    Error,
}

fun chatHeaderState(
    isOnline: Boolean,
    isConnected: Boolean,
    hasError: Boolean,
): ChatHeaderState = when {
    !isOnline -> ChatHeaderState.Offline
    hasError -> ChatHeaderState.Error
    !isConnected -> ChatHeaderState.Connecting
    else -> ChatHeaderState.Online
}

@Composable
fun ChatHeader(
    state: ChatHeaderState,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        targetValue = stateTint(state),
        animationSpec = tween(325),
        label = "chatHeaderTint",
    )
    val reduceMotion = rememberReducedMotion()
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(state, reduceMotion) {
        if (state == ChatHeaderState.Connecting && !reduceMotion) {
            rotation.snapTo(0f)
            rotation.animateTo(
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            )
        } else {
            rotation.snapTo(0f)
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bloom_logo),
            contentDescription = null,
            modifier = Modifier
                .size(23.dp)
                .graphicsLayer { rotationZ = rotation.value },
            tint = tint,
        )
        Text(
            text = stringResource(stateTitle(state)),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val connectivityManager = remember(context) {
        context.getSystemService(ConnectivityManager::class.java)
    }
    val handler = remember { Handler(Looper.getMainLooper()) }
    var online by remember {
        mutableStateOf(
            connectivityManager?.let { manager ->
                manager.getNetworkCapabilities(manager.activeNetwork)
                    ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            } ?: false,
        )
    }

    DisposableEffect(connectivityManager) {
        if (connectivityManager == null) {
            return@DisposableEffect onDispose {}
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                handler.post { online = true }
            }

            override fun onLost(network: Network) {
                handler.post { online = false }
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                val hasInternet = networkCapabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET,
                )
                handler.post { online = hasInternet }
            }
        }

        runCatching { connectivityManager.registerDefaultNetworkCallback(callback) }

        onDispose {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    return online
}

@Composable
private fun stateTint(state: ChatHeaderState): Color = when (state) {
    ChatHeaderState.Online -> MaterialTheme.colorScheme.primary
    ChatHeaderState.Connecting -> MaterialTheme.colorScheme.onSurfaceVariant
    ChatHeaderState.Offline -> Color(0xFFFF531B)
    ChatHeaderState.Error -> Color(0xFFEE362B)
}

@StringRes
private fun stateTitle(state: ChatHeaderState): Int = when (state) {
    ChatHeaderState.Online -> R.string.chat_header_online
    ChatHeaderState.Connecting -> R.string.chat_header_connecting
    ChatHeaderState.Offline -> R.string.chat_header_offline
    ChatHeaderState.Error -> R.string.chat_header_error
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f || Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            1f,
        ) == 0f
    }
}
