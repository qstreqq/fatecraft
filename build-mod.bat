@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

cd /d "%~dp0"

echo ==========================================
echo   FateCraft - сборка мода (JAR)
echo ==========================================
echo.

where java >nul 2>nul
if errorlevel 1 (
  echo [ОШИБКА] Java не найдена в системе.
  echo.
  echo Установи JDK 17 ^(Temurin^) и попробуй снова:
  echo https://adoptium.net/temurin/releases/?version=17
  echo.
  echo После установки закрой это окно и запусти build-mod.bat ещё раз.
  echo.
  pause
  exit /b 1
)

echo Java найдена:
java -version
echo.

echo [1/3] Запускаю сборку Gradle...
echo      ^(первый запуск может занять несколько минут^)
echo.
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo [ОШИБКА] Сборка не удалась.
  echo Проверь ошибки выше. Если нужна помощь — скопируй текст ошибки.
  echo.
  pause
  exit /b 1
)

echo.
echo [2/3] Проверяю результат...
set "JAR_FOUND=0"
for %%f in ("build\libs\*.jar") do (
  set "JAR_FOUND=1"
  echo   Найден мод: %%~ff
)

if "%JAR_FOUND%"=="0" (
  echo [ОШИБКА] Сборка завершилась, но jar не найден в build\libs.
  echo.
  pause
  exit /b 1
)

echo.
echo [3/3] Готово! Открываю папку с jar...
start "" "%~dp0build\libs"
echo.
echo Готовый .jar можно положить в папку mods.
echo.
pause
