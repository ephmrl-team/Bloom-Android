# AGENTS.md вЂ” Bloom Android

Rules for agents working here вЂ” hard rules unless marked "prefer". Deeper notes live in `docs/` (`docs/reference.md`):

## Where to look first
`docs/animations.md` (Material 3 Expressive motion, MaterialGlass, keyboard, composer) в†’ `docs/navigation.md` (screens, routes, chrome)
`docs/security.md` (mnemonic, Keystore, logging) в†’ `docs/device-workflow.md` (emulator, screenshots, frame timing)
`docs/glass.md` (MaterialGlass engine rules and performance rework) в†’ `docs/parity-plan.md` (iOS feature parity roadmap)

## Project
- Android 13+ (API 33) phone messenger, Kotlin + Jetpack Compose only. Namespace `pw.ephmrl.bloom`, applicationId
  `pw.ephmrl.bloom.android`, single module `:app` (plus the vendored `:materialglass` library module). No XML layouts,
  no Fragments, no Views except Compose interop.
- UI is Material 3 Expressive (`androidx.compose.material3` 1.5.0+, `MaterialTheme.motionScheme`, expressive components,
  `MaterialShapes`); glass surfaces come only from the vendored MaterialGlass engine (`:materialglass`).
- State: `@Stable` state holders exposing `StateFlow`/Compose state, collected with `collectAsStateWithLifecycle()`;
  no business logic, sorting or formatting inside composables. Side effects live in `LaunchedEffect`/state holders.
- Navigation: one `Router` (`ui/navigation/Router.kt`) with a single `NavHost`/route switch; Settings owns its nested
  `SettingsRoute` stack. No other navigation mechanism; no ad-hoc `mutableStateOf<Screen>` stacks in composables.
- SDK boundary: UI and state holders use `pw.ephmrl.bloom.sdk.BloomClient` only; never touch generated Go types
  (`client.*`) or the `BloomRoot.aar` binary directly. The SDK is a trust boundary: strict decode via
  `sdk/internal/BloomJson`, bounded sizes, log decode failures. Rebuild the AAR only with `scripts/build-sdk.sh`.
- Sources live under `app/src/main/java/pw/ephmrl/bloom/`; Gradle picks up new files automatically. Scripts live in
  `scripts/` (CI-facing shell) and `Scripts/` (local Windows wrappers); artefacts go to `build/` (git-ignored).

## Code style
- One primary type per file, named after the file. Features in `ui/<feature>/`, shared UI in `ui/components/`, theme
  tokens in `ui/theme/`, extensions in `<Type>+<Purpose>.kt`; shared models in `sdk/model/` or `core/`.
- Limits: file в‰¤ 250 lines (soft 150), type в‰¤ 200, function в‰¤ 40 (soft 25), composable body в‰¤ 50 (soft 30),
  parameters в‰¤ 6 (soft 4), nesting в‰¤ 4. Extract a composable or helper instead of growing a file.
- 4-space indent, в‰¤ 120 columns, no trailing whitespace. `private` by default, `val` over `var`, early returns,
  no commented-out code except deliberately parked feature stubs.
- No `println(`, `print(`, `System.out`, `Log.d`, `Log.v`; use `BloomLog` (`core/BloomLog.kt`) for warnings/errors and
  never log user data, message content, tokens, keys or the mnemonic. No `!!`, no silent `catch (_: Throwable) {}`,
  no `TODO()` outside parked stubs/tests.
- Icons are custom `res/drawable/ic_*.xml` vector drawables ported from the iOS asset catalog; never draw or generate
  an icon, never add `material-icons-extended` (MaterialGlass imports must be migrated). Ask before adding a new icon.
  Icon-only buttons: 48Г—48 dp touch target, 24 dp icon (28 dp in primary toolbars), `contentDescription` set.
- Colors, spacing, radii, typography, motion specs and glass appearance come from `BloomTheme` (`ui/theme/`) and
  `MaterialTheme` roles. No literal colors or magic spacing in composables вЂ” add a token when one is missing.
- User-facing strings go into `res/values/strings.xml` (en) and `res/values-ru/strings.xml` (ru); no hardcoded
  literals in new code.
- Material 3 Expressive first: use expressive components, `MaterialShapes` shape morphs, `MaterialTheme.motionScheme`
  springs and ButtonGroup/FloatingToolbar behavior before writing custom drawing; custom motion only per `docs/animations.md`.

## Security
- Never log, print or paste secrets; no plaintext credentials in SharedPreferences, files, clipboard or backups.
- Secrets are encrypted with AndroidKeyStore AES-256-GCM (`BloomStorage`); never rename prefs names, aliases or keys
  without a migration plan. `android:allowBackup="false"` and cleartext traffic stay off.
- Recovery phrase reveal is gated by `BiometricPrompt` (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`); secret screens set
  `FLAG_SECURE` and cover content when backgrounded. Do not claim protections the code does not implement.
- No new permissions, SDKs, endpoints, Firebase or telemetry without asking first. Manifest permissions stay
  INTERNET + ACCESS_NETWORK_STATE until a feature needs more.

## Scope and tests
- Touch only the files the task needs. No drive-by refactors, renames or reformatting.
- Add tests only when asked or for a bug fix (bug fixes ship a regression test); JUnit + `kotlinx-coroutines-test`,
  fakes behind a `BloomApi` interface, no real network/clock/randomness. Compose UI tests use `testTag` identifiers.
- Never change applicationId, minSdk (33), targetSdk/compileSdk, AGP/Kotlin or dependency versions unless asked.

## Git
- **Run `git commit` or `git push` only when the maintainer explicitly asks in the current task.** Never
  `git push --force`, rewrite history or discard work you did not create.

## Autonomous pipeline вЂ” run it yourself on every task
1. Read the `docs/*.md` above, then the target files. Edit only what the task needs.
2. Run `Scripts/verify.ps1` on Windows (or `./Scripts/verify.sh` in Git Bash / CI): AGENTS.md length, file sizes,
   security audit, Debug build, unit tests. Fix every failure until it exits 0.
3. Changed UI, layout or animation в†’ install on the API 33 emulator (`Scripts/run_on_emulator.ps1`), run
   `Scripts/visual_check.ps1 screen` (or `anim 4`), inspect the PNG, fix clear defects. Two iterations at most.
   For glass/motion work also run `Scripts/perf_check.ps1` and compare against the budgets in `docs/reference.md`.
4. Report changed files, the result of each command, what was not verified, whether `README.md` changed.

**No physical device required locally** вЂ” the API 33 emulator is the reference target; CI runs JVM unit tests on Ubuntu.
