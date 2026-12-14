@echo off
cd /d "%~dp0"

set "JAVA_HOME=C:\Program Files\Java\jdk-21"
set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not exist "%JAVA_EXE%" set "JAVA_EXE=java"

set "JAR_PATH=target\medical-clinic-management-1.0.0.jar"
set "MVN_CMD=D:\Programs\IntelliJ IDEA 2026.1\plugins\maven\lib\maven3\bin\mvn.cmd"

if not exist "%JAR_PATH%" (
    echo Building project JAR...
    call "%MVN_CMD%" package -DskipTests
    if errorlevel 1 (
        echo Build failed.
        pause
        exit /b 1
    )
)

"%JAVA_EXE%" -jar "%JAR_PATH%"
if errorlevel 1 pause

