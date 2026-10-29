@echo off
setlocal
REM Portable Maven launcher for Windows. Uses installed Maven when available;
REM otherwise downloads Maven 3.9.6 to the user's Maven cache.
where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    mvn %*
    exit /b %ERRORLEVEL%
)

set "MAVEN_VERSION=3.9.6"
set "MAVEN_HOME=%USERPROFILE%\.m2\hms-maven\apache-maven-%MAVEN_VERSION%"
if exist "%MAVEN_HOME%\bin\mvn.cmd" goto run_maven

set "MAVEN_CACHE=%USERPROFILE%\.m2\hms-maven"
set "MAVEN_ZIP=%MAVEN_CACHE%\apache-maven-%MAVEN_VERSION%-bin.zip"
if not exist "%MAVEN_CACHE%" mkdir "%MAVEN_CACHE%"
echo Maven was not found. Downloading Apache Maven %MAVEN_VERSION%...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest -UseBasicParsing 'https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile '%MAVEN_ZIP%'; Expand-Archive -LiteralPath '%MAVEN_ZIP%' -DestinationPath '%MAVEN_CACHE%' -Force"
if errorlevel 1 (
    echo ERROR: Could not download Maven. Install Apache Maven or check your internet connection.
    exit /b 1
)

:run_maven
call "%MAVEN_HOME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%