package pw.ephmrl.bloom.core

import android.util.Log
import pw.ephmrl.bloom.BuildConfig

/**
 * Central logger. Verbose logging is debug-only; secrets must never reach any log call.
 * Never pass recovery phrases, keys, tokens or message content as metadata.
 */
object BloomLog {
    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) Log.i(tag, message)
    }

    fun i(tag: String, message: String) = Log.i(tag, message)

    fun w(tag: String, message: String, error: Throwable? = null) {
        if (error == null) Log.w(tag, message) else Log.w(tag, message, error)
    }

    fun e(tag: String, message: String, error: Throwable? = null) {
        if (error == null) Log.e(tag, message) else Log.e(tag, message, error)
    }
}
