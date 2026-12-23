param(
    [Parameter(Position = 0)]
    [ValidateSet('screen', 'anim')]
    [string]$Mode = 'screen',
    [Parameter(Position = 1)]
    [double]$Seconds = 4,
    [string]$Activity = 'pw.ephmrl.bloom.android/pw.ephmrl.bloom.MainActivity',
    [switch]$Run
)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$adb = Join-Path $sdk 'platform-tools\adb.exe'
$outDir = Join-Path $root 'build\visual'
New-Item -ItemType Directory -Force $outDir | Out-Null

if ($Run) {
    & (Join-Path $PSScriptRoot 'run_on_emulator.ps1')
    Start-Sleep -Seconds 3
} elseif ($Activity) {
    & $adb shell am start -n $Activity 2>$null | Out-Null
    Start-Sleep -Seconds 2
}

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
if ($Mode -eq 'screen') {
    $png = Join-Path $outDir "screen-$stamp.png"
    $remotePng = '/sdcard/bloom-visual.png'
    & $adb shell screencap -p $remotePng 2>$null | Out-Null
    & $adb pull $remotePng $png 2>$null | Out-Null
    & $adb shell rm -f $remotePng 2>$null | Out-Null
    Write-Output "Saved $png"
} else {
    $mp4 = Join-Path $outDir "anim-$stamp.mp4"
    $remote = '/sdcard/bloom-visual.mp4'
    $rec = Start-Process -FilePath $adb -ArgumentList @('shell', 'screenrecord', '--bit-rate', '8000000', '--time-limit', "$([int]$Seconds)", $remote) -PassThru -WindowStyle Hidden
    Start-Sleep -Milliseconds ([int]($Seconds * 1000) + 800)
    if (-not $rec.HasExited) { & $adb shell pkill -INT screenrecord 2>$null }
    $rec.WaitForExit(5000) | Out-Null
    & $adb pull $remote $mp4 | Out-Null
    & $adb shell rm -f $remote | Out-Null
    $sheet = Join-Path $outDir "anim-$stamp-sheet.png"
    & python (Join-Path $PSScriptRoot 'anim_sheet.py') $mp4 $sheet
    Write-Output "Saved $sheet"
}
