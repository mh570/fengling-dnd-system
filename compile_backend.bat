@echo off
set "JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1"
set "MAVEN=E:\apache-maven-3.8.4"
set "PATH=%JAVA_HOME%\bin;%MAVEN%\bin;%PATH%"
cd /d "C:\Users\mh570\Desktop\fengling\backend"
call mvn clean package -DskipTests
echo.
echo ===== BUILD DONE =====
pause