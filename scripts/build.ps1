param([switch]$SkipChecks, [switch]$SkipModelPreparation, [ValidateSet('simulator','robot')][string]$Flavor = 'simulator')
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
. "$PSScriptRoot/dev-env.ps1"
Push-Location $projectRoot
try {
    if (Test-Path '.tools/java') { $env:JAVA_HOME = (Get-ChildItem '.tools/java' -Directory | Select-Object -First 1).FullName }
    if (Test-Path '.tools/android-sdk') { $env:ANDROID_HOME = Join-Path $projectRoot '.tools/android-sdk' }
    $env:GRADLE_USER_HOME = Join-Path $projectRoot '.tools/gradle-cache'
    if (-not $SkipModelPreparation) { & python "$projectRoot/scripts/fetch_models.py"; if ($LASTEXITCODE -ne 0) { throw 'Offline model preparation failed.' } }
    $variant = (Get-Culture).TextInfo.ToTitleCase($Flavor) + 'Debug'
    $tasks = @(":app:assemble$variant")
    if (-not $SkipChecks) { $tasks += @(':core:test', ':app:testSimulatorDebugUnitTest', ":app:lint$variant") }
    & "$projectRoot/gradlew.bat" @tasks --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Milo build/checks failed.' }
    New-Item -ItemType Directory -Force dist | Out-Null
    $output = "dist/milo-$Flavor-debug.apk"
    Copy-Item "app/build/outputs/apk/$Flavor/debug/app-$Flavor-debug.apk" $output
    & "$PSScriptRoot/verify-apk.ps1" -Apk $output -AllowNetwork:($Flavor -eq 'robot')
    $hash = (Get-FileHash $output -Algorithm SHA256).Hash.ToLowerInvariant()
    Set-Content "$output.sha256" "$hash  milo-$Flavor-debug.apk"
    Write-Host "Ready: $output"
} finally { Pop-Location }
