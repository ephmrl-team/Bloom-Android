package pw.ephmrl.bloom.ui.main

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.ui.settings.SettingsRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainTopBar(
    selectedTab: Int,
    detailRoute: SettingsRoute?,
    headerState: ChatHeaderState,
    onNewMessage: () -> Unit,
    onBack: () -> Unit,
) {
    when {
        selectedTab == TAB_CHATS -> CenterAlignedTopAppBar(
            title = { ChatHeader(state = headerState) },
            navigationIcon = {
                FilledTonalIconButton(onClick = onNewMessage) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ios_magnifyingglass),
                        contentDescription = stringResource(R.string.new_message_search_people),
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        selectedTab == TAB_SETTINGS && detailRoute != null -> CenterAlignedTopAppBar(
            title = {
                Text(
                    text = stringResource(detailRoute.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ios_chevron_left),
                        contentDescription = stringResource(R.string.settings_back),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        else -> CenterAlignedTopAppBar(
            title = {
                Text(
                    text = stringResource(tabTitle(selectedTab)),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )
    }
}
