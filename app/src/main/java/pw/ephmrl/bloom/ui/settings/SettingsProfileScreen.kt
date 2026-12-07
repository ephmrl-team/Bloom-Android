package pw.ephmrl.bloom.ui.settings

import androidx.compose.runtime.Composable
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.ui.profile.ProfileContent

@Composable
fun SettingsProfileScreen(user: User) {
    ProfileContent(user = user)
}
