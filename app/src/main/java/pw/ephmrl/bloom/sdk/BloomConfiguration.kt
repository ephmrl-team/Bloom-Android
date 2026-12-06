package pw.ephmrl.bloom.sdk

import android.content.Context
import pw.ephmrl.bloom.sdk.storage.BloomStorage

class BloomConfiguration(
    val baseUrl: String,
    val websocketUrl: String,
    val storagePath: String,
    val encryptionKey: ByteArray,
) {
    init {
        require(encryptionKey.size == ENCRYPTION_KEY_LENGTH) {
            "encryptionKey must be $ENCRYPTION_KEY_LENGTH bytes, got ${encryptionKey.size}"
        }
    }

    companion object {
        const val PRODUCTION_BASE_URL = "https://api.thebloom.pw"
        const val PRODUCTION_WEBSOCKET_URL = "wss://api.thebloom.pw/ws"
        private const val ENCRYPTION_KEY_LENGTH = 32

        fun production(context: Context): BloomConfiguration = BloomConfiguration(
            baseUrl = PRODUCTION_BASE_URL,
            websocketUrl = PRODUCTION_WEBSOCKET_URL,
            storagePath = BloomStorage.databaseDirectory(context).absolutePath,
            encryptionKey = BloomStorage.databaseKey(context),
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BloomConfiguration) return false
        return baseUrl == other.baseUrl &&
            websocketUrl == other.websocketUrl &&
            storagePath == other.storagePath &&
            encryptionKey.contentEquals(other.encryptionKey)
    }

    override fun hashCode(): Int {
        var result = baseUrl.hashCode()
        result = 31 * result + websocketUrl.hashCode()
        result = 31 * result + storagePath.hashCode()
        result = 31 * result + encryptionKey.contentHashCode()
        return result
    }

    override fun toString(): String =
        "BloomConfiguration(baseUrl=$baseUrl, websocketUrl=$websocketUrl, storagePath=$storagePath)"
}
