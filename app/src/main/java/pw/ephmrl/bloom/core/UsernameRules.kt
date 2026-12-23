package pw.ephmrl.bloom.core

/** Validation rules mirrored from the iOS UsernameRules. */
object UsernameRules {
    const val MIN_USERNAME_LENGTH = 3
    const val MAX_USERNAME_LENGTH = 32
    const val MAX_DISPLAY_NAME_LENGTH = 64
    const val MAX_DESCRIPTION_LENGTH = 300
    private val usernameRegex = Regex("^[a-z0-9_]{$MIN_USERNAME_LENGTH,$MAX_USERNAME_LENGTH}$")

    fun normalizeUsername(raw: String): String = raw.trim().lowercase().removePrefix("@")

    fun isValidUsername(raw: String): Boolean = usernameRegex.matches(normalizeUsername(raw))

    fun isValidDisplayName(raw: String): Boolean =
        raw.trim().length in 1..MAX_DISPLAY_NAME_LENGTH

    fun isValidDescription(raw: String): Boolean = raw.length <= MAX_DESCRIPTION_LENGTH
}
