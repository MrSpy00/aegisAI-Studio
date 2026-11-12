@ECHO OFF
SETLOCAL
CD /D "%~dp0"

SET "PORTABLE_TARGET=target\aegisai-studio-1.0.0-portable.jar"
SET "PORTABLE_ROOT=aegisai-studio-1.0.0-portable.jar"
SET "CSC_PATH=C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
SET "FORCE_REBUILD=0"

IF /I "%~1"=="--rebuild" SET "FORCE_REBUILD=1"
IF /I "%~1"=="/rebuild" SET "FORCE_REBUILD=1"
IF /I "%~1"=="--build" SET "FORCE_REBUILD=1"

IF "%FORCE_REBUILD%"=="1" (
    ECHO [aegisAI Studio] Tam derleme ve test paketi baslatiliyor...
    CALL .\mvnw.cmd clean test package
    IF ERRORLEVEL 1 (
        ECHO [HATA] Maven derleme veya test adimi basarisiz oldu.
        EXIT /B 1
    )
    IF EXIST "%PORTABLE_TARGET%" COPY /Y "%PORTABLE_TARGET%" "%PORTABLE_ROOT%" >NUL
    IF EXIST "%CSC_PATH%" (
        "%CSC_PATH%" /nologo /optimize+ /target:winexe /win32icon:assets\logo\aegis-kraken.ico /out:aegisAI-Studio.exe scripts\Launcher.cs
    )
    GOTO :LAUNCH
)

IF NOT EXIST "%PORTABLE_TARGET%" IF NOT EXIST "%PORTABLE_ROOT%" (
    ECHO [aegisAI Studio] Portable paket bulunamadi, derleniyor...
    CALL .\mvnw.cmd clean package -DskipTests
    IF ERRORLEVEL 1 (
        ECHO [HATA] Portable paket derlenemedi.
        EXIT /B 1
    )
    IF EXIST "%PORTABLE_TARGET%" COPY /Y "%PORTABLE_TARGET%" "%PORTABLE_ROOT%" >NUL
)

IF NOT EXIST "aegisAI-Studio.exe" (
    IF EXIST "%CSC_PATH%" (
        "%CSC_PATH%" /nologo /optimize+ /target:winexe /win32icon:assets\logo\aegis-kraken.ico /out:aegisAI-Studio.exe scripts\Launcher.cs >NUL 2>&1
    )
)

:LAUNCH
IF EXIST "aegisAI-Studio.exe" (
    START "" "aegisAI-Studio.exe"
) ELSE IF EXIST "%PORTABLE_TARGET%" (
    START "" javaw -Dfile.encoding=UTF-8 -Dprism.lcdtext=false -Dprism.order=d3d,sw -jar "%PORTABLE_TARGET%"
) ELSE (
    START "" javaw -Dfile.encoding=UTF-8 -Dprism.lcdtext=false -Dprism.order=d3d,sw -jar "%PORTABLE_ROOT%"
)
