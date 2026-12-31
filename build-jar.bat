@echo off
setlocal EnableExtensions
cd /d "%~dp0"

set "GRADLE_VERSION=8.8"
set "LOCAL_GRADLE=%~dp0.gradle-local\gradle-%GRADLE_VERSION%"
set "GRADLE_ZIP=%TEMP%\gradle-%GRADLE_VERSION%-bin.zip"

where java >nul 2>nul || (echo ERROR: Java 17 is required. Install a JDK 17 and retry.& exit /b 1)
java -version 2>&1 | findstr /C:"17." >nul
if errorlevel 1 (
  echo ERROR: This project targets Java 17 for Forge 1.20.1.
  echo Install JDK 17 and make sure JAVA_HOME or PATH points to it.
  exit /b 1
)

where gradle >nul 2>nul
if not errorlevel 1 (
  set "GRADLE_CMD=gradle"
) else (
  if not exist "%LOCAL_GRADLE%\bin\gradle.bat" (
    echo Downloading Gradle %GRADLE_VERSION%...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ZIP%'; New-Item -ItemType Directory -Force '%~dp0.gradle-local' ^| Out-Null; Expand-Archive -Path '%GRADLE_ZIP%' -DestinationPath '%~dp0.gradle-local' -Force"
    if errorlevel 1 (echo ERROR: Could not download Gradle. Check your internet connection.& exit /b 1)
  )
  set "GRADLE_CMD=%LOCAL_GRADLE%\bin\gradle.bat"
)

call "%GRADLE_CMD%" --no-daemon clean build
if errorlevel 1 (
  echo.
  echo BUILD FAILED. See the Gradle errors above.
  exit /b 1
)

echo.
echo Build completed. JAR files:
for %%F in ("%~dp0build\libs\*.jar") do if exist "%%~fF" echo %%~fF
endlocal
