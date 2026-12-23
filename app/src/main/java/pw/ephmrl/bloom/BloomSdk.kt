package pw.ephmrl.bloom

import android.content.Context
import pw.ephmrl.bloom.core.BloomLog
import pw.ephmrl.bloom.sdk.BloomApi
import pw.ephmrl.bloom.sdk.BloomClient
import pw.ephmrl.bloom.sdk.BloomConfiguration
import pw.ephmrl.bloom.sdk.MockBloomApi
import pw.ephmrl.bloom.sdk.MockScenario

object BloomSdk {
    private const val TAG = "BloomSdk"

    @Volatile
    var client: BloomApi? = null
        private set

    @Volatile
    var initializationError: Throwable? = null
        private set

    val isInitialized: Boolean get() = (client as? BloomClient)?.isInitialized == true

    @Synchronized
    fun initialize(context: Context) {
        if (client != null) return

        try {
            val configuration = BloomConfiguration.production(context.applicationContext)
            val newClient = BloomClient.create(configuration)
            newClient.initialize()
            client = newClient
            initializationError = null
            BloomLog.i(TAG, "Bloom SDK initialized")
        } catch (error: Throwable) {
            initializationError = error
            BloomLog.e(TAG, "Bloom SDK initialization failed", error)
        }
    }

    /** Debug-only mock backend selected by launch extras (`--ez mock true --es mockScenario large`). */
    @Synchronized
    fun initializeMock(scenarioName: String?) {
        if (!BuildConfig.DEBUG) return
        shutdown()
        val scenario = when (scenarioName?.lowercase()) {
            "error" -> MockScenario.Error
            "large" -> MockScenario.Large
            else -> MockScenario.Empty
        }
        client = MockBloomApi(scenario)
        initializationError = null
        BloomLog.i(TAG, "Bloom SDK mock mode enabled (${scenario.name.lowercase()})")
    }

    @Synchronized
    fun shutdown() {
        (client as? BloomClient)?.shutdown()
        client = null
    }
}
