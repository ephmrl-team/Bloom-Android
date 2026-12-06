package pw.ephmrl.bloom

import android.app.Application

class BloomApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BloomSdk.initialize(this)
    }
}
