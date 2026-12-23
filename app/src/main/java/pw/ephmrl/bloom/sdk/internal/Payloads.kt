package pw.ephmrl.bloom.sdk.internal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pw.ephmrl.bloom.sdk.BloomSdkException

/** Strict, bounded decoding helpers shared by SDK wrappers. */
internal fun <T> decodeObject(bytes: ByteArray?, decoder: (JSONObject) -> T): T {
    val json = try {
        BloomJson.objectFrom(bytes)
    } catch (error: Throwable) {
        throw BloomSdkException.Decoding(error)
    } ?: throw BloomSdkException.MissingPayload()
    return try {
        decoder(json)
    } catch (error: Throwable) {
        throw BloomSdkException.Decoding(error)
    }
}

internal fun <T> decodeList(bytes: ByteArray?, decoder: (JSONObject) -> T): List<T> {
    val array = try {
        BloomJson.arrayFrom(bytes)
    } catch (error: Throwable) {
        throw BloomSdkException.Decoding(error)
    } ?: return emptyList()
    return try {
        array.objects().map(decoder)
    } catch (error: Throwable) {
        throw BloomSdkException.Decoding(error)
    }
}

/** Runs a blocking Go call on the IO dispatcher and normalizes failures. */
internal suspend fun <T> sdkCall(block: () -> T): T = withContext(Dispatchers.IO) {
    try {
        block()
    } catch (error: BloomSdkException) {
        throw error
    } catch (error: Throwable) {
        throw BloomSdkException.OperationFailed(error)
    }
}
