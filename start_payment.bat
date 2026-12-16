@echo off
cd /d "%~dp0"
title Payment Service (Port 8003)
echo Starting Payment Service on Port 8003...
java -cp bin payment.PaymentService
pause
