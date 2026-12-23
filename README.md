# Bloom for Android

Android 13+ (API 33) client for Bloom, built with Kotlin, Jetpack Compose, Material 3 Expressive and a reworked MaterialGlass engine.

## Status

Planning and tooling stage. The app module still contains the original early Android UI; the feature parity plan is in [`docs/parity-plan.md`](docs/parity-plan.md).

## Docs

- [`AGENTS.md`](AGENTS.md) — rules for agents and contributors
- [`docs/parity-plan.md`](docs/parity-plan.md) — iOS → Android feature parity plan
- [`docs/animations.md`](docs/animations.md) — motion and MaterialGlass rules
- [`docs/glass.md`](docs/glass.md) — MaterialGlass port and optimization requirements
- [`docs/navigation.md`](docs/navigation.md) — routing and chrome
- [`docs/security.md`](docs/security.md) — secrets, storage and logging
- [`docs/device-workflow.md`](docs/device-workflow.md) — emulator, capture and performance checks
- [`docs/reference.md`](docs/reference.md) — toolchain, tokens, testing and budgets

## Toolchain

- Android SDK: `C:\Users\dikiy\AppData\Local\Android\Sdk` (platforms 33/36/37.1, build-tools 36.1.0/37.0.0, NDK 28.2.13676358)
- Android Studio: `E:\Android\android-studio`
- AVD: `Bloom_API_33` (Pixel 9, Android 13, x86_64, WHPX)
- JDK 21, Gradle wrapper 9.6.0
- Go 1.26.5 + gomobile for rebuilding `app/libs/BloomRoot.aar`

## Commands

```powershell
./scripts/run_on_emulator.ps1        # build, install and launch on Bloom_API_33
./scripts/visual_check.ps1 screen    # screenshot into build/visual
./scripts/visual_check.ps1 anim 4    # 4s recording + contact sheet
./scripts/perf_check.ps1 -Seconds 10 # gfxinfo summary into build/perf.txt
./scripts/verify.ps1                 # AGENTS size, file sizes, security audit, build, tests
```

Rebuild the native SDK after updating `../bloom-root`:

```bash
./scripts/build-sdk.sh
```

The script rebuilds `BloomRoot.aar` with `-androidapi 33` and applies `scripts/patch-libc-android.py` to `modernc.org/libc` (routes legacy `lstat`/`stat`/`unlink`/`rmdir`/`rename`/`mkdir`/`chmod`/`chown`/`access` syscalls through `*at` variants, otherwise Android 13 x86_64 emulator seccomp kills the Go runtime with `SIGSYS`).

## License

GPLv3. MaterialGlass is MIT-licensed; see `docs/glass.md` for attribution requirements.
