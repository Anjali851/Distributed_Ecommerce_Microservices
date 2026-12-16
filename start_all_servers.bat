@echo off
cd /d "%~dp0"
title Flipkart Distributed System Master
echo =========================================================
echo   Starting Flipkart Distributed Microservices Architecture
echo =========================================================
echo.

:: 1. Compile Java Code
echo [1/2] Compiling Java source files...
if not exist bin mkdir bin
javac -d bin -sourcepath src src\common\*.java src\catalog\*.java src\payment\*.java src\order\*.java src\gateway\*.java src\client\*.java src\test\*.java src\web\*.java src\main\*.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed! Please check your JDK installation.
    pause
    exit /b
)
echo       Build successful!
echo.

:: 2. Run Unified Master Controller
echo [2/2] Launching Flipkart Distributed Master Controller...
echo.
java -cp bin main.FlipkartSystemMaster
pause
