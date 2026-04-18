@echo off
setlocal enabledelayedexpansion

echo === Smart ERP System – Setup (Backend + Frontend) ===

set ROOT_DIR=%~dp0
REM Remove trailing backslash if present
if "%ROOT_DIR:~-1%"=="\" set ROOT_DIR=%ROOT_DIR:~0,-1%

echo.
echo 1^) Building backend with Maven...
cd /d "%ROOT_DIR%\modules\backend\erp-backend"
mvn clean install -DskipTests
if errorlevel 1 goto :error

echo.
echo 2^) Installing frontend dependencies...
cd /d "%ROOT_DIR%\modules\frontend\erp-web"
npm install
if errorlevel 1 goto :error

echo.
echo ✅ Setup complete.
echo.
echo To run the backend:
echo   cd modules\backend\erp-backend
echo   mvn spring-boot:run
echo.
echo To run the frontend:
echo   cd modules\frontend\erp-web
echo   npm run dev
echo.
goto :eof

:error
echo.
echo Setup failed. Please check the error messages above.
exit /b 1

