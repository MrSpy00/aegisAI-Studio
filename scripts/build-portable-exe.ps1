$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)

Write-Host "[1/3] Running test suite & building portable Fat-JAR (target/aegisai-studio-1.0.0-portable.jar)..." -ForegroundColor Cyan
.\mvnw.cmd clean test package
if ($LASTEXITCODE -ne 0) {
    throw "Maven clean test package failed with exit code $LASTEXITCODE"
}

$jarPath = "target\aegisai-studio-1.0.0-portable.jar"
if (-not (Test-Path $jarPath)) {
    throw "Portable JAR was not generated at $jarPath"
}

Write-Host "[2/3] Syncing root portable deliverables (aegisai-studio-1.0.0-portable.jar & aegisAI-Studio.exe)..." -ForegroundColor Cyan
Copy-Item $jarPath "aegisai-studio-1.0.0-portable.jar" -Force

$cscPath = "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
if (Test-Path $cscPath) {
    & $cscPath /nologo /optimize+ /target:winexe /win32icon:assets\logo\aegis-kraken.ico /out:aegisAI-Studio.exe scripts\Launcher.cs
    if ($LASTEXITCODE -ne 0) {
        throw "csc.exe failed compiling aegisAI-Studio.exe"
    }
}

$jpackageCmd = Get-Command jpackage -ErrorAction SilentlyContinue
if ($null -ne $jpackageCmd) {
    Write-Host "[3/3] Packaging native Windows Portable .exe bundle via JDK jpackage..." -ForegroundColor Cyan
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
        --add-modules "java.base,java.desktop,java.logging,java.net.http,java.xml,jdk.crypto.ec,jdk.unsupported,jdk.localedata" `
        --java-options "-Dfile.encoding=UTF-8" `
        --java-options "-Dprism.lcdtext=false"

    Remove-Item -Recurse -Force "dist\input"
    Write-Host "Native portable executable bundle created at: dist\aegisAI-Studio\aegisAI-Studio.exe" -ForegroundColor Green
} else {
    Write-Host "[3/3] Portable Fat-JAR & launcher ready: aegisai-studio-1.0.0-portable.jar, aegisAI-Studio.exe" -ForegroundColor Green
}
