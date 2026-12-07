package pw.ephmrl.bloom.ui.newmessage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import pw.ephmrl.bloom.sdk.BloomClient
import pw.ephmrl.bloom.sdk.model.User

private const val SEARCH_DEBOUNCE_MS = 250L

class NewMessageState(
    private val client: BloomClient?,
) {
    var query by mutableStateOf("")
        private set

    var users by mutableStateOf<List<User>>(emptyList())
        private set

    var isSearching by mutableStateOf(false)
        private set

    var loadFailed by mutableStateOf(false)
        private set

    var retryKey by mutableIntStateOf(0)
        private set

    val normalizedQuery: String
        get() = query.trim()

    fun updateQuery(value: String) {
        query = value
    }

    fun clearQuery() {
        query = ""
    }

    fun retry() {
        retryKey++
    }

    suspend fun search() {
        val target = normalizedQuery
        if (target.isEmpty()) {
            users = emptyList()
            isSearching = false
            loadFailed = false
            return
        }

        isSearching = true
        loadFailed = false

        try {
            delay(SEARCH_DEBOUNCE_MS)

            val activeClient = client
            if (activeClient == null) {
                users = emptyList()
                loadFailed = true
                return
            }

            val found = activeClient.searchUsers(target)
            if (!currentCoroutineContext().isActive) return
            users = found
            loadFailed = false
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            users = emptyList()
            loadFailed = !error.isNotFound()
        } finally {
            if (currentCoroutineContext().isActive) {
                isSearching = false
            }
        }
    }

    private fun Throwable.isNotFound(): Boolean {
        val text = (message ?: toString()).lowercase()
        return text.contains("not_found") || text.contains("not found")
    }
}
