package pw.ephmrl.bloom.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.glass.glass.GlassCorners
import pw.ephmrl.bloom.glass.glass.sizedFor
import pw.ephmrl.bloom.ui.components.BloomGlassScope
import pw.ephmrl.bloom.ui.theme.BloomRadius
import pw.ephmrl.bloom.ui.theme.BloomThemeTokens

@Composable
fun ChatFooter(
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

    DisposableEffect(Unit) {
        onDispose { onTypingStop() }
    }

    val glass = BloomThemeTokens.glass
    BloomGlassScope(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .glass(
                        corners = GlassCorners(BloomRadius.composer),
                        tint = glass.containerTint(MaterialTheme.colorScheme.surfaceContainerHigh),
                        appearance = glass.appearance.sizedFor(56.dp),
                    ),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (focusRequester != null) {
                                    Modifier.focusRequester(focusRequester)
                                } else {
                                    Modifier
                                },
                            )
                            .onFocusChanged { focused = it.isFocused },
                        enabled = enabled,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        minLines = 1,
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                        decorationBox = { innerTextField ->
                            Box(
                                modifier = Modifier.heightIn(min = 24.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.chat_message_placeholder),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                }
            }

            AnimatedVisibility(
                visible = sendEnabled,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
            ) {
                FilledIconButton(
                    onClick = {
                        onSend(text)
                        text = ""
                        onTypingStop()
                    },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ios_chevron_right),
                        contentDescription = stringResource(R.string.chat_send),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

private const val TYPING_REPEAT_DELAY = 3000L
