@echo off
set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
call mvn clean package -DskipTests
pause
