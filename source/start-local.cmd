@echo off
setlocal
start "Math Arena - Backend" cmd /k call "%~dp0run-server.cmd"
start "Math Arena - Frontend" cmd /k call "%~dp0run-client.cmd"
echo Open http://localhost:5173 after both servers are ready.
endlocal
