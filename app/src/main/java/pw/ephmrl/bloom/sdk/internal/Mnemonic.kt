package pw.ephmrl.bloom.sdk.internal

import java.security.MessageDigest
import java.text.Normalizer

internal object Mnemonic {
    private const val WORD_COUNT = 12
    private const val BITS_PER_WORD = 11
    private const val ENTROPY_BYTES = 16

    private val words: List<String> = MnemonicWords.words

    private val indices: Map<String, Int> = words.withIndex().associate { it.value to it.index }

    fun normalize(word: String): String =
        Normalizer.normalize(word, Normalizer.Form.NFKD).trim().lowercase()

    fun normalizePhrase(phrase: String): List<String> =
        phrase.split(Regex("\\s+")).filter { it.isNotBlank() }.map(::normalize)

    fun isValid(phrase: String): Boolean = runCatching { rawKey(phrase) }.isSuccess

    fun rawKey(phrase: String): String {
        val trimmed = phrase.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Recovery phrase is empty")

        if (!trimmed.contains(Regex("\\s"))) {
            val key = trimmed.lowercase()
            require(key.length % 2 == 0 && key.all { it.isHexDigit() }) {
                "Recovery key is invalid"
            }
            return key
        }

        val normalized = normalizePhrase(trimmed)
        require(normalized.size == WORD_COUNT) { "Recovery phrase must contain 12 words" }

        val bits = BooleanArray(WORD_COUNT * BITS_PER_WORD)
        normalized.forEachIndexed { position, word ->
            val index = indices[word] ?: throw IllegalArgumentException("Unknown word: $word")
            repeat(BITS_PER_WORD) { offset ->
                bits[position * BITS_PER_WORD + offset] =
                    ((index shr (BITS_PER_WORD - 1 - offset)) and 1) == 1
            }
        }

        val entropy = ByteArray(ENTROPY_BYTES)
        repeat(ENTROPY_BYTES * 8) { bit ->
            if (bits[bit]) {
                entropy[bit / 8] = (entropy[bit / 8].toInt() or (1 shl (7 - bit % 8))).toByte()
            }
        }

        val hash = sha256(entropy)
        val checksumBits = entropy.size * 8 / 32
        repeat(checksumBits) { bit ->
            val expected = ((hash[bit / 8].toInt() shr (7 - bit % 8)) and 1) == 1
            require(bits[entropy.size * 8 + bit] == expected) { "Recovery phrase checksum is invalid" }
        }

        return entropy.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    fun phrase(rawKey: String): String {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Recovery key is empty")

        if (trimmed.contains(Regex("\\s"))) {
            return normalizePhrase(trimmed).joinToString(" ")
        }

        val entropy = hexToBytes(trimmed)
        require(entropy.isNotEmpty()) { "Recovery key is invalid" }
        return phrase(entropy)
    }

    fun phrase(entropy: ByteArray): String {
        require(entropy.isNotEmpty()) { "Entropy is empty" }
        val checksumBits = entropy.size * 8 / 32
        require(checksumBits > 0) { "Entropy is too short" }

        val hash = sha256(entropy)
        val totalBits = entropy.size * 8 + checksumBits
        require(totalBits % BITS_PER_WORD == 0) { "Entropy length is invalid" }

        val result = ArrayList<String>(totalBits / BITS_PER_WORD)
        repeat(totalBits / BITS_PER_WORD) { wordIndex ->
            var index = 0
            repeat(BITS_PER_WORD) { offset ->
                val bitIndex = wordIndex * BITS_PER_WORD + offset
                val bit = if (bitIndex < entropy.size * 8) {
                    bitAt(entropy, bitIndex)
                } else {
                    bitAt(hash, bitIndex - entropy.size * 8)
                }
                index = (index shl 1) or if (bit) 1 else 0
            }
            result.add(words[index])
        }
        return result.joinToString(" ")
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0 && hex.all { it.isHexDigit() }) { "Recovery key is invalid" }
        return ByteArray(hex.length / 2) { index ->
            hex.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }

    private fun sha256(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)

    private fun bitAt(bytes: ByteArray, index: Int): Boolean =
        ((bytes[index / 8].toInt() shr (7 - index % 8)) and 1) == 1

    private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f'
}
