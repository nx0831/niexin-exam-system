@echo off
chcp 65001 >nul
title 在线考试系统 - 一键启动
echo ============================================================
echo            在线考试系统  一键启动脚本
echo ============================================================
echo.

REM ---- 1. MySQL (3307) ----
netstat -ano | findstr ":3307" | findstr "LISTENING" >nul
if %errorlevel%==0 (
  echo [1/4] MySQL 已在运行，跳过
) else (
  echo [1/4] 正在启动 MySQL ...
  start "MySQL-3307" "E:\wb\mysql-8.0.29\bin\mysqld.exe" --basedir="E:\wb\mysql-8.0.29" --datadir="E:\wb\mysql-dev\data" --port=3307 --bind-address=127.0.0.1
)

REM ---- 2. Redis (6379) ----
netstat -ano | findstr ":6379" | findstr "LISTENING" >nul
if %errorlevel%==0 (
  echo [2/4] Redis 已在运行，跳过
) else (
  echo [2/4] 正在启动 Redis ...
  start "Redis-6379" "E:\wb\redis\redis-server.exe" "E:\wb\redis\redis.windows.conf" --port 6379
)

echo       等待数据库与缓存就绪（约 8 秒）...
ping 127.0.0.1 -n 9 >nul

REM ---- 3. 后端 (8081) ----
netstat -ano | findstr ":8081" | findstr "LISTENING" >nul
if %errorlevel%==0 (
  echo [3/4] 后端已在运行，跳过
) else (
  echo [3/4] 正在启动后端服务（jar 包，约 15 秒）...
  start "Backend-8081" cmd /c "set JAVA_HOME=E:\wb\jdk-17 && "E:\wb\jdk-17\bin\java.exe" -jar "E:\wb\niexin-exam-system\backend\target\exam-system-0.1.0.jar""
)

REM ---- 4. 前端 (5173) ----
netstat -ano | findstr ":5173" | findstr "LISTENING" >nul
if %errorlevel%==0 (
  echo [4/4] 前端已在运行，跳过
) else (
  echo [4/4] 正在启动前端（Vite，约 10 秒）...
  start "Frontend-5173" cmd /c "cd /d "E:\wb\niexin-exam-system\frontend" && npm run dev"
)

echo.
echo       等待后端与前端就绪（约 22 秒）...
ping 127.0.0.1 -n 23 >nul

echo.
echo ============================================================
echo            启动完成，正在打开浏览器
echo   系统首页   http://localhost:5173
echo   接口文档   http://localhost:8081/doc.html
echo.
echo   演示账号：教师 demo_teacher / 123456
echo            学生 demo_student / 123456
echo ============================================================
echo.
start "" "http://localhost:5173"
start "" "http://localhost:8081/doc.html"
echo  四个服务窗口（MySQL / Redis / 后端 / 前端）请勿关闭。
echo  关闭系统时直接关掉这四个窗口即可。
echo.
pause
