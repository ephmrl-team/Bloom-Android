package pw.ephmrl.bloom.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import pw.ephmrl.bloom.R

@Composable
internal fun welcomePageTitleText(page: Int): AnnotatedString {
    if (page != 0) return AnnotatedString(stringResource(welcomePageTitle(page)))

    val title = stringResource(R.string.auth_intro_title)
    val bloomStart = title.indexOf("Bloom")
    return buildAnnotatedString {
        append(title)
        if (bloomStart >= 0) {
            addStyle(
                style = SpanStyle(fontWeight = FontWeight.Black),
                start = bloomStart,
                end = title.length,
            )
        }
    }
}

internal fun welcomePageSubtitle(page: Int): Int = when (page) {
    0 -> R.string.auth_intro_subtitle
    1 -> R.string.auth_encryption_subtitle
    2 -> R.string.auth_conversations_subtitle
    else -> R.string.auth_always_subtitle
}

internal fun welcomePageIcon(page: Int): Int = when (page) {
    1 -> R.drawable.ic_ios_shield
    2 -> R.drawable.ic_ios_chat_bubbles
    else -> R.drawable.ic_ios_cloud
}

private fun welcomePageTitle(page: Int): Int = when (page) {
    0 -> R.string.auth_intro_title
    1 -> R.string.auth_encryption_title
    2 -> R.string.auth_conversations_title
    else -> R.string.auth_always_title
}
