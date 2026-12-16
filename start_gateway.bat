@echo off
cd /d "%~dp0"
title API Gateway Server (Port 8000)
echo Starting API Gateway on Port 8000...
java -cp bin gateway.ApiGatewayServer
pause
