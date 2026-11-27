@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
cd /d "%~dp0"

echo ==========================================
echo  Interview Evaluation System - Launcher
echo ==========================================

set "DB_USER=root"
set "DB_PASS=123456"
set "DB_NAME=interview_system"
set "JAR=interview-backend\target\interview-backend-0.0.1-SNAPSHOT.jar"

rem ---------- locate java ----------
set "JAVA_EXE="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not defined JAVA_EXE for /f "delims=" %%i in ('where java 2^>nul') do if not defined JAVA_EXE set "JAVA_EXE=%%i"
if not defined JAVA_EXE (
  echo [ERROR] Java not found. Install JDK 17 and set JAVA_HOME.
  pause
  exit /b 1
)
echo [INFO] Java: %JAVA_EXE%

rem ---------- locate maven ----------
set "MVN_CMD="
for /f "delims=" %%i in ('where mvn 2^>nul') do if not defined MVN_CMD set "MVN_CMD=%%i"

rem ---------- locate mysql ----------
set "MYSQL_EXE="
if exist "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" set "MYSQL_EXE=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
if not defined MYSQL_EXE for /f "delims=" %%i in ('where mysql 2^>nul') do if not defined MYSQL_EXE set "MYSQL_EXE=%%i"

rem ---------- database ----------
if not defined MYSQL_EXE (
  echo [WARN] mysql client not found, skip database check.
  goto build
)
echo [INFO] Checking database %DB_NAME% ...
"%MYSQL_EXE%" -u %DB_USER% -p%DB_PASS% -N -e "SELECT COUNT(*) FROM %DB_NAME%.sys_user;" >nul 2>&1
if errorlevel 1 (
  echo [INFO] Database missing or empty, importing db\init.sql ...
  "%MYSQL_EXE%" -u %DB_USER% -p%DB_PASS% --default-character-set=utf8mb4 < db\init.sql
  if errorlevel 1 (
    echo [ERROR] Import failed. Check MySQL is running and password in this script.
    pause
    exit /b 1
  )
  echo [INFO] Seed data imported.
) else (
  echo [INFO] Database OK, skip import.
)

:build
rem ---------- build backend ----------
if exist "%JAR%" (
  echo [INFO] Backend jar found, skip build.
  goto start
)
if not defined MVN_CMD (
  echo [ERROR] Backend jar missing and mvn not found.
  echo         Open interview-backend in IDEA and run Maven package, then retry.
  pause
  exit /b 1
)
echo [INFO] Building backend, please wait ...
call "%MVN_CMD%" -f interview-backend\pom.xml -B -DskipTests clean package
if errorlevel 1 (
  echo [ERROR] Build failed.
  pause
  exit /b 1
)

:start
rem ---------- port check ----------
netstat -ano | findstr ":8080" | findstr "LISTENING" >nul
if not errorlevel 1 (
  echo [WARN] Port 8080 is busy. Another backend may be running.
  echo        Run: netstat -ano ^| findstr :8080   then taskkill /PID xxx /F
  pause
  exit /b 1
)

echo [INFO] Starting backend on 8080 ...
start "Interview Backend" cmd /k ""%JAVA_EXE%" -jar "%JAR%""

if not exist "interview-front\node_modules" (
  echo [INFO] Installing frontend dependencies, first run may take a while ...
  pushd interview-front
  call npm install
  popd
)

echo [INFO] Starting frontend on 5173 ...
start "Interview Front" cmd /k "cd /d %~dp0interview-front && npm run dev"

echo [INFO] Waiting for backend ...
set /a tries=0
:wait
timeout /t 2 >nul
netstat -ano | findstr ":8080" | findstr "LISTENING" >nul
if not errorlevel 1 goto ready
set /a tries+=1
if %tries% lss 20 goto wait
echo [WARN] Backend did not respond in 40s, check the backend window.

:ready
echo.
echo ==========================================
echo  Backend : http://localhost:8080
echo  Frontend: http://localhost:5173
echo  Accounts: teacher01/123456  student01/123456
echo ==========================================
start "" "http://localhost:5173"
echo Press any key to close this launcher window. Services keep running in their own windows.
pause >nul
