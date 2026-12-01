@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1
if exist ".venv\Scripts\pythonw.exe" goto dependencies

call :create_venv
if not errorlevel 1 goto dependencies
echo Installing Python 3.13...
call :install Python.Python.3.13 --scope user
call :create_venv
if errorlevel 1 goto failed

:dependencies
if /i not "%~1"=="--reuse" goto update_ytdlp
".venv\Scripts\python.exe" app.py --check ytdlp >nul
if not errorlevel 1 goto check_tools

:update_ytdlp
echo Installing or updating yt-dlp...
".venv\Scripts\python.exe" -m pip install --upgrade "yt-dlp[default]"
if errorlevel 1 goto failed

:check_tools
call :ensure_tool ffmpeg Gyan.FFmpeg
if errorlevel 1 goto failed
call :ensure_tool deno DenoLand.Deno
if errorlevel 1 goto failed
".venv\Scripts\python.exe" app.py --check all
if errorlevel 1 goto failed

echo ready>".venv\ready"
if errorlevel 1 goto failed
echo Setup complete.
exit /b 0

:create_venv
py -3 -c "import sys, tkinter; raise SystemExit(sys.version_info < (3, 11))" >nul 2>&1
if not errorlevel 1 (
    py -3 -m venv .venv
    exit /b
)
if exist "%LOCALAPPDATA%\Programs\Python\Python313\python.exe" (
    "%LOCALAPPDATA%\Programs\Python\Python313\python.exe" -c "import tkinter" >nul 2>&1
    if not errorlevel 1 (
        "%LOCALAPPDATA%\Programs\Python\Python313\python.exe" -m venv .venv
        exit /b
    )
)
python -c "import sys, tkinter; raise SystemExit(sys.version_info < (3, 11))" >nul 2>&1
if errorlevel 1 exit /b 1
python -m venv .venv
exit /b

:install
where /q winget.exe
if errorlevel 1 (
    echo WinGet is missing. Install or update App Installer from the Microsoft Store.
    exit /b 1
)
winget install --id %1 --exact --source winget --accept-source-agreements --accept-package-agreements %2 %3
exit /b

:ensure_tool
".venv\Scripts\python.exe" app.py --check %1 >nul
if not errorlevel 1 exit /b 0
call :install %2
".venv\Scripts\python.exe" app.py --check %1
if not errorlevel 1 exit /b 0
echo If WinGet reported success, close this window and open Mo_ung_dung.bat from File Explorer.
exit /b 1

:failed
echo.
echo Setup did not complete. Review the messages above and run Cai_dat.bat again.
pause
exit /b 1
