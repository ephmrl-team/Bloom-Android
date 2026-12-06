package pw.ephmrl.bloom.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pw.ephmrl.bloom.sdk.model.User

@Composable
fun SettingsDetailScreen(
    route: SettingsRoute,
    user: User,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (route) {
            SettingsRoute.Profile -> SettingsProfileScreen(user)
            SettingsRoute.RecoveryPhrase -> SettingsRecoveryPhraseScreen()
            SettingsRoute.EncryptionKeys -> SettingsEncryptionKeysScreen(user)
            SettingsRoute.Appearance -> SettingsAppearanceScreen()
            SettingsRoute.Storage -> SettingsStorageScreen()
            SettingsRoute.About -> SettingsAboutScreen()
        }
    }
}
