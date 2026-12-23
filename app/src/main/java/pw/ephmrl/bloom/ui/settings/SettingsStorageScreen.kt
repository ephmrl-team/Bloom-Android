package pw.ephmrl.bloom.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pw.ephmrl.bloom.R

@Composable
fun SettingsStorageScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var usage by remember { mutableStateOf<StorageUsage?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }

    suspend fun reload() {
        usage = withContext(Dispatchers.IO) { readStorageUsage(context) }
    }

    LaunchedEffect(Unit) {
        reload()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        StorageBar(
            documents = usage?.documents ?: 0,
            temporary = usage?.temporary ?: 0,
        )

        Spacer(Modifier.height(20.dp))

        SettingsGroup {
            StorageValueRow(
                title = stringResource(R.string.settings_documents),
                value = usage?.formattedDocuments ?: formatBytes(0),
            )
            SettingsDivider()
            StorageValueRow(
                title = stringResource(R.string.settings_temporary_files),
                value = usage?.formattedTemporary ?: formatBytes(0),
            )
            SettingsDivider()
            StorageValueRow(
                title = stringResource(R.string.settings_total),
                value = usage?.formattedTotal ?: formatBytes(0),
            )
        }

        Spacer(Modifier.height(20.dp))

        OutlinedButton(
            onClick = { showClearDialog = true },
            enabled = (usage?.temporary ?: 0) > 0 && !clearing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
            ),
        ) {
            if (clearing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_ios_trash),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_clear_temporary),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.settings_clear_temporary_title)) },
            text = { Text(stringResource(R.string.settings_clear_temporary_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        scope.launch {
                            clearing = true
                            withContext(Dispatchers.IO) { clearTemporaryFiles(context) }
                            reload()
                            clearing = false
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.settings_clear),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.settings_cancel))
                }
            },
        )
    }
}
