package pw.ephmrl.bloom.sdk

sealed class BloomSdkException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class MissingStorage(cause: Throwable? = null) :
        BloomSdkException("App storage is not available.", cause)

    class ClientUnavailable :
        BloomSdkException("Failed to create the bloom root client.")

    class DatabaseKeyUnavailable(cause: Throwable? = null) :
        BloomSdkException("Failed to load the local database key.", cause)

    class MissingPayload :
        BloomSdkException("bloom root returned an empty payload.")

    class InitializationFailed(cause: Throwable) :
        BloomSdkException("Failed to initialize bloom root: ${cause.message}", cause)

    class OperationFailed(cause: Throwable) :
        BloomSdkException(cause.message ?: "Bloom SDK call failed.", cause)

    class Decoding(cause: Throwable) :
        BloomSdkException("Failed to decode a bloom root payload: ${cause.message}", cause)

    class Background(message: String) :
        BloomSdkException(message)

    companion object {


        fun isDatabaseFailure(error: Throwable): Boolean {
            val text = (error.message ?: error.toString()).lowercase()
            return text.contains("sqlite") || text.contains("schema") || text.contains("database")
        }
    }
}
