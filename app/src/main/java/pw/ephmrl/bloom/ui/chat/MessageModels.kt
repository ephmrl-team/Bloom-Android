package pw.ephmrl.bloom.ui.chat

import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * One message row. The shape mirrors the iOS `MessageItem` so the feed, replies,
 * receipts and threads behave the same way on both clients.
 */
data class MessageItem(
    val id: Int,
    val clientMessageId: String? = null,
    val content: String,
    val sentAt: Instant = Instant.now(),
    val me: Boolean,
    val renderId: String = UUID.randomUUID().toString(),
    val seenAt: Instant? = null,
    val isTyping: Boolean = false,
    val replyToId: Int? = null,
    val replyPreview: String? = null,
    val threadRootId: Int? = null,
    val threadReplyCount: Int? = null,
) {
    val threadId: Int get() = threadRootId ?: id

    val isOnlyEmojis: Boolean get() = !isTyping && EmojiText.isOnlyEmojis(content)

    val emojiSizeSp: Float
        get() {
            val count = content.codePointCount(0, content.length)
            return when (count) {
                0 -> 0f
                1 -> 56f
                2 -> 40f
                else -> maxOf(22f, 56f / (count * 0.75f))
            }
        }

    fun withSeenAt(seenAt: Instant?): MessageItem = copy(seenAt = seenAt)

    fun withThreadRootId(root: Int): MessageItem =
        if (threadRootId == root) this else copy(threadRootId = root)

    /** Merges a server copy into the row already on screen. */
    fun merging(
        message: DecryptedMessageWithReply,
        currentUserId: String,
        fallback: MessageItem? = null,
    ): MessageItem {
        val source = fallback ?: this
        val incoming = fromSdk(
            message = message,
            currentUserId = currentUserId,
            renderId = renderId,
            fallbackReplyToId = source.replyToId,
            fallbackReplyPreview = source.replyPreview,
            fallbackThreadRootId = source.threadRootId,
        )
        val clientId = incoming.clientMessageId?.takeIf { it.isNotEmpty() }
            ?: source.clientMessageId
            ?: clientMessageId
        return MessageItem(
            id = incoming.id,
            clientMessageId = clientId,
            content = when {
                incoming.content.isNotEmpty() -> incoming.content
                content.isNotEmpty() -> content
                else -> source.content
            },
            sentAt = incoming.sentAt,
            me = if (message.authorId.isEmpty()) me else incoming.me,
            renderId = renderId,
            seenAt = incoming.seenAt ?: seenAt ?: source.seenAt,
            isTyping = incoming.isTyping,
            replyToId = incoming.replyToId ?: source.replyToId ?: replyToId,
            replyPreview = incoming.replyPreview ?: source.replyPreview ?: replyPreview,
            threadRootId = incoming.threadRootId ?: source.threadRootId ?: threadRootId,
            threadReplyCount = incoming.threadReplyCount
                ?: source.threadReplyCount
                ?: threadReplyCount,
        )
    }

    companion object {
        fun validId(id: Int?): Int? = id?.takeIf { it > 0 }

        fun fromSdk(
            message: DecryptedMessageWithReply,
            currentUserId: String,
            renderId: String = UUID.randomUUID().toString(),
            fallbackReplyToId: Int? = null,
            fallbackReplyPreview: String? = null,
            fallbackThreadRootId: Int? = null,
        ): MessageItem {
            val replyToId = validId(message.replyTo?.id) ?: fallbackReplyToId
            val preview = message.replyTo?.content
                ?.takeIf { it.isNotEmpty() }
                ?: fallbackReplyPreview
            val explicitRoot = validId(message.threadRootId)
                ?: validId(message.replyTo?.threadRootId)
            val root = explicitRoot
                ?: fallbackThreadRootId
                ?: validId(message.replyTo?.id)
            return MessageItem(
                id = message.id,
                clientMessageId = message.clientMessageId,
                content = message.content,
                sentAt = message.date,
                me = message.authorId == currentUserId,
                renderId = renderId,
                seenAt = message.seenAt,
                replyToId = replyToId,
                replyPreview = preview,
                threadRootId = if (root == message.id) null else root,
                threadReplyCount = message.thread?.replyCount,
            )
        }
    }
}

sealed interface ChatRow {
    val key: String

    data class Day(val date: LocalDate) : ChatRow {
        override val key: String = "day-$date"
    }

    data class Message(
        val item: MessageItem,
        val isGroupStart: Boolean,
        val isGroupEnd: Boolean,
    ) : ChatRow {
        override val key: String = "message-${item.renderId}"
    }
}

object ChatGrouping {
    private const val MAX_GAP_SECONDS = 5 * 60L

    fun rows(
        messages: List<MessageItem>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<ChatRow> {
        val rows = mutableListOf<ChatRow>()
        var day: LocalDate? = null
        var group = mutableListOf<MessageItem>()

        fun flush() {
            group.forEachIndexed { index, item ->
                rows += ChatRow.Message(
                    item = item,
                    isGroupStart = index == 0,
                    isGroupEnd = index == group.lastIndex,
                )
            }
            group = mutableListOf()
        }

        for (message in messages) {
            val messageDay = message.sentAt.atZone(zoneId).toLocalDate()
            if (messageDay != day) {
                flush()
                day = messageDay
                rows += ChatRow.Day(messageDay)
            }
            val previous = group.lastOrNull()
            if (previous != null && !belongsTogether(previous, message)) {
                flush()
            }
            group += message
        }
        flush()
        return rows
    }

    private fun belongsTogether(previous: MessageItem, message: MessageItem): Boolean {
        if (previous.me != message.me) return false
        val seconds = Duration.between(previous.sentAt, message.sentAt).seconds
        return seconds <= MAX_GAP_SECONDS
    }
}

private object EmojiText {
    fun isOnlyEmojis(text: String): Boolean {
        if (text.isBlank()) return false
        var index = 0
        var sawEmoji = false
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            when {
                codePoint == 0x200D ||
                    codePoint == 0xFE0E ||
                    codePoint == 0xFE0F ||
                    codePoint == 0x20E3 ||
                    codePoint in 0x1F3FB..0x1F3FF ||
                    codePoint == ' '.code ||
                    codePoint == '\n'.code ||
                    codePoint == '\t'.code -> Unit

                Character.getType(codePoint) == Character.OTHER_SYMBOL.toInt() -> {
                    sawEmoji = true
                }

                else -> return false
            }
            index += Character.charCount(codePoint)
        }
        return sawEmoji
    }
}
