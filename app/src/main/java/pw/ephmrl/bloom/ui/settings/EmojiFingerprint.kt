package pw.ephmrl.bloom.ui.settings

import java.security.MessageDigest

object EmojiFingerprint {
    private const val LENGTH = 5

    private val palette = listOf(
        "🌊", "🍒", "🥑", "📷", "🧬", "🌙", "🔥", "🌈",
        "🍀", "🐙", "🍉", "🎲", "🦋", "🌵", "🍋", "🐳",
        "🎈", "🍄", "🪐", "🐝", "🌻", "🍇", "🦊", "🎧",
        "🪁", "🧊", "🍑", "🐬", "🎯", "🦉", "🍩", "🪴",
    )

    fun emojis(keys: List<String>): List<String> {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(keys.joinToString("|").toByteArray(Charsets.UTF_8))
        val indices = mutableListOf<Int>()
        for (byte in digest) {
            var index = (byte.toInt() and 0xFF) % palette.size
            while (indices.contains(index)) {
                index = (index + 1) % palette.size
            }
            indices += index
            if (indices.size == LENGTH) break
        }
        return indices.map { palette[it] }
    }
}
