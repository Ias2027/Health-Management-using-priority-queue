@echo off
title HMS - Hospital Management System
echo.
echo  ========================================
echo    Hospital Management System
echo    Starting on http://localhost:3000
echo  ========================================
echo.

:: Kill any existing process on port 3000
echo Checking port 3000...
for /f "tokens=5" %%a in ('netstat -aon ^| findstr ":3000.*LISTENING" 2^>nul') do (
    echo Stopping old process on port 3000...
    taskkill /PID %%a /F >nul 2>&1
    timeout /t 2 /nobreak >nul
)

set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot

:: Uses the 'local' Spring profile, which loads your real DB password
:: from application-local.properties (gitignored, never pushed to GitHub)
:: instead of hardcoding it in this file.
set SPRING_PROFILES_ACTIVE=local

echo Starting server... please wait ~15 seconds
echo After you see "Started HmsApplication", open http://localhost:3000
echo.

cd /d "%~dp0"
call mvnw.cmd spring-boot:run

pause
