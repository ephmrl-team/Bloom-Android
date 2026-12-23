package pw.ephmrl.bloom.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

@Composable
internal fun GlassScope.WelcomeBottomBar(
    onAuthorize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = BloomThemeTokens.glass
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_shield),
                contentDescription = null,
            )
            Text(
                text = stringResource(R.string.auth_encrypted),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.padding(top = 8.dp))
        Button(
            onClick = onAuthorize,
            modifier = Modifier
                .fillMaxWidth()
                .glass(
                    cornerRadius = 32.dp,
                    tint = glass.containerTint(MaterialTheme.colorScheme.primary),
                ),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = ButtonDefaults.LargeContentPadding,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_key),
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.auth_authorize))
        }
    }
}
