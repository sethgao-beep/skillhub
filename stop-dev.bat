@echo off
title SkillHub - Dev Environment Stopper
echo ==================================================
echo Stopping Docker Backend Services...
echo ==================================================
docker compose -p skillhub -f docker-compose.yml -f docker-compose.staging.yml down

echo.
echo ==================================================
echo Environment stopped successfully.
echo ==================================================
timeout /t 3
