package pw.ephmrl.bloom.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.model.User

@Composable
fun SettingsScreen(
    user: User,
    onNavigate: (SettingsRoute) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val context = LocalContext.current
    var usage by remember { mutableStateOf<StorageUsage?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    val mode = AppearanceStore.mode.value

    LaunchedEffect(Unit) {
        usage = withContext(Dispatchers.IO) { readStorageUsage(context) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsProfileCard(user = user, onClick = { onNavigate(SettingsRoute.Profile) })
        }

        item {
            SettingsGroup {
                SettingsRow(
                    title = stringResource(R.string.settings_recovery_phrase),
                    icon = R.drawable.ic_key,
                    onClick = { onNavigate(SettingsRoute.RecoveryPhrase) },
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_encryption_keys),
                    icon = R.drawable.ic_shield,
                    onClick = { onNavigate(SettingsRoute.EncryptionKeys) },
                )
            }
        }

        item {
            SettingsGroup {
                SettingsRow(
                    title = stringResource(R.string.settings_appearance),
                    icon = R.drawable.ic_circle_half,
                    value = stringResource(mode.titleRes),
                    onClick = { onNavigate(SettingsRoute.Appearance) },
                )
            }
        }

        item {
            SettingsGroup {
                SettingsRow(
                    title = stringResource(R.string.settings_storage),
                    icon = R.drawable.ic_cloud,
                    value = usage?.formattedTotal ?: formatBytes(0),
                    onClick = { onNavigate(SettingsRoute.Storage) },
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.settings_about),
                    icon = R.drawable.ic_globe,
                    onClick = { onNavigate(SettingsRoute.About) },
                )
            }
        }

        item {
            SettingsLogoutRow(onClick = { showLogoutDialog = true })
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_turn_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(stringResource(R.string.settings_logout_title)) },
            text = { Text(stringResource(R.string.settings_logout_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(text = stringResource(R.string.settings_logout))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}
