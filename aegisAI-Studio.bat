@ECHO OFF
SETLOCAL
CD /D "%~dp0"
IF NOT EXIST "target\aegisai-studio-1.0.0-portable.jar" (
    ECHO [aegisAI Studio] Portable paket derleniyor...
    CALL .\mvnw.cmd clean package -DskipTests
)
START "" javaw -Dfile.encoding=UTF-8 -Dprism.lcdtext=false -jar "target\aegisai-studio-1.0.0-portable.jar"
