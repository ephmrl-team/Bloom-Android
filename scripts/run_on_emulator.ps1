param(
    [switch]$Release,
    [switch]$Cold,
    [switch]$Mock,
    [string]$MockScenario = 'large',
    [string]$Avd = 'Bloom_API_33'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$emulator = Join-Path $sdk 'emulator\emulator.exe'

$devices = & $adb devices | Select-String 'emulator-\d+\s+device'
if (-not $devices) {
    $args = @('-avd', $Avd, '-no-boot-anim')
    if ($Cold) { $args += '-no-snapshot-load' }
    Start-Process -FilePath $emulator -ArgumentList $args | Out-Null
    & $adb wait-for-device
    for ($i = 0; $i -lt 120; $i++) {
        $boot = (& $adb shell getprop sys.boot_completed 2>$null | Out-String).Trim()
        if ($boot -eq '1') { break }
        Start-Sleep -Seconds 2
    }
}

Push-Location $root
try {
    if ($Release) {
        & .\gradlew.bat --console=plain :app:assembleRelease
        $apk = Get-ChildItem 'app\build\outputs\apk\release\*.apk' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        & $adb install -r $apk.FullName
    } else {
        & .\gradlew.bat --console=plain :app:installDebug
    }
    $intent = @('shell', 'am', 'start', '-n', 'pw.ephmrl.bloom.android/pw.ephmrl.bloom.MainActivity')
    if ($Mock) {
        $intent += @('--ez', 'mock', 'true', '--es', 'mockScenario', $MockScenario)
    }
    & $adb @intent
} finally {
    Pop-Location
}
