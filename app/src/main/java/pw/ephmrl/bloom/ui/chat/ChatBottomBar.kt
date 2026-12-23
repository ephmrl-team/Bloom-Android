package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester

@Composable
internal fun ChatBottomBar(
    state: MessagesState,
    focusRequester: FocusRequester,
    onSend: (String) -> Unit,
) {
    Column(modifier = Modifier.imePadding()) {
        state.replyTarget?.let { target ->
            ReplyBanner(target = target, onCancel = state::cancelReply)
        }
        ChatFooter(
            chatId = state.chatId,
            enabled = !(state.messages.isEmpty() && (state.isLoading || state.loadFailed)),
            focusRequester = focusRequester,
            onSend = onSend,
            onTypingStart = state::startTyping,
            onTypingStop = state::stopTyping,
        )
    }
}
