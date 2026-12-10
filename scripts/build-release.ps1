# Build a signed release APK locally.
#
# Requires JAVA_HOME (JDK 17), ANDROID_HOME/ANDROID_SDK_ROOT and either
# keystore.properties (git-ignored) or the MOCKLOCATION_* environment variables.
param(
    [string]$Version = "1.0.0"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not $env:JAVA_HOME) {
    throw "JAVA_HOME is not set. Install JDK 17 and point JAVA_HOME at it."
}
if (-not $env:ANDROID_HOME -and -not $env:ANDROID_SDK_ROOT) {
    throw "Set ANDROID_HOME or ANDROID_SDK_ROOT."
}

$parts = $Version.Split(".")
if ($parts.Count -ne 3) { throw "Version must look like 1.2.3" }
$versionCode = [int]$parts[0] * 10000 + [int]$parts[1] * 100 + [int]$parts[2]

& "$root\gradlew.bat" :app:assembleRelease "-PversionName=$Version" "-PversionCode=$versionCode" --console=plain
if ($LASTEXITCODE -ne 0) { throw "Gradle release build failed." }

$apk = Join-Path $root "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path $apk)) { throw "Release APK not found: $apk" }

New-Item -ItemType Directory -Force -Path (Join-Path $root "release") | Out-Null
Copy-Item $apk (Join-Path $root "release\MockLocationStudio-v$Version.apk") -Force
Copy-Item $apk (Join-Path $root "release\MockLocationStudio.apk") -Force
Copy-Item (Join-Path $root "CHANGELOG.md") (Join-Path $root "release\CHANGELOG.md") -Force
$checksums = Get-ChildItem (Join-Path $root "release\MockLocationStudio*.apk") |
    ForEach-Object {
        $hash = (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
        "$hash  $($_.Name)"
    }
$checksums | Set-Content -Path (Join-Path $root "release\SHA256SUMS.txt") -Encoding ascii

Write-Host ""
Write-Host "Release bundle created in $root\release"
Write-Host "Verify the signature manually with apksigner before publishing."
