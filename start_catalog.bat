@echo off
cd /d "%~dp0"
title Catalog Service (Port 8001)
echo Starting Catalog Service on Port 8001...
java -cp bin catalog.CatalogService
pause
