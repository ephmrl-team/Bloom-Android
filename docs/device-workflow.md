# Device workflow (API 33 emulator)

Local builds, screenshots and frame checks run on the Android 13 (API 33) emulator `Bloom_API_33` configured on this
machine. CI runs JVM unit tests on Ubuntu; no physical device is required locally.

## One-time setup (already done on this machine)

1. Android SDK at `C:\Users\dikiy\AppData\Local\Android\Sdk` (`ANDROID_HOME`), with `platform-tools`, `emulator`,
   `platforms/android-33`, `platforms/android-36`, `platforms/android-37.1`, `build-tools/36.1.0`, `build-tools/37.0.0`,
   `cmake/3.22.1`, `ndk/28.2.13676358`, `system-images/android-33/google_apis/x86_64`.
2. Android Studio Rabbit 3 (2026.2.3.x) in `E:\Android\AndroidStudio` with SDK path configured.
3. AVD `Bloom_API_33`: Pixel 9 profile, `google_apis` x86_64, 6 CPU cores, 6 GB RAM, 8 GB data, `hw.gpu.enabled=yes`,
   `hw.gpu.mode=auto`, `hw.keyboard=yes`, hardware rendering. Hardware acceleration needs Windows Hypervisor Platform
   (WHPX) enabled or Hyper-V off with AEHD running вЂ” check with `emulator -accel-check`.
4. Go 1.26.5, `gomobile`/`gobind` in `%USERPROFILE%\go\bin`, JDK 21 (`JAVA_HOME`), Gradle wrapper 9.6.0.

## Build, install, launch

```powershell
Scripts\run_on_emulator.ps1                 # boot the AVD if needed, build Debug, install, launch
Scripts\run_on_emulator.ps1 -Release        # Release build
Scripts\run_on_emulator.ps1 -Cold           # cold boot the emulator (no snapshot)
Scripts\run_on_emulator.ps1 -Mock large     # launch with mock backend scenario (once mock mode exists)
```

Shell equivalents:

```bash
./gradlew :app:installDebug
adb shell am start -n pw.ephmrl.bloom.android/pw.ephmrl.bloom.MainActivity
adb shell am start -n pw.ephmrl.bloom.android/pw.ephmrl.bloom.MainActivity --ez mock true --es mockScenario large
adb logcat --pid=$(adb shell pidof -s pw.ephmrl.bloom.android) *:W
```

The script prints the AVD name, `adb` serial, install result and launch result, and stops with a readable message
when the emulator is not booted, still booting, or offline.

## Visual checks

```powershell
Scripts\visual_check.ps1 screen            # screenshot -> build/screen.png
Scripts\visual_check.ps1 screen -Run       # build/install/launch first, then the same
Scripts\visual_check.ps1 anim 4            # 4 s screen recording -> build/sheet.png
Scripts\visual_check.ps1 screen -Activity pw.ephmrl.bloom.android/pw.ephmrl.bloom.MainActivity
```

- Screenshots come from `adb exec-out screencap -p`; recordings from `adb shell screenrecord` pulled into
  `build/capture.mp4`. `Scripts/anim_sheet.py` (ffmpeg + Pillow) turns a recording into a contact sheet with real
  frame timestamps and flags frames longer than 24 ms (dropped frames at 60 Hz).
- Inspect `build/screen.png` or `build/sheet.png` directly with the agent's native vision.
- Artefacts (`build/screen.png`, `build/sheet.png`, `build/capture.mp4`) live under `build/`, which is git-ignored.

## Frame timing

```powershell
Scripts\perf_check.ps1 -Seconds 10          # scroll/latency stats -> build/perf.txt
adb shell dumpsys gfxinfo pw.ephmrl.bloom.android reset
adb shell dumpsys gfxinfo pw.ephmrl.bloom.android
adb shell dumpsys SurfaceFlinger --latency <layer>
```

- `perf_check.ps1` resets gfxinfo, waits while you exercise the screen (or runs the automated swipe loop), then
  records Janky frames, p50/p90/p95/p99 frame times and missed vsyncs into `build/perf.txt`.
- For glass/motion work compare against the budgets in [`reference.md`](reference.md) and record before/after numbers
  in the task report. Use a Release build (`-Release`) without a debugger for measurements.
- Emulator GPU caveat: `hw.gpu.mode=auto` uses the host GPU; numbers are for regression comparison, not absolute device
  benchmarks.

## Mock mode

Debug builds accept the `mock` boolean extra (and `mockScenario=empty|error|large`) on the launch intent, mirroring the
iOS `-AppMode=mock` modes. Mock mode uses the in-memory `BloomApi` fake and enters the app without credentials; UI
tests and performance checks use it. Release builds always use the real `BloomRoot` client.

Before reporting work run `Scripts/verify.ps1` (or `./Scripts/verify.sh`): AGENTS.md length, file sizes, security
audit, Debug build and unit tests; it must exit 0.

