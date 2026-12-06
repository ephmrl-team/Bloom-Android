package pw.ephmrl.bloom.ui.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import pw.ephmrl.bloom.R

enum class AppearanceMode(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    System(R.string.settings_theme_system, R.drawable.ic_system),
    Light(R.string.settings_theme_light, R.drawable.ic_sun),
    Dark(R.string.settings_theme_dark, R.drawable.ic_moon),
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
    private const val KEY = "appearance_mode"

    private val current = mutableStateOf(AppearanceMode.System)
    private var preferences: SharedPreferences? = null

    val mode: State<AppearanceMode> = current

    fun initialize(context: Context) {
        val store = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        preferences = store
        current.value = AppearanceMode.from(store.getString(KEY, null))
    }

    fun set(context: Context, mode: AppearanceMode) {
        current.value = mode
        val store = preferences
            ?: context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        store.edit().putString(KEY, mode.storageValue).apply()
    }
}
