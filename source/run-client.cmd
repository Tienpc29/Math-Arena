@echo off
setlocal
cd /d "%~dp0client"
if not exist node_modules (
  call npm.cmd ci
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
call npm.cmd run dev
if errorlevel 1 pause
endlocal
