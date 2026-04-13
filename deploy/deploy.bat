@echo off
chcp 65001 >nul
echo ========================================
echo 凤铃项目 - 阿里云一键部署脚本
echo ========================================
echo.

:: 配置
set SERVER_IP=8.210.58.98
set SERVER_USER=root
set SERVER_PASS=15949591569aA!
set JAR_FILE=remote-1.0.0.jar
set APP_DIR=/opt/fengling

echo 正在连接服务器: %SERVER_IP%
echo.

:: 使用 PowerShell 的 Start-Process 调用 SSH（交互式）
echo 请在 SSH 终端中执行以下命令（粘贴全部）：
echo ================================================
echo.
powershell -Command "Write-Host 'mkdir -p /opt/fengling/backend /opt/fengling/frontend' -ForegroundColor Yellow"
echo.
powershell -Command "Write-Host 'yum update -y ^&^& yum install -y java-17-openjdk java-17-openjdk-devel nginx redis wget' -ForegroundColor Yellow"
echo.
powershell -Command "Write-Host 'systemctl enable mysqld redis nginx ^&^& systemctl start mysqld redis nginx' -ForegroundColor Yellow"
echo.
powershell -Command "Write-Host 'mysql -e \"CREATE DATABASE IF NOT EXISTS fengling CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;\"' -ForegroundColor Yellow"
echo.
powershell -Command "Write-Host 'mysql -e \"CREATE USER IF NOT EXISTS '"'"'fengling'"'"'@'"'"'localhost'"'"' IDENTIFIED BY '"'"'fengling123'"'"';\"' -ForegroundColor Yellow"
echo.
powershell -Command "Write-Host 'mysql -e \"GRANT ALL ON fengling.* TO '"'"'fengling'"'"'@'"'"'localhost'"'"';\"' -ForegroundColor Yellow"
echo.
powershell -Command "Write-Host 'mysql -e \"FLUSH PRIVILEGES;\"' -ForegroundColor Yellow"
echo.
echo ================================================
echo.
echo 完成后告诉我，我帮你上传文件并启动！
echo.
pause
