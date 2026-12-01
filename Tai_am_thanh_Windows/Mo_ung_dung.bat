@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1
if not exist ".venv\ready" goto setup
if not exist ".venv\Scripts\pythonw.exe" goto setup
goto launch

:setup
call Cai_dat.bat --reuse
if errorlevel 1 exit /b 1

:launch
start "" "%~dp0.venv\Scripts\pythonw.exe" "%~dp0app.py"
