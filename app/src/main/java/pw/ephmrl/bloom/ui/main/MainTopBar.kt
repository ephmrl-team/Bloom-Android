package pw.ephmrl.bloom.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.ui.settings.SettingsRoute
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GlassScope.MainTopBar(
    selectedTab: Int,
    detailRoute: SettingsRoute?,
    headerState: ChatHeaderState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = BloomThemeTokens.glass
    val showChatsHeader = selectedTab == TAB_CHATS && detailRoute == null
    val title = when {
        selectedTab == TAB_SETTINGS && detailRoute != null -> stringResource(detailRoute.titleRes)
        selectedTab == TAB_CHATS -> stringResource(R.string.nav_chats)
        selectedTab == TAB_SAVED -> stringResource(R.string.nav_saved)
        else -> stringResource(R.string.nav_settings)
    }
    val showBack = selectedTab == TAB_SETTINGS && detailRoute != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        if (showChatsHeader) {
            ChatsHeader(
                headerState = headerState,
                title = title,
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
            )
        } else {
            TopAppBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .glass(
                        cornerRadius = 32.dp,
                        tint = glass.containerTint(MaterialTheme.colorScheme.surfaceContainer),
                    ),
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_left),
                                contentDescription = stringResource(R.string.settings_back),
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GlassScope.ChatsHeader(
    headerState: ChatHeaderState,
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val glass = BloomThemeTokens.glass
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glass(
                cornerRadius = 32.dp,
                tint = glass.containerTint(MaterialTheme.colorScheme.surfaceContainer),
            )
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                ChatHeader(state = headerState)
            }
        }
        Spacer(Modifier.height(12.dp))
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.chats_search)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_magnifyingglass),
                    contentDescription = null,
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_x_mark),
                            contentDescription = stringResource(R.string.new_message_clear_search),
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
        )
    }
}
