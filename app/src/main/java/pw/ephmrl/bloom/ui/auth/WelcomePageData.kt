package pw.ephmrl.bloom.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pw.ephmrl.bloom.R

@Composable
internal fun welcomePageTitleText(page: Int): String = stringResource(welcomePageTitle(page))

internal fun welcomePageSubtitle(page: Int): Int = when (page) {
    0 -> R.string.auth_intro_subtitle
    1 -> R.string.auth_encryption_subtitle
    2 -> R.string.auth_conversations_subtitle
    else -> R.string.auth_always_subtitle
}

internal fun welcomePageIcon(page: Int): Int = when (page) {
    1 -> R.drawable.ic_shield
    2 -> R.drawable.ic_chat_bubbles
    else -> R.drawable.ic_cloud
}

private fun welcomePageTitle(page: Int): Int = when (page) {
    0 -> R.string.auth_intro_title
    1 -> R.string.auth_encryption_title
    2 -> R.string.auth_conversations_title
    else -> R.string.auth_always_title
}
