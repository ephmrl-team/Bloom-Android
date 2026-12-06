package pw.ephmrl.bloom

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import pw.ephmrl.bloom.sdk.BloomSdkException

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val status = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.BLACK)
        }
        val details = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(12), 0, 0)
            movementMethod = ScrollingMovementMethod()
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.WHITE)
            addView(status)
            addView(details)
        }
        setContentView(root)
        render(status, details)
    }

    private fun render(status: TextView, details: TextView) {
        val client = BloomSdk.client
        when {
            client != null -> {
                status.text = getString(R.string.sdk_initialized)
                details.text = buildString {
                    appendLine(getString(R.string.sdk_storage, client.configuration.storagePath))
                    appendLine(getString(R.string.sdk_log, client.logFilePath()))
                    appendLine(
                        getString(
                            R.string.sdk_websocket,
                            client.isWebSocketConnected().toString(),
                        ),
                    )
                    appendLine()
                    append(getString(R.string.sdk_usage_hint))
                }
            }

            BloomSdk.initializationError != null -> {
                status.text = getString(R.string.sdk_init_failed)
                details.text = buildString {
                    appendLine(BloomSdk.initializationError?.message)
                    appendLine()
                    append(getString(R.string.sdk_failure_hint))
                }
            }

            else -> {
                status.text = getString(R.string.sdk_not_initialized)
                details.text = getString(R.string.sdk_not_initialized_detail)
            }
        }

        val error = BloomSdk.initializationError
        if (error is BloomSdkException) {
            details.append("\n\n${error::class.simpleName}: ${error.message}")
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
