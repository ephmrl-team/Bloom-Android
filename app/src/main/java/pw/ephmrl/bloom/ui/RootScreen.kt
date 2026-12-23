package pw.ephmrl.bloom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import pw.ephmrl.bloom.ui.navigation.LocalRouter
import pw.ephmrl.bloom.ui.navigation.rememberRouter

@Composable
fun RootScreen() {
    val router = rememberRouter()
    BackHandler(enabled = router.canGoBack) {
        router.pop()
    }
    CompositionLocalProvider(LocalRouter provides router) {
        BloomApp()
    }
}
