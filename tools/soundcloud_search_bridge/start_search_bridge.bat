@echo off
powershell.exe -NoProfile -File "%~dp0start_search_bridge.ps1" %*
exit /b %errorlevel%
