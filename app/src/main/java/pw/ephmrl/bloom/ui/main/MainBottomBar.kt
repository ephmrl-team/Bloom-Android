package pw.ephmrl.bloom.ui.main

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import pw.ephmrl.bloom.R

@Composable
internal fun MainBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        NavigationBarItem(
            selected = selectedTab == TAB_SAVED,
            onClick = { onSelectTab(TAB_SAVED) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_saved),
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.nav_saved)) },
        )
        NavigationBarItem(
            selected = selectedTab == TAB_CHATS,
            onClick = { onSelectTab(TAB_CHATS) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_chat),
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.nav_chats)) },
        )
        NavigationBarItem(
            selected = selectedTab == TAB_SETTINGS,
            onClick = { onSelectTab(TAB_SETTINGS) },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                )
            },
            label = { Text(stringResource(R.string.nav_settings)) },
        )
    }
}
