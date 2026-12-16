@echo off
cd /d "%~dp0"
title Build Flipkart Distributed System
echo ===================================================
echo   Compiling Flipkart Distributed Java Sockets Code  
echo ===================================================
if not exist bin mkdir bin
javac -d bin -sourcepath src src\common\*.java src\catalog\*.java src\payment\*.java src\order\*.java src\gateway\*.java src\client\*.java src\test\*.java src\web\*.java src\main\*.java
if %ERRORLEVEL% EQU 0 (
    echo [SUCCESS] All Java source files compiled successfully into 'bin/' directory!
) else (
    echo [ERROR] Compilation failed.
)
pause
