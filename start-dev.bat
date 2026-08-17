@echo off
title SkillHub - Dev Environment Starter
echo ==================================================
echo [1/2] Starting Docker Backend Services...
echo ==================================================
docker compose -p skillhub -f docker-compose.yml -f docker-compose.staging.yml up -d --wait server

if %ERRORLEVEL% neq 0 (
    echo.
    echo [ERROR] Failed to start Docker backend services!
    echo Please make sure Docker Desktop is running.
    echo.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo ==================================================
echo [2/2] Starting Local Frontend Dev Server...
echo ==================================================
cd web
start "SkillHub Frontend" cmd /k pnpm dev

echo.
echo ==================================================
echo Success! Frontend is starting in a new window.
echo You can access the Web UI at: http://localhost:3000
echo ==================================================
timeout /t 5
