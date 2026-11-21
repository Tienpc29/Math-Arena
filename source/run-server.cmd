@echo off
setlocal
cd /d "%~dp0server"
where mvn.cmd >nul 2>nul
if errorlevel 1 (
  call mvnw.cmd spring-boot:run
) else (
  call mvn.cmd spring-boot:run
)
if errorlevel 1 pause
endlocal
