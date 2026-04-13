@echo off
chcp 65001 >nul
setlocal

REM 设置 Java 17
set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%

REM 设置 Maven
set MAVEN_HOME=E:\apache-maven-3.8.4
set PATH=%MAVEN_HOME%\bin;%PATH%

cd /d C:\Users\mh570\Desktop\fengling\backend

echo ===== 环境检查 =====
java -version
echo.
mvn -version
echo.

echo ===== 开始编译打包 =====
mvn clean package -DskipTests

echo.
echo ===== 检查 JAR 文件 =====
dir target\*.jar 2>nul || echo 未生成 JAR 文件

pause
