@echo off
cd /d "%~dp0"
title Flipkart Client Console
echo Starting Flipkart Interactive Client...
java -cp bin client.FlipkartClient
pause
