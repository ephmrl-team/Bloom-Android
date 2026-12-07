package pw.ephmrl.bloom.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
    val description = profileDescription(
        user = user,
        fallback = stringResource(R.string.profile_no_about),
    )
    val memberSince = profileMemberSince(
        user = user,
        fallback = stringResource(R.string.profile_unknown),
    )
    val fingerprint = remember(user) { profileFingerprint(user) }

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
                            painter = painterResource(R.drawable.ic_arrow_back),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))

            ChatProfileHeader(
                user = user,
                isOnline = isOnline,
                isTyping = isTyping,
                lastSeenAt = lastSeenAt,
            )

            Spacer(Modifier.height(28.dp))

            ProfileDetailsCard(
                description = description,
                memberSince = memberSince,
            )

            Spacer(Modifier.height(16.dp))

            ProfileFingerprintCard(emojis = fingerprint)

            Spacer(Modifier.height(28.dp))
        }
    }
}
