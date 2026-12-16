@echo off
cd /d "%~dp0"
title Flipkart Flash Sale Stress Test
echo Starting Flash Sale Multi-threaded Concurrency Simulation...
java -cp bin test.FlashSaleSimulation
pause
