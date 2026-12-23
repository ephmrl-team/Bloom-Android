package pw.ephmrl.bloom.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

sealed interface Route {
    data object Auth : Route
    data object Main : Route
    data class Chat(val chatId: Int) : Route
    data class Profile(val userId: String) : Route
    data object Settings : Route
}

sealed interface ModalRoute {
    data object QrExchange : ModalRoute
    data object ExportChat : ModalRoute
    data class Forward(val messageId: Int) : ModalRoute
}

@Stable
class Router {
    private val stack = mutableStateListOf<Route>(Route.Auth)
    var modal by mutableStateOf<ModalRoute?>(null)
        private set
    var pendingRoute by mutableStateOf<Route?>(null)
        private set

    val current: Route get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1 || modal != null

    fun setRoot(route: Route) {
        stack.clear()
        stack.add(route)
        modal = null
    }

    fun push(route: Route) {
        stack.add(route)
    }

    fun replace(route: Route) {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
        stack.add(route)
    }

    fun pop(): Boolean {
        if (modal != null) {
            modal = null
            return true
        }
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun presentModal(route: ModalRoute) {
        modal = route
    }

    fun dismissModal() {
        modal = null
        pendingRoute?.let { route ->
            pendingRoute = null
            push(route)
        }
    }

    /** Selecting a chat while a sheet is open waits until the sheet closes. */
    fun selectChat(chatId: Int) {
        val route = Route.Chat(chatId)
        if (modal != null) pendingRoute = route else push(route)
    }
}

val LocalRouter = staticCompositionLocalOf<Router> {
    error("Router is not provided")
}

@Composable
fun rememberRouter(): Router = remember { Router() }

/** Routes that render inside a modal sheet; kept as one exhaustive mapping. */
@Composable
fun ModalRouteContent(route: ModalRoute, onDismiss: () -> Unit) {
    when (route) {
        ModalRoute.QrExchange -> Unit
        ModalRoute.ExportChat -> Unit
        is ModalRoute.Forward -> Unit
    }
    onDismiss
}
