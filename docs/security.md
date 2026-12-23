# Security

Read this before touching the mnemonic, Keystore, logging, storage or anything that shows secret material.

## Secrets

- The mnemonic, derived keys, tokens, decrypted message bodies and the local database key never go into logs,
  analytics, crash reports, plaintext `SharedPreferences`, files or the general clipboard.
- `BloomStorage` (`sdk/storage/BloomStorage.kt`) is the local credential store. It keeps ciphertext in the private
  `bloom_sdk` preferences, encrypted with AES-256-GCM under an AndroidKeyStore key with alias `bloom_root_db_key`
  (`setKeySize(256)`, GCM, no padding, random 12-byte IV prepended). Keystore keys are non-exportable and not backed up.
- The database key is deliberately kept on logout: deleting it while the encrypted database is still on disk leaves
  the next launch unable to open it. Logout clears SDK credentials through `BloomClient.clearCredentials()` but keeps
  the database key. Recovery key storage stays in the same encrypted preferences for now; there is no cross-device
  sync on Android yet — do not add backup or sync without a maintainer decision.
- Do not rename the `bloom_sdk` preferences file, the `db_encryption_key`/`recovery_key` entries or the
  `bloom_root_db_key` alias without a migration plan — it silently logs every user out and orphans the database.
- `android:allowBackup="false"`, `dataExtractionRules` and `fullBackupContent="false"` stay as they are. No plaintext
  credentials, no world-readable files, no external storage for message data.
- Copying keys, the recovery phrase or message text to the clipboard must mark the clip as sensitive
  (`ClipDescription.EXTRA_IS_SENSITIVE`) on API 33+ and show the system toast; prefer not to offer clipboard copy for
  the recovery phrase at all.

## Screens with secret material

- Recovery phrase and encryption-key screens set `WindowManager.LayoutParams.FLAG_SECURE` while visible (prevents
  screenshots and recents thumbnails) and cover their content when the activity is stopped
  (`Lifecycle.Event.ON_STOP` → blur/placeholder overlay that does not consume touches). Keep this on any new screen
  that renders a mnemonic, a key or private message content.
- Recovery phrase reveal in Settings is gated by `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL`
  (biometric with device credential fallback; proceed when the device has neither enrolled). The app itself is not
  biometrically locked. Do not describe it as app-wide biometric protection and do not add an `isUnlocked` flag as a
  substitute for Keystore auth-bound keys if an app-wide lock is added later.
- Mnemonic inputs disable autocorrect, spell-checking, suggestions and personalized learning (`KeyboardOptions`,
  `PlatformImeOptions`/`imeAction`), use ASCII input, and clear their state when the screen is disposed. Do not keep
  the phrase in `rememberSaveable` or in a `ViewModel` that outlives the screen.
- Screen capture protection is per-window and must be cleared when leaving the secret screen; do not set `FLAG_SECURE`
  on the whole activity permanently unless the whole app becomes secret-only.

## Logging

- Use `BloomLog` (`core/BloomLog.kt`), a thin wrapper over `android.util.Log` that only emits in debug builds for
  verbose levels and always redacts caller-supplied metadata. Secrets are never interpolated, not even in debug.
- User data (names, usernames, message content, IDs where not needed, file paths) is never logged at info level or
  above. Log decode failures with the exception type/status only, never the payload.
- No `println(`, no `print(`, no `System.out`, no `Log.d`/`Log.v` in app code — `Scripts/security-audit.sh` fails the
  build on them, on secret-looking literals, on `allowBackup="true"`, on `usesCleartextTraffic="true"` and on
  `FLAG_SECURE`-less secret screens flagged by review.

## Boundaries

- Everything that comes back from `BloomRoot` (chats, users, messages, media JSON) is untrusted: decode with strict
  models (`sdk/internal/BloomJson`), bound sizes/counts, and log decode failures instead of swallowing them.
- Cleartext traffic stays off (`networkSecurityConfig`/`usesCleartextTraffic="false"`); only `https://api.thebloom.pw`
  and `wss://api.thebloom.pw/ws` are configured. No new permission, SDK, endpoint, Firebase or telemetry without
  maintainer approval.
- Do not weaken Keystore or biometric handling, do not log keystore exceptions with payloads, and do not claim
  protections the code does not implement.
