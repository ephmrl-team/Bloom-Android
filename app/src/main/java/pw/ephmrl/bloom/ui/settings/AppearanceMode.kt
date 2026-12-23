package pw.ephmrl.bloom.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import pw.ephmrl.bloom.R
import pw.ephmrl.bloom.ui.theme.BloomAccent

enum class AppearanceMode(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    System(R.string.settings_theme_system, R.drawable.ic_ios_circle_half),
    Light(R.string.settings_theme_light, R.drawable.ic_ios_sun),
    Dark(R.string.settings_theme_dark, R.drawable.ic_ios_moon),
    ;

    val storageValue: String
        get() = name.lowercase()

    companion object {
        fun from(value: String?): AppearanceMode =
            entries.firstOrNull { it.storageValue == value } ?: System
    }
}

object AppearanceStore {
    private const val PREFERENCES = "bloom_settings"
    private const val KEY_MODE = "appearance_mode"
    private const val KEY_ACCENT = "appearance_accent"
    private const val KEY_CLEAR_GLASS = "appearance_clear_glass"

    private val current = mutableStateOf(AppearanceMode.System)
    private val currentAccent = mutableStateOf(BloomAccent.Blue)
    private val clearGlass = mutableStateOf(false)
    private var preferences: SharedPreferences? = null

    val mode: State<AppearanceMode> = current
    val accent: State<BloomAccent> = currentAccent
    val isClearGlass: State<Boolean> = clearGlass

    fun initialize(context: Context) {
        val store = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        preferences = store
        current.value = AppearanceMode.from(store.getString(KEY_MODE, null))
        currentAccent.value = BloomAccent.entries.firstOrNull {
            it.name.equals(store.getString(KEY_ACCENT, null), ignoreCase = true)
        } ?: BloomAccent.Blue
        clearGlass.value = store.getBoolean(KEY_CLEAR_GLASS, false)
    }

    private fun prefs(context: Context): SharedPreferences =
        preferences ?: context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun set(context: Context, mode: AppearanceMode) {
        current.value = mode
        prefs(context).edit().putString(KEY_MODE, mode.storageValue).apply()
    }

    fun setAccent(context: Context, accent: BloomAccent) {
        currentAccent.value = accent
        prefs(context).edit().putString(KEY_ACCENT, accent.name.lowercase()).apply()
    }

    fun setClearGlass(context: Context, enabled: Boolean) {
        clearGlass.value = enabled
        prefs(context).edit().putBoolean(KEY_CLEAR_GLASS, enabled).apply()
    }
}
