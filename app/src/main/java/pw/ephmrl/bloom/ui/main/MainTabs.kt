package pw.ephmrl.bloom.ui.main

import pw.ephmrl.bloom.R

internal const val TAB_SAVED = 0
internal const val TAB_CHATS = 1
internal const val TAB_SETTINGS = 2

internal fun tabTitle(tab: Int): Int = when (tab) {
    TAB_SAVED -> R.string.nav_saved
    TAB_CHATS -> R.string.nav_chats
    else -> R.string.nav_settings
}
