param(
    [Parameter(Mandatory = $true)]
    [string]$VersionName,

    [Parameter(Mandatory = $true)]
    [int]$VersionCode,

    [switch]$SkipGitHubRelease
)

$ErrorActionPreference = "Stop"

$gradleKts = Join-Path $PSScriptRoot "app\build.gradle.kts"
$gradleGroovy = Join-Path $PSScriptRoot "app\build.gradle"

if (Test-Path $gradleKts) {
    $gradleFile = $gradleKts
} elseif (Test-Path $gradleGroovy) {
    $gradleFile = $gradleGroovy
} else {
    throw "Could not find app/build.gradle.kts or app/build.gradle"
}

$content = Get-Content -Path $gradleFile -Raw
$content = [regex]::Replace($content, 'versionCode\s*=?\s*\d+', "versionCode = $VersionCode")
$content = [regex]::Replace($content, 'versionName\s*=?\s*"[^"]+"', "versionName = `"$VersionName`"")
Set-Content -Path $gradleFile -Value $content -NoNewline

Write-Host "Updated $gradleFile -> versionName=$VersionName, versionCode=$VersionCode" -ForegroundColor Cyan

$gradlew = Join-Path $PSScriptRoot "gradlew.bat"
if (-not (Test-Path $gradlew)) {
    throw "gradlew.bat not found in $PSScriptRoot"
}

& $gradlew assembleRelease

$apkCandidate = Get-ChildItem -Path (Join-Path $PSScriptRoot "app\build\outputs\apk") -Filter "*.apk" -Recurse |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if (-not $apkCandidate) {
    throw "No APK generated under app/build/outputs/apk"
}

$releaseDir = Join-Path $PSScriptRoot "release-artifacts"
New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null

$targetApkName = "TechCityISP-v$VersionName+$VersionCode.apk"
$targetApkPath = Join-Path $releaseDir $targetApkName
Copy-Item -Path $apkCandidate.FullName -Destination $targetApkPath -Force

Write-Host "APK ready: $targetApkPath" -ForegroundColor Green

if (-not $SkipGitHubRelease) {
    $gh = Get-Command gh -ErrorAction SilentlyContinue
    if ($gh) {
        $tag = "v$VersionName+$VersionCode"
        gh release create $tag $targetApkPath --title "TechCity ISP v$VersionName ($VersionCode)" --notes "Release $VersionName (versionCode $VersionCode)"
    } else {
        Write-Warning "GitHub CLI (gh) not found. APK is saved at $targetApkPath"
    }
}
