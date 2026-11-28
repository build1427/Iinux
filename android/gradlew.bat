@rem TAWFIQ Gradle Wrapper script (Windows)
@echo off
setlocal
set APP_HOME=%~dp0
set WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar

if exist "%WRAPPER_JAR%" (
    java -Xmx2048m -jar "%WRAPPER_JAR%" %*
    exit /b %errorlevel%
)

where gradle >nul 2>&1
if %errorlevel% equ 0 (
    gradle %*
    exit /b %errorlevel%
)

echo ERROR: gradle-wrapper.jar not found and system gradle is unavailable.
echo Open android\ in Android Studio or run "gradle wrapper --gradle-version 8.9".
exit /b 1
