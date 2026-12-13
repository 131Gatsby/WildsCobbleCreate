@echo off
rem Builds WildLands-Installer.exe with the C# compiler that ships with Windows.
cd /d "%~dp0"
"%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:exe /platform:anycpu /out:WildLands-Installer.exe /resource:Install-WildsCobbleCreate.ps1,install.ps1 Installer.cs
