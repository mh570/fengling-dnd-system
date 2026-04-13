@echo off
chcp 65001 >nul
setlocal

set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%

cd /d C:\Users\mh570\Desktop\fengling\backend
mvn clean package -DskipTests > build.log 2>&1
type build.log
