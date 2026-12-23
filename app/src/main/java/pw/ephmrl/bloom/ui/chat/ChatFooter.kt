package pw.ephmrl.bloom.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassScope
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

@Composable
internal fun GlassScope.ChatFooter(
    chatId: Int,
    onSend: (String) -> Unit,
    onTypingStart: () -> Unit,
    onTypingStop: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    var text by rememberSaveable(chatId) { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val sendEnabled = enabled && text.isNotBlank()
    val glass = BloomThemeTokens.glass

    LaunchedEffect(focused, sendEnabled) {
        if (!focused || !sendEnabled) {
            onTypingStop()
            return@LaunchedEffect
        }
        onTypingStart()
        while (true) {
            delay(TYPING_REPEAT_DELAY)
            onTypingStart()
        }
    }
    DisposableEffect(Unit) { onDispose { onTypingStop() } }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .weight(1f)
                .then(
                    if (focusRequester != null) Modifier.focusRequester(focusRequester)
                    else Modifier,
                )
                .onFocusChanged { focused = it.isFocused }
                .glass(
                    cornerRadius = 28.dp,
                    tint = glass.containerTint(MaterialTheme.colorScheme.surfaceContainerHigh),
                ),
            enabled = enabled,
            placeholder = {
                Text(text = stringResource(R.string.chat_message_placeholder))
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            maxLines = 5,
            shape = MaterialTheme.shapes.extraLarge,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )
        FilledIconButton(
            onClick = {
                onSend(text)
                text = ""
                onTypingStop()
            },
            enabled = sendEnabled,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.chat_send),
            )
        }
    }
}

private const val TYPING_REPEAT_DELAY = 3000L
