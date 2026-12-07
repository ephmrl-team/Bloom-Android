package pw.ephmrl.bloom.ui.newmessage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.sdk.BloomClient
import pw.ephmrl.bloom.sdk.model.User

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun NewMessageScreen(
    client: BloomClient?,
    onClose: () -> Unit,
    onUserSelected: (User) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = remember(client) { NewMessageState(client) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val closeScreen: () -> Unit = {
        keyboard?.hide()
        onClose()
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(state.normalizedQuery, state.retryKey) {
        state.search()
    }

    BackHandler(onBack = closeScreen)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .newMessageBackground(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.new_message_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = closeScreen) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.new_message_close),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            NewMessageSearchField(
                query = state.query,
                onQueryChange = state::updateQuery,
                onClear = state::clearQuery,
                focusRequester = focusRequester,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    state.normalizedQuery.isEmpty() -> NewMessageEmptyState(
                        icon = R.drawable.ic_search,
                        title = stringResource(R.string.new_message_find_people),
                        description = stringResource(
                            R.string.new_message_find_people_description,
                        ),
                    )

                    state.loadFailed -> NewMessageEmptyState(
                        icon = R.drawable.ic_wifi_off,
                        title = stringResource(R.string.new_message_load_failed),
                        description = stringResource(
                            R.string.new_message_load_failed_description,
                        ),
                        action = {
                            TextButton(onClick = state::retry) {
                                Text(stringResource(R.string.new_message_retry))
                            }
                        },
                    )

                    state.isSearching -> NewMessageSkeleton()

                    state.users.isEmpty() -> NewMessageEmptyState(
                        icon = R.drawable.ic_person,
                        title = stringResource(R.string.new_message_no_people),
                        description = stringResource(
                            R.string.new_message_no_people_description,
                        ),
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(state.users, key = { it.id }) { user ->
                            NewMessageUserRow(
                                user = user,
                                onClick = {
                                    keyboard?.hide()
                                    onUserSelected(user)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
