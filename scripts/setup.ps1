param([switch]$AcceptAndroidSdkLicense)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Push-Location $projectRoot
try {
    New-Item -ItemType Directory -Force .tools | Out-Null
    function Fetch-Verified($Url, $Path, $Expected) {
        if (-not (Test-Path $Path)) {
            & curl.exe -L --fail --retry 2 -o $Path $Url
            if ($LASTEXITCODE -ne 0) { throw "Download failed: $Url" }
        }
        if ((Get-FileHash $Path -Algorithm SHA256).Hash -ne $Expected) { throw "SHA-256 mismatch: $Path" }
    }
    Fetch-Verified 'https://api.adoptium.net/v3/binary/version/jdk-17.0.16%2B8/windows/x64/jdk/hotspot/normal/eclipse' '.tools/jdk.zip' '8C7CFFF78A55C56EBAF470ED6A89C6466B47D8274BDABDDA997D7507C20325C5'
    Fetch-Verified 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' '.tools/android-tools.zip' '4D6931209EEBB1BFB7C7E8B240A6A3CB3AB24479EA294F3539429574B1EEC862'
    if (-not (Test-Path '.tools/java/jdk-17.0.16+8/bin/java.exe')) { Expand-Archive .tools/jdk.zip .tools/java -Force }
    if (-not (Test-Path '.tools/android-sdk/cmdline-tools/12.0/bin/sdkmanager.bat')) {
        Expand-Archive .tools/android-tools.zip .tools/android-unpack -Force
        New-Item -ItemType Directory -Force .tools/android-sdk/cmdline-tools/12.0 | Out-Null
        Copy-Item .tools/android-unpack/cmdline-tools/* .tools/android-sdk/cmdline-tools/12.0 -Recurse -Force
    }
    $env:JAVA_HOME = Join-Path $projectRoot '.tools/java/jdk-17.0.16+8'
    $env:ANDROID_HOME = Join-Path $projectRoot '.tools/android-sdk'
    $sdkManager = Join-Path $env:ANDROID_HOME 'cmdline-tools/12.0/bin/sdkmanager.bat'
    if ($AcceptAndroidSdkLicense) {
        1..100 | ForEach-Object { 'y' } | & $sdkManager "--sdk_root=$env:ANDROID_HOME" 'platforms;android-35' 'build-tools;34.0.0' 'platform-tools'
    } else {
        & $sdkManager "--sdk_root=$env:ANDROID_HOME" 'platforms;android-35' 'build-tools;34.0.0' 'platform-tools'
    }
    if ($LASTEXITCODE -ne 0) { throw 'Android SDK setup failed.' }
    Set-Content local.properties ('sdk.dir=' + $env:ANDROID_HOME.Replace('\','/'))
    Write-Host 'Toolchain ready. Run scripts/build.ps1.'
} finally { Pop-Location }
