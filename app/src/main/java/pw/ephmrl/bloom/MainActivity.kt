package pw.ephmrl.bloom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import pw.ephmrl.bloom.ui.RootScreen
import pw.ephmrl.bloom.ui.settings.AppearanceMode
import pw.ephmrl.bloom.ui.settings.AppearanceStore
import pw.ephmrl.bloom.ui.theme.BloomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppearanceStore.initialize(applicationContext)
        if (intent.getBooleanExtra("mock", false)) {
            BloomSdk.initializeMock(intent.getStringExtra("mockScenario"))
        }
        enableEdgeToEdge()
        setContent {
            val mode = AppearanceStore.mode.value
            val darkTheme = when (mode) {
                AppearanceMode.System -> isSystemInDarkTheme()
                AppearanceMode.Light -> false
                AppearanceMode.Dark -> true
            }
            BloomTheme(darkTheme = darkTheme) {
                RootScreen()
            }
        }
    }
}
