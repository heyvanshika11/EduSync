@echo off
title EduSync Client
color 0D

echo.
echo  ============================================
echo    EduSync Client - Launching GUI
echo  ============================================
echo.

:: Create necessary directories
if not exist logs\client   mkdir logs\client
if not exist files\downloads mkdir files\downloads

:: Check if compiled
if not exist out\classes\client\ChatClientGUI.class (
    echo  Classes not found. Building first...
    call build.bat
    if errorlevel 1 exit /b 1
)

echo  Launching client GUI...
echo.

java -cp out\classes -Dfile.encoding=UTF-8 client.ChatClientGUI

echo.
echo  Client closed.
pause
