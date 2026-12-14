@echo off
setlocal

cd /d "%~dp0"

echo ==========================================
echo   FateCraft - mod build (JAR)
echo ==========================================
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] Java was not found.
  echo.
  echo Install JDK 17 ^(Temurin^) and try again:
  echo https://adoptium.net/temurin/releases/?version=17
  echo.
  echo After installing, close this window and run build-mod.bat again.
  echo.
  pause
  exit /b 1
)

echo Java found:
java -version
echo.

echo [1/3] Starting Gradle build...
echo       ^(first run can take several minutes^)
echo.
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo [ERROR] Build failed.
  echo Check the error messages above.
  echo.
  pause
  exit /b 1
)

echo.
echo [2/3] Checking result...
set "JAR_FOUND=0"
for %%f in ("build\libs\*.jar") do (
  set "JAR_FOUND=1"
  echo   Found: %%~ff
)

if "%JAR_FOUND%"=="0" (
  echo [ERROR] Build finished but no jar was found in build\libs.
  echo.
  pause
  exit /b 1
)

echo.
echo [3/3] Done. Opening build\libs folder...
start "" "%~dp0build\libs"
echo.
echo Copy the .jar file to your Minecraft mods folder.
echo.
pause
