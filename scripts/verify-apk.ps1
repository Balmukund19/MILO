param([string]$Apk = 'dist/milo-simulator-debug.apk', [switch]$AllowNetwork)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Push-Location $projectRoot
try {
    if (Test-Path '.tools/java') { $env:JAVA_HOME = (Get-ChildItem '.tools/java' -Directory | Select-Object -First 1).FullName }
    $sdkRoot = if (Test-Path '.tools/android-sdk') { Join-Path $projectRoot '.tools/android-sdk' } else { $env:ANDROID_HOME }
    $buildTools = Join-Path $sdkRoot 'build-tools/34.0.0'
    & "$buildTools/apksigner.bat" verify --verbose $Apk
    if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed.' }
    $permissions = & "$buildTools/aapt.exe" dump permissions $Apk
    if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect APK permissions.' }
    if (-not $AllowNetwork -and ($permissions -match 'android.permission.INTERNET')) { throw 'Simulator unexpectedly requests network access.' }
    $files = & "$buildTools/aapt.exe" list $Apk
    if ($LASTEXITCODE -ne 0) { throw 'Cannot inspect APK contents.' }
    if (-not ($files -contains 'assets/models_bundled/MFT_fssd_fastgray.pb')) { throw 'Bundled face model is missing.' }
    $native = $files | Where-Object { $_ -match '^lib/' }
    if (-not $native -or ($native | Where-Object { $_ -notmatch '^lib/arm64-v8a/' })) { throw 'APK native ABI is not ARM64-only.' }
    Write-Host 'Verified signature, bundled face detector, ARM64-only native libraries and expected network permissions.'
} finally { Pop-Location }
