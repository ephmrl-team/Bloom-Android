package pw.ephmrl.bloom.ui.settings

import androidx.annotation.StringRes
import pw.ephmrl.bloom.R

enum class SettingsRoute(@param:StringRes val titleRes: Int) {
    Profile(R.string.settings_profile_title),
    RecoveryPhrase(R.string.settings_recovery_phrase_title),
    EncryptionKeys(R.string.settings_encryption_keys_title),
    Appearance(R.string.settings_appearance_title),
    Storage(R.string.settings_storage_title),
    About(R.string.settings_about_title),
}
