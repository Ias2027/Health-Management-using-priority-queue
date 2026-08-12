@REM Maven Wrapper script for Windows
@REM Uses local apache-maven installation
@echo off
setlocal

set MAVEN_PROJECTBASEDIR=%~dp0
set MAVEN_HOME=%MAVEN_PROJECTBASEDIR%apache-maven

@REM Auto-detect JAVA_HOME if not set
if not defined JAVA_HOME (
    if exist "C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot" (
        set JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.18.8-hotspot
    ) else if exist "C:\Program Files\Java\jdk-24" (
        set JAVA_HOME=C:\Program Files\Java\jdk-24
    )
)

@REM Run Maven using the local installation
"%MAVEN_HOME%\bin\mvn.cmd" %*
