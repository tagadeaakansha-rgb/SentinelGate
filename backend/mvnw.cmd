@echo off
setlocal
set "MAVEN_LOCAL_BIN=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd"
if exist "%MAVEN_LOCAL_BIN%" (
    call "%MAVEN_LOCAL_BIN%" %*
    exit /b %ERRORLEVEL%
)
where mvn >nul 2>nul
if %ERRORLEVEL% equ 0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)
echo Maven not found. Please install Maven 3.9+ or run inside Docker.
exit /b 1
