@ECHO OFF
SETLOCAL
IF EXIST "%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9\8e74001100ff70d6af083c5511fcc5ec49282d7017cde82c3698eee8fdf86698\bin\mvn.cmd" (
    CALL "%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.9\8e74001100ff70d6af083c5511fcc5ec49282d7017cde82c3698eee8fdf86698\bin\mvn.cmd" %*
    EXIT /B %ERRORLEVEL%
)
IF EXIST "%USERPROFILE%\.vscode-oss\extensions\oracle.oracle-java-27.0.0-universal\nbcode\java\maven\bin\mvn.cmd" (
    CALL "%USERPROFILE%\.vscode-oss\extensions\oracle.oracle-java-27.0.0-universal\nbcode\java\maven\bin\mvn.cmd" %*
    EXIT /B %ERRORLEVEL%
)
WHERE mvn >NUL 2>NUL
IF %ERRORLEVEL% EQU 0 (
    CALL mvn %*
    EXIT /B %ERRORLEVEL%
)
ECHO Maven could not be found in PATH or ~/.m2/wrapper/dists. Please install Apache Maven 3.9+.
EXIT /B 1
