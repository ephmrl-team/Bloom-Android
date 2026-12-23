package pw.ephmrl.bloom.sdk

import android.os.Handler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pw.ephmrl.bloom.core.BloomLog
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.internal.objects

internal const val BLOOM_TAG = "BloomClient"

internal suspend fun <T> sdkRun(block: () -> T): T = withContext(Dispatchers.IO) {
    try {
        block()
    } catch (error: BloomSdkException) {
        throw error
    } catch (error: Throwable) {
        throw BloomSdkException.OperationFailed(error)
    }
}

internal fun <T> sdkParse(bytes: ByteArray?, decoder: (JSONObject) -> T): T {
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

internal fun <T> sdkParseList(bytes: ByteArray?, decoder: (JSONObject) -> T): List<T> {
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

internal fun sdkDispatch(handler: Handler, action: () -> Unit) {
    handler.post {
        try {
            action()
        } catch (error: Throwable) {
            BloomLog.e(BLOOM_TAG, "listener callback failed", error)
        }
    }
}
