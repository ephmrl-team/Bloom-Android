$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$bash = 'C:\Program Files\Git\bin\bash.exe'
if (-not (Test-Path $bash)) {
    $bash = (Get-Command bash -ErrorAction SilentlyContinue).Source
}
if (-not $bash) {
    throw 'Git Bash not found. Run scripts/verify.sh manually.'
}
# The inherited user PATH on some machines contains quoted fragments that break
# Gradle test-worker command lines; verify uses a minimal clean PATH.
$jdk = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { 'C:\Program Files\Java\jdk-21' }
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$env:Path = "$jdk\bin;C:\Windows\System32;C:\Windows;C:\Program Files\Git\bin;$sdk\platform-tools"
Push-Location $root
try {
    & $bash ./scripts/verify.sh
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
