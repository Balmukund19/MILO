# Dot-source this file to use the project-local development tools.
$miloRoot = Split-Path $PSScriptRoot -Parent
if (Test-Path "$miloRoot/.tools/python/python.exe") {
    $env:PATH = "$miloRoot/.tools/python;$miloRoot/.tools/python/Scripts;" + $env:PATH
}
if (Test-Path "$miloRoot/.tools/java/jdk-17.0.16+8/bin/java.exe") {
    $env:JAVA_HOME = "$miloRoot/.tools/java/jdk-17.0.16+8"
    $env:PATH = "$env:JAVA_HOME/bin;" + $env:PATH
}
$env:ANDROID_HOME = "$miloRoot/.tools/android-sdk"
$env:ANDROID_USER_HOME = "$miloRoot/.tools/android-user-home"
$env:GRADLE_USER_HOME = "$miloRoot/.tools/gradle-cache"
$env:PATH = "$env:ANDROID_HOME/platform-tools;" + $env:PATH
