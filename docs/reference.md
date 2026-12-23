# Reference

Everything behind `AGENTS.md`: toolchain, commands, performance budgets, design tokens, testing and dependencies.

## Toolchain (this machine)

- Windows 11, AMD Ryzen 5 5600G (6C/12T), 32 GB RAM, NVIDIA RTX 3050, C: small / E: large (put Android Studio on E:).
- JDK 21 (`JAVA_HOME=C:\Program Files\Java\jdk-21`), Gradle wrapper 9.6.0, AGP 9.5.3, Kotlin 2.3.21 (Compose plugin),
  Compose BOM 2026.12.00, Material3 1.5.0, compileSdk 37.1, minSdk 33, targetSdk 37, `:materialglass` module,
  Coil 3.5.0, MaterialKolor 5.0.1, Media3 1.11.1. `verify.ps1` runs Gradle with a minimal clean PATH because the
  inherited user PATH may contain quoted fragments that break test-worker command lines.
- Android SDK `C:\Users\dikiy\AppData\Local\Android\Sdk` (`ANDROID_HOME`); `platform-tools`, `emulator`,
  `platforms/android-33`, `platforms/android-36`, `platforms/android-37.1`, `build-tools/36.1.0`, `build-tools/37.0.0`,
  `cmake/3.22.1`, `ndk/28.2.13676358`, `system-images/android-33/google_apis/x86_64`.
- Android Studio Rabbit 3 (2026.2.3.x) at `E:\Android\AndroidStudio`; AVD `Bloom_API_33` (Pixel 9, API 33, x86_64,
  6 cores, 6 GB RAM, hardware GPU). Emulator acceleration requires WHPX or AEHD (see `device-workflow.md`).
- Go 1.26.5, `gomobile`/`gobind` in `%USERPROFILE%\go\bin`; `bloom-root` SDK AAR is rebuilt with `scripts/build-sdk.sh`
  from a sibling `../bloom-root` checkout (`-target=android/arm,android/arm64,android/amd64`, `-androidapi 33`,
  `-ldflags="-s -w"`). The script also patches `modernc.org/libc` for Android x86_64 seccomp (see `README.md`).
- Ported resources: `values/strings_ios.xml` + `values-ru/strings_ios.xml` (all iOS catalog keys via
  `scripts/port_ios_strings.py`), `res/drawable/ic_ios_*.xml` + `BloomIcons` map (all iOS SVG icons via
  `scripts/port_ios_icons.py`), and `:materialglass` engine/components via `scripts/port_materialglass.py`.
- Git Bash at `C:\Program Files\Git\bin\bash.exe` for the shell scripts; PowerShell wrappers in `Scripts/*.ps1`.

## Commands

```bash
./gradlew :app:assembleDebug                 # Debug build
./gradlew :app:testDebugUnitTest             # JVM unit tests
./gradlew :app:assembleRelease               # Release build (R8 once enabled)
./Scripts/verify.sh                          # AGENTS.md length, sizes, security audit, build, unit tests
scripts/build-sdk.sh                         # rebuild app/libs/BloomRoot.aar from ../bloom-root
Scripts/run_on_emulator.ps1                  # build, install, launch on Bloom_API_33
Scripts/visual_check.ps1 screen|anim 4       # screenshot / recording contact sheet into build/
Scripts/perf_check.ps1 -Seconds 10           # gfxinfo frame stats into build/perf.txt
```

CI (`.github/workflows/ci.yml`, Ubuntu runner): file size limits, security audit, `./gradlew :app:assembleDebug`,
`./gradlew :app:testDebugUnitTest` (Debug unit tests; instrumentation tests are added when mock mode lands).

## Performance budgets

- Frame: ≤ 16.6 ms at 60 Hz steady; janky frames < 5% of frames; p95 frame time ≤ 16.6 ms in scrolling and glass
  screens; no missed vsync bursts during list flings.
- No main-thread task ≥ 250 ms (StrictMode + JankStats); cold start baseline recorded, no regression > 10%.
- No unbounded memory growth or leaks during a 60 s scroll; offscreen glass layers bounded per scope.
- Measure Release builds without a debugger on `Bloom_API_33` (same AVD, same snapshot) and record numbers in the task
  report. Glass changes need before/after numbers (see `glass.md`).
- Compose specifics: no sorting/filtering/formatting in composition (`remember`/state holders/`derivedStateOf`); stable
  keys in `LazyColumn`; `@Immutable`/`@Stable` models; pass lambdas and values, not whole state holders; read state in
  the draw phase (`graphicsLayer` lambda, `Modifier.offset { }`); avoid `SubcomposeLayout` in lists; decode/downsample
  images off the main thread (Coil); Baseline Profiles + startup profile once perf work starts; R8 in Release.

## Material 3 Expressive (material3 1.5.0)

- Components: `ButtonGroup` (adaptive width squish via `Modifier.animateWidth(compressionLimit)`), `SplitButton`,
  `ToggleButton`/`ElevatedToggleButton`/`FilledTonalToggleButton`/`OutlinedToggleButton` (shape-morphing selection),
  expressive `TextField`/`OutlinedTextField` (`TextFieldDefaults.roundedShape`, `tonalColors()`,
  `TextFieldLabelPosition.Inside/Cutout`), shape-morphing chips, `SelectableDropdownMenuItem`/`CheckableDropdownMenuItem`,
  `VibrantTimePickerDialog`, `ScrollField`, static `Sheet` + `Scrim`, `WavyLinearProgressIndicator`/
  `WavyCircularProgressIndicator`, `LoadingIndicator`/`ContainedLoadingIndicator`, `FloatingToolbar`/
  `HorizontalFloatingToolbar`, expressive/segmented `ListItem`, experimental `AppBarWithSearch`, expanded search bars,
  `Carousel`, `MaterialShapes` (35 `RoundedPolygon` shapes with `toShape()`/`toPath()`).
- Theming: expressive color scheme/theming APIs from `androidx.compose.material3` (verify exact symbol in the pinned
  version before use), `MaterialTheme.motionScheme` (replaces deprecated `LocalMotionScheme`), `LocalMaterialTheme`,
  typography overloads with `defaultFontFamily`. Material components already use `MotionScheme` (since 1.4.0).
- Icons: `androidx.compose.material.icons` is deprecated in latest M3; use custom vector drawables (`res/drawable/ic_*.xml`,
  ported from the iOS asset catalog). Never add `material-icons-extended`.
- MaterialGlass sits on top for floating glass surfaces only (see `glass.md`); everything else is stock expressive M3.

## Theme tokens (`ui/theme/`)

Spacing (dp): `xxs=2`, `micro=6`, `xs=4`, `sm=8`, `md=12`, `lg=16`, `xl=20`, `xxl=24`, `xxxl=28`, `modal=40`.
Radii (dp): `xxs=8`, `xs=12`, `sm=16`, `md=20`, `lg=24`, `xl=28`, `xxl=32`, `xxxl=42`, `composer=22`, `full=999`.
Border width: `md=0.85 dp`. Typography: `toolbarTitle` 17 sp semibold rounded, `barCenter` 22 sp;
`chatListTitle` 18 sp bold rounded with 23 dp leading icon and 6 dp gap; profile header: avatar 120 dp, action 52 dp,
action icon 32 dp, island 95×32 dp, gooeyness 30, end fade 0.05, overscroll scale 0.16 / distance 120 dp, name 26 sp
semibold.

Colors (light / dark hex): `background` FFFFFF/000000, `secondaryBackground` F2F2F7/1C1C1E, `linkPreviewBackground`
+10% shift, `profileBackground` F2F2F7/000000, `text` 000000/FFFFFF, `grayBackground` F1F1F4/000000,
`secondaryText` 00000080/FFFFFF80, `switcher` D7D7DB/595959, `pressable` D7D6DC/333333, `sectionForeground`
FFFFFF/1B1B1D, `foreground` F1F1F4/1B1B1D, `settingsBackground` F1F1F4/000000, `settingsCard` FFFFFF/1C1C1E,
`foregroundTransparent` 0000001C/FFFFFF1C, `indicator` 0000001A/FFFFFF26, `border` 0000000D/FFFFFF17, `shadow` black
8%/clear, `menuBackdrop` black, `liftedShadow` black 22%/55%, accents `blue` 42A1FF, `accentOrange` FFB752,
`accentRed` F44343, `accentPurple` AF52DE, `accentGreen` 34C759, `accentCyan` 30B0C7, `accentPink` C47FE6,
`orange` FF531B, `green` 1AFF7A, `pink` FF1A45, `yellow` FF901A, `cyan` 28A8E9, `purple` A41AFF, `red` EE362B,
`gray` 8C8C8C. Backdrop colors: 50% of each accent, `glassBackdrop` pressable 55%, `glassTint` pressable 30%.
Material roles (`primary`, `onPrimary`, `surface`, ...) are derived from the accent picker; expressive M3 roles and
shape/motion tokens stay in `MaterialTheme`.

## Settings design tokens (adapted from iOS pt → dp)

Background `settingsBackground`, cards `settingsCard`; 16 dp top/bottom margins, 16 dp horizontal padding, card radius
28 dp (`radius.xl`) with 16 dp inner padding, section spacing 24 dp, caption spacing 10 dp, 4 dp name/subtitle gap.
Type scale: section headers 17 sp semibold rounded secondary, rows 17 sp rounded, values 16 sp, captions 15 sp medium,
card titles 20 sp bold, action buttons 18 sp semibold, keys 16 sp monospaced. Rows: `SettingsRow` inside `SettingsCard`
with divider, 12/16 dp insets, 30 dp icon badge, 16 dp gap; `SettingsRowLink` navigates directly; colored badges are
WebP/vector icons; the main Settings header reuses profile components (gooey avatar, floating name, QR leading);
primary action buttons full width 52 dp tall; key rows 52 dp with 24 dp copy icon. Modular cards: `SettingsCard`,
`SettingsDivider`, `SettingsRow`, `SettingsRowLink`, `StorageHeroCard`, `StorageProgressCard`. Routes: main, QR sheet,
storage hub (cloud + local), server status.

## MaterialGlass tokens

Defaults from upstream `docs/appearance.md`: extrusion 6 dp, bevel width 20 dp, strength 100, aberration 32, blur
radius 2 dp (1 dp over video); sizes/gaps/springs per component `Defaults` objects; app-level `BloomTheme.glass` maps
these plus the clear-glass setting. Full rules in `glass.md`.

## Testing

- JVM unit tests (`app/src/test/`) with JUnit4 + `kotlinx-coroutines-test`; deterministic, < 100 ms each, no network,
  no real Keystore, no real clock/randomness — inject a `BloomApi` fake/`TestDispatcher`.
- UI tests (`app/src/androidTest/`, Compose test) use `testTag` identifiers and the mock backend; run on `Bloom_API_33`.
- Coverage target ≥ 80% of new non-UI logic (models, state holders, parsers, storage wrappers, formatters).
- Tests for security-sensitive code: Keystore encrypt/decrypt roundtrip and tamper failure, mnemonic validation,
  hostile JSON decoding (bounded sizes, missing fields), no secrets in `BloomLog` output, `BloomStorage` key retention
  across logout.
- Add tests only when asked or for a bug fix (bug fixes ship a regression test). Never `Thread.sleep` in tests; use
  virtual time or `eventually` polling.

## Git and dependencies

- Commit messages: single-line English imperative, capitalized, ≤ 72 chars, no period, no Conventional Commits, no
  ticket; body only for reason/verification/before-after/not verified.
- Prefer platform APIs (Compose, Material3, coroutines, Keystore, Photo Picker, Media3 when media lands). A new
  dependency needs maintainer approval, a version range, a GPLv3-compatible license and a note on data access.
  Already approved for the parity plan: Coil 3.5.0 (+coil-network-okhttp), MaterialKolor 5.0.1, Media3 1.11.1
  (ExoPlayer + UI Compose), MaterialGlass engine (MIT, vendored as `:materialglass`). No Firebase.
- Don't commit `build/`, `.gradle/`, `local.properties`, `*.apk`, `*.aab`, IDE files. Update `README.md` when behavior
  or setup changes.

## Docs index

`AGENTS.md` (rules) · `docs/animations.md` · `docs/navigation.md` · `docs/security.md` · `docs/device-workflow.md` ·
`docs/glass.md` · `docs/parity-plan.md` (roadmap and estimates) · `../bloom-root` (Go SDK) · `../Bloom-iOS` (reference
implementation and `docs/reference.md` with iOS budgets).
