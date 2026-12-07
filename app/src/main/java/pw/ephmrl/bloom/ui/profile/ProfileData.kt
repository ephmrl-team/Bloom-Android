package pw.ephmrl.bloom.ui.profile

import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.ui.settings.EmojiFingerprint
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val memberSinceFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())
        .withZone(ZoneId.systemDefault())

internal fun profileDisplayName(user: User, fallback: String): String =
    user.displayName?.takeIf { it.isNotBlank() }
        ?: user.username.takeIf { it.isNotBlank() }
        ?: fallback

internal fun profileUsername(user: User): String? =
    user.username.takeIf { it.isNotBlank() }

internal fun profileDescription(user: User, fallback: String): String =
    user.description?.takeIf { it.isNotBlank() } ?: fallback

internal fun profileMemberSince(user: User, fallback: String): String =
    user.date?.let(memberSinceFormatter::format) ?: fallback

internal fun profileFingerprint(user: User): List<String> {
    val keys = listOf(
        user.mlKem768PublicKey,
        user.x448PublicKey,
        user.ed448PublicKey,
    ).filter { it.isNotBlank() }
    return if (keys.isEmpty()) emptyList() else EmojiFingerprint.emojis(keys)
}
