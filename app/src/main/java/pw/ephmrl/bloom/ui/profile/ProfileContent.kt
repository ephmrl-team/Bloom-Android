package pw.ephmrl.bloom.ui.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.User
import java.time.Instant

@Composable
fun ProfileContent(
    user: User,
    modifier: Modifier = Modifier,
    isOnline: Boolean? = null,
    isTyping: Boolean = false,
    lastSeenAt: Instant? = null,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))

        ChatProfileHeader(
            user = user,
            isOnline = isOnline ?: false,
            isTyping = isTyping,
            lastSeenAt = lastSeenAt,
            showPresence = isOnline != null,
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
