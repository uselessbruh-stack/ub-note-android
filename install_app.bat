@echo off
REM This script will install the UBNote app on your connected Android device

cd /d "C:\Users\ASUS\Desktop\UB notes\android"

echo Downloading Gradle wrapper...
powershell -Command "if (-not (Test-Path 'gradle\wrapper\gradle-wrapper.jar')) { New-Item -ItemType Directory -Path 'gradle\wrapper' -Force | Out-Null; Invoke-WebRequest -Uri 'https://repo.gradle.org/gradle/distributions/gradle-8.5-wrapper.jar' -OutFile 'gradle\wrapper\gradle-wrapper.jar' -UseBasicParsing }"

echo.
echo Building and installing the app to your device...
echo Make sure your phone is connected via USB with USB Debugging enabled!
echo.

call gradlew.bat installDebug

if %ERRORLEVEL% EQU 0 (
    echo.
    echo SUCCESS! The app has been installed on your device!
) else (
    echo.
    echo Installation failed. Check the errors above.
)

pause

