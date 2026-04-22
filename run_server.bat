@echo off
title EduSync Server
color 0B

echo.
echo  ============================================
echo    EduSync Server - Starting on port 5000
echo  ============================================
echo.

:: Create necessary directories
if not exist logs\server  mkdir logs\server
if not exist logs\history mkdir logs\history
if not exist files\received mkdir files\received

:: Check if compiled
if not exist out\classes\server\ChatServer.class (
    echo  Classes not found. Building first...
    call build.bat
    if errorlevel 1 exit /b 1
)

echo  Server is starting... Press Ctrl+C to stop.
echo.

java -cp out\classes server.ChatServer

echo.
echo  Server stopped.
pause
