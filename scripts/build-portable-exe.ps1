$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

Write-Host "[1/2] Building portable Fat-JAR (target/aegisai-studio-1.0.0-portable.jar)..." -ForegroundColor Cyan
.\mvnw.cmd clean package

$jarPath = "target\aegisai-studio-1.0.0-portable.jar"
if (-not (Test-Path $jarPath)) {
    throw "Portable JAR was not generated at $jarPath"
}

$jpackageCmd = Get-Command jpackage -ErrorAction SilentlyContinue
if ($null -ne $jpackageCmd) {
    Write-Host "[2/2] Packaging native Windows Portable .exe via JDK jpackage..." -ForegroundColor Cyan
    if (Test-Path "dist\aegisAI-Studio") {
        Remove-Item -Recurse -Force "dist\aegisAI-Studio"
    }
    New-Item -ItemType Directory -Force -Path "dist\input" | Out-Null
    Copy-Item $jarPath "dist\input\aegisai-studio-1.0.0-portable.jar" -Force

    jpackage `
        --type app-image `
        --name "aegisAI-Studio" `
        --input "dist\input" `
        --main-jar "aegisai-studio-1.0.0-portable.jar" `
        --main-class "com.aegissoft.aegisai.Launcher" `
        --icon "assets\logo\aegis-kraken.ico" `
        --dest "dist" `
        --vendor "aegisSoft (aegissoft.com.tr)" `
        --app-version "1.0.0" `
        --java-options "-Dfile.encoding=UTF-8" `
        --java-options "-Dprism.lcdtext=false"

    Remove-Item -Recurse -Force "dist\input"
    Write-Host "Native portable executable created at: dist\aegisAI-Studio\aegisAI-Studio.exe" -ForegroundColor Green
} else {
    Write-Host "Portable Fat-JAR ready at: $jarPath" -ForegroundColor Green
}
