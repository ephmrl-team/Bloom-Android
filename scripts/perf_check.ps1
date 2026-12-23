param(
    [int]$Seconds = 10,
    [string]$Package = 'pw.ephmrl.bloom.android',
    [string]$Out = 'build\perf.txt'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$outPath = Join-Path $root $Out
New-Item -ItemType Directory -Force (Split-Path -Parent $outPath) | Out-Null

& $adb shell dumpsys gfxinfo $Package reset | Out-Null
Start-Sleep -Seconds $Seconds
$stats = & $adb shell dumpsys gfxinfo $Package
$lines = @("perf_check $(Get-Date -Format o)", "package=$Package", "duration=${Seconds}s")
$lines += $stats | Select-String -Pattern 'Total frames|Janky frames|50th|90th|95th|99th|Number Missed Vsync|Number High input latency|Number Slow UI thread|Number Slow bitmap uploads|Number Slow issue draw commands|Number Frame deadline missed' | ForEach-Object { $_.Line.Trim() }
$lines | Set-Content $outPath -Encoding utf8
$lines | ForEach-Object { Write-Output $_ }
