@echo off
title WildLands Cobble-Create installer
echo Installing Prism Launcher and the WildLands Cobble-Create modpack...
echo.
if exist "%~dp0Install-WildsCobbleCreate.ps1" (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Install-WildsCobbleCreate.ps1"
) else (
    powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol='Tls12'; iex ((New-Object Net.WebClient).DownloadString('https://raw.githubusercontent.com/131Gatsby/WildsCobbleCreate/main/install/Install-WildsCobbleCreate.ps1'))"
)
echo.
pause
