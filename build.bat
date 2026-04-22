@echo off
title EduSync Build Tool
color 0A

echo.
echo  ============================================
echo    EduSync - Build System
echo  ============================================
echo.

:: Clean previous build
if exist out (
    echo  [1/4] Cleaning previous build...
    rmdir /s /q out
)
mkdir out
mkdir out\classes

echo  [2/4] Compiling common package...
javac -d out\classes src\common\*.java
if errorlevel 1 goto compile_error

echo  [3/4] Compiling server package...
javac -d out\classes -cp out\classes src\server\*.java
if errorlevel 1 goto compile_error

echo  [4/4] Compiling client package...
javac -d out\classes -cp out\classes src\client\*.java
if errorlevel 1 goto compile_error

echo.
echo  ============================================
echo    Build SUCCESSFUL!
echo  ============================================
echo.
echo  To start the server: .\run_server.bat
echo  To start a client:   .\run_client.bat
echo.
goto :end

:compile_error
echo.
echo  ============================================
echo    BUILD FAILED - Check errors above!
echo  ============================================
echo.
exit /b 1

:end
pause
