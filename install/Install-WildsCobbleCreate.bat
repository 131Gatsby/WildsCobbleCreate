@echo off
title WildLands Cobble-Create installer
echo Installing Prism Launcher and the WildLands Cobble-Create modpack...
echo.
set "PS1=%~dp0Install-WildsCobbleCreate.ps1"
if exist "%PS1%" goto run
set "PS1=%TEMP%\Install-WildsCobbleCreate-%RANDOM%%RANDOM%.ps1"
set "TEMPPS1=%PS1%"
curl.exe -fsSL -o "%PS1%" https://raw.githubusercontent.com/131Gatsby/WildsCobbleCreate/main/install/Install-WildsCobbleCreate.ps1
if errorlevel 1 goto manual
:run
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%"
if errorlevel 1 goto manual
goto end
:manual
echo.
echo This computer did not let the installer run. You can install by hand instead:
echo   1. Download and install Prism Launcher from https://prismlauncher.org/download/
echo   2. In Prism choose "Add Instance", then "Import", and paste this link:
echo      https://github.com/131Gatsby/WildsCobbleCreate/raw/main/WildsCobbleCreate-Prism.zip
:end
if defined TEMPPS1 del "%TEMPPS1%" >nul 2>&1
echo.
pause
