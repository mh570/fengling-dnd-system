@echo off
chcp 65001 >nul
echo ========================================
echo 凤铃项目 - 阿里云自动部署脚本
echo ========================================
echo.

set SERVER_IP=8.210.58.98
set SERVER_USER=root
set SERVER_PASS=15949591569aA!
set LOCAL_JAR=C:\Users\mh570\Desktop\fengling\backend\target\remote-1.0.0.jar
set APP_DIR=/opt/fengling

echo [步骤1] 检查本地文件...
if not exist "%LOCAL_JAR%" (
    echo 错误：后端 JAR 文件不存在
    echo 请先编译后端项目
    pause
    exit /b 1
)
echo JAR 文件存在: %LOCAL_JAR%
echo.

echo [步骤2] 创建服务器目录...
echo 请在 PuTTY 或 PowerShell 中执行以下命令：
echo ssh %SERVER_USER%@%SERVER_IP%
echo 密码: %SERVER_PASS%
echo.
echo 执行：
echo.
echo   mkdir -p %APP_DIR%/backend %APP_DIR%/frontend
echo   yum install -y java-17-openjdk nginx mysql-server redis
echo   systemctl enable mysqld redis nginx ^&^& systemctl start mysqld redis nginx
echo.
echo [步骤3] 上传文件（使用 scp）...
echo 在新窗口执行：
echo.
echo   scp "%LOCAL_JAR%" %SERVER_USER%@%SERVER_IP%:%APP_DIR%/backend/
echo.
echo [步骤4] 启动后端...
echo SSH 登录后执行：
echo.
echo   cd %APP_DIR%/backend
echo   nohup java -jar remote-1.0.0.jar ^> app.log 2^>^&1 ^&"
echo   tail -f app.log
echo.
echo ========================================
echo 手动步骤完成！有问题请告诉我
echo ========================================
pause
