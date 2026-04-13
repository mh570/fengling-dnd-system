@echo off
chcp 65001 > nul
echo ============================================
echo   凤铃远程管理系统 - 启动脚本
echo ============================================
echo.

:: 设置 Java 17 环境
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set Path=%JAVA_HOME%\bin;%Path%
echo [INFO] Java: %JAVA_HOME%
echo.

:: 启动后端
echo [1/2] 启动 Spring Boot 后端 (端口 8080)...
start "凤铃-后端" cmd /k "set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1 && set Path=C:\Users\mh570\.jdks\openjdk-17.0.1\bin;%%Path%% && cd /d %~dp0backend && mvn spring-boot:run"

:: 等待后端启动
echo 等待后端启动 (10秒)...
timeout /t 10 /nobreak > nul

:: 安装前端依赖（首次运行）
if not exist "%~dp0frontend\node_modules" (
    echo [2/2] 安装前端依赖...
    cd /d %~dp0frontend
    call npm install
)

:: 启动前端
echo [2/2] 启动 Vue 前端 (端口 5173)...
start "凤铃-前端" cmd /k "cd /d %~dp0frontend && npm run dev"

echo.
echo ============================================
echo   服务已启动！
echo   前端访问地址: http://localhost:5173
echo   后端接口地址: http://localhost:8080
echo   默认账号: admin / admin123
echo ============================================
echo.
pause
