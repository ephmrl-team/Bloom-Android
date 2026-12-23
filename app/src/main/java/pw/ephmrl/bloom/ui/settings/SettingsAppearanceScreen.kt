package pw.ephmrl.bloom.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.ui.theme.BloomAccent

@Composable
fun SettingsAppearanceScreen() {
    val context = LocalContext.current
    val selected = AppearanceStore.mode.value
    val accent = AppearanceStore.accent.value
    val clearGlass = AppearanceStore.isClearGlass.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        SettingsGroup {
            AppearanceMode.entries.forEach { mode ->
                ListItem(
                    modifier = Modifier.clickable { AppearanceStore.set(context, mode) },
                    headlineContent = { Text(stringResource(mode.titleRes)) },
                    leadingContent = {
                        Icon(
                            painter = painterResource(mode.iconRes),
                            contentDescription = null,
                        )
                    },
                    trailingContent = {
                        RadioButton(
                            selected = selected == mode,
                            onClick = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.accent_color),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
        SettingsGroup {
            BloomAccent.entries.forEach { item ->
                ListItem(
                    modifier = Modifier.clickable { AppearanceStore.setAccent(context, item) },
                    headlineContent = { Text(stringResource(accentTitle(item))) },
                    leadingContent = {
                        Surface(
                            modifier = Modifier.size(28.dp),
                            shape = CircleShape,
                            color = item.color,
                        ) {}
                    },
                    trailingContent = {
                        RadioButton(
                            selected = accent == item,
                            onClick = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        SettingsGroup {
            ListItem(
                modifier = Modifier.clickable {
                    AppearanceStore.setClearGlass(context, !clearGlass)
                },
                headlineContent = {
                    Text(stringResource(R.string.clear_liquid_glass_experimental))
                },
                supportingContent = {
                    Text(
                        stringResource(
                            R.string.experimental_visual_style_it_may_affect_legibility_or_visual_stability,
                        ),
                    )
                },
                trailingContent = {
                    Switch(
                        checked = clearGlass,
                        onCheckedChange = { AppearanceStore.setClearGlass(context, it) },
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.settings_appearance_caption),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

private fun accentTitle(accent: BloomAccent): Int = when (accent) {
    BloomAccent.Blue -> R.string.blue
    BloomAccent.Orange -> R.string.orange
    BloomAccent.Red -> R.string.red
    BloomAccent.Purple -> R.string.purple
    BloomAccent.Green -> R.string.green
    BloomAccent.Cyan -> R.string.cyan
    BloomAccent.Pink -> R.string.pink
}
