package pw.ephmrl.bloom.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.glass.glass.sizedFor
import pw.ephmrl.bloom.ui.components.BloomGlassScope
import pw.ephmrl.bloom.ui.theme.BloomRadius
import pw.ephmrl.bloom.ui.theme.BloomSpacing
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

private data class TabSpec(val index: Int, val icon: Int, val label: Int)

private val Tabs = listOf(
    TabSpec(TAB_SAVED, R.drawable.ic_ios_saved_flag, R.string.nav_saved),
    TabSpec(TAB_CHATS, R.drawable.ic_ios_chat_bubbles, R.string.nav_chats),
    TabSpec(TAB_SETTINGS, R.drawable.ic_ios_gear, R.string.nav_settings),
)

@Composable
internal fun MainBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
) {
    val glass = BloomThemeTokens.glass
    BloomGlassScope(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BloomSpacing.lg, vertical = BloomSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(BloomSpacing.sm),
        ) {
            Tabs.forEach { tab ->
                GlassTab(
                    modifier = Modifier.weight(1f),
                    tab = tab,
                    selected = selectedTab == tab.index,
                    tint = glass.containerTint(
                        if (selectedTab == tab.index) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    onClick = { onSelectTab(tab.index) },
                )
            }
        }
    }
}

@Composable
private fun GlassScope.GlassTab(
    modifier: Modifier,
    tab: TabSpec,
    selected: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val glass = BloomThemeTokens.glass
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .glass(
                corners = GlassCorners(BloomRadius.xl),
                tint = tint,
                appearance = glass.appearance.sizedFor(56.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = BloomSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BloomSpacing.xxs),
    ) {
        Icon(
            painter = painterResource(tab.icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(tab.label),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}
