$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$bash = 'C:\Program Files\Git\bin\bash.exe'
if (-not (Test-Path $bash)) {
    $bash = (Get-Command bash -ErrorAction SilentlyContinue).Source
}
if (-not $bash) {
    throw 'Git Bash not found. Run scripts/verify.sh manually.'
}
Push-Location $root
try {
    & $bash ./scripts/verify.sh
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
