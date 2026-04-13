@echo off
chcp 65001 >nul
echo ========================================
echo 凤铃部署 - 上传JAR并启动后端
echo ========================================
echo.

set SERVER_IP=8.210.58.98
set SERVER_USER=root
set SERVER_PASS=15949591569aA!
set JAR_PATH=C:\Users\mh570\Desktop\fengling\backend\target\remote-1.0.0.jar
set APP_DIR=/opt/fengling/backend

echo [1/3] 检查JAR文件...
if not exist "%JAR_PATH%" (
    echo 错误：JAR文件不存在，请先编译后端！
    pause
    exit /b 1
)
echo JAR文件: %JAR_PATH%
echo.

echo [2/3] 上传JAR到服务器...
echo 请在弹出的窗口中输入密码: %SERVER_PASS%
echo.
start cmd /k "scp -o StrictHostKeyChecking=no "%JAR_PATH%" %SERVER_USER%@%SERVER_IP%:%APP_DIR%/"
echo.
echo [3/3] 上传完成后，SSH登录服务器执行：
echo.
echo   cd /opt/fengling/backend
echo   nohup java -jar remote-1.0.0.jar ^> app.log 2^>^&1 ^&"
echo   tail -f app.log
echo.
echo ========================================
echo 上传完成后告诉我，我来测试API！
echo ========================================
pause
