package pw.ephmrl.bloom.ui.profile

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.User
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatProfileScreen(
    user: User,
    isOnline: Boolean,
    isTyping: Boolean,
    lastSeenAt: Instant?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    FilledTonalIconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ios_chevron_left),
                            contentDescription = stringResource(R.string.chat_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        ProfileContent(
            user = user,
            isOnline = isOnline,
            isTyping = isTyping,
            lastSeenAt = lastSeenAt,
            modifier = Modifier.padding(padding),
        )
    }
}
