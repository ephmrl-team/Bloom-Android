package pw.ephmrl.bloom.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.components.GlassFabSize
import pw.ephmrl.bloom.glass.components.GlassFloatingToolbarDefaults
import pw.ephmrl.bloom.glass.components.GlassHorizontalFloatingToolbar
import pw.ephmrl.bloom.glass.components.GlassToolbarItem
import pw.ephmrl.bloom.glass.glass.GlassScope

private data class TabSpec(val index: Int, val icon: Int, val label: Int)

private val Tabs = listOf(
    TabSpec(TAB_SAVED, R.drawable.ic_saved_flag, R.string.nav_saved),
    TabSpec(TAB_CHATS, R.drawable.ic_chat_bubbles, R.string.nav_chats),
    TabSpec(TAB_SETTINGS, R.drawable.ic_gear, R.string.nav_settings),
)

@Composable
internal fun GlassScope.MainBottomBar(
    selectedTab: Int,
    showFab: Boolean,
    onFabClick: () -> Unit,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val barContainer = if (dark) scheme.surfaceContainerHighest else scheme.inverseSurface
    val barContent = if (dark) scheme.onSurface else scheme.inverseOnSurface
    val colors = GlassFloatingToolbarDefaults.colors(
        toolbarContainerColor = barContainer,
        toolbarContentColor = barContent,
        fabContainerColor = scheme.primaryContainer,
        fabContentColor = scheme.onPrimaryContainer,
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassHorizontalFloatingToolbar(
            showFab = showFab,
            onFabClick = onFabClick,
            colors = colors,
            fabSize = GlassFabSize.Compact,
            fabIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.new_message_search_people),
                    modifier = Modifier.fillMaxSize(),
                )
            },
        ) {
            Tabs.forEach { tab ->
                GlassToolbarItem(
                    selected = selectedTab == tab.index,
                    onClick = { onSelectTab(tab.index) },
                    selectedContainerColor = scheme.primaryContainer,
                    selectedContentColor = scheme.onPrimaryContainer,
                    contentColor = barContent,
                ) {
                    Icon(
                        painter = painterResource(tab.icon),
                        contentDescription = stringResource(tab.label),
                    )
                }
            }
        }
    }
}
