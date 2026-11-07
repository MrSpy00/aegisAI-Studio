@ECHO OFF
SETLOCAL
CD /D "%~dp0"
IF NOT EXIST "target\aegisai-studio-1.0.0-portable.jar" (
    ECHO [aegisAI Studio] Portable paket derleniyor...
    CALL .\mvnw.cmd clean package -DskipTests
)
IF NOT EXIST "aegisAI-Studio.exe" (
    IF EXIST "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe" (
        "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /target:winexe /win32icon:src\main\resources\icons\aegis-kraken.ico /out:aegisAI-Studio.exe scripts\Launcher.cs >NUL 2>&1
    )
)
IF EXIST "aegisAI-Studio.exe" (
    START "" "aegisAI-Studio.exe"
) ELSE (
    START "" javaw -Dfile.encoding=UTF-8 -Dprism.lcdtext=true -Dprism.text=t2k -Dprism.order=d3d,sw -jar "target\aegisai-studio-1.0.0-portable.jar"
)
