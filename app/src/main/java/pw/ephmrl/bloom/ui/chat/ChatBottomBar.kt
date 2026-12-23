package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import pw.ephmrl.bloom.glass.glass.GlassScope

@Composable
internal fun GlassScope.ChatBottomBar(
    state: MessagesState,
    focusRequester: FocusRequester,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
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
