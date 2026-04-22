@echo off
title EduSync Launcher
color 0B

echo =========================================
echo       Starting EduSync Chat App
echo =========================================

:: Check if the code is compiled, if not, build it.
if not exist out\classes\client\ChatClientGUI.class (
    echo [1/3] Building the project for the first time...
    call build.bat
) else (
    echo [1/3] Project already compiled.
)

:: Check if the server is already running on port 5000
echo [2/3] Checking server status...
netstat -ano | findstr "LISTENING" | findstr ":5000 " >nul
if %errorlevel% neq 0 (
    echo       Server not found. Starting EduSync Server in a new window...
    start "EduSync Server" cmd /c "run_server.bat"
    :: Give the server a moment to start up
    timeout /t 2 /nobreak >nul
) else (
    echo       Server is already running!
)

:: Start a new client
echo [3/3] Launching EduSync Client...
start "EduSync Client" javaw -cp out\classes -Dfile.encoding=UTF-8 client.ChatClientGUI

echo.
echo Done! You can close this window.
exit
