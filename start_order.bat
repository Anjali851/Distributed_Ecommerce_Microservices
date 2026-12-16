@echo off
cd /d "%~dp0"
title Order Service & 2PC Coordinator (Port 8002)
echo Starting Order Service on Port 8002...
java -cp bin order.OrderService
pause
