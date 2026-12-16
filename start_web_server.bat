@echo off
cd /d "%~dp0"
title Flipkart Web Dashboard Server (Port 8080)
echo Starting Flipkart Web UI Server on http://localhost:8080...
start http://localhost:8080
java -cp bin web.FlipkartWebServer
pause
