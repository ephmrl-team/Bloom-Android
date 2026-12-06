package pw.ephmrl.bloom

import android.content.Context
import android.util.Log
import pw.ephmrl.bloom.sdk.BloomClient
import pw.ephmrl.bloom.sdk.BloomConfiguration

object BloomSdk {
    private const val TAG = "BloomSdk"

    @Volatile
    var client: BloomClient? = null
        private set

    @Volatile
    var initializationError: Throwable? = null
        private set

    val isInitialized: Boolean get() = client?.isInitialized == true

    @Synchronized
    fun initialize(context: Context) {
        if (client != null) return

        try {
            val configuration = BloomConfiguration.production(context.applicationContext)
            val newClient = BloomClient.create(configuration)
            newClient.initialize()
            client = newClient
            initializationError = null
            Log.i(TAG, "Bloom SDK initialized at ${configuration.storagePath}")
        } catch (error: Throwable) {
            initializationError = error
            Log.e(TAG, "Bloom SDK initialization failed", error)
        }
    }

    @Synchronized
    fun shutdown() {
        client?.shutdown()
        client = null
    }
}
