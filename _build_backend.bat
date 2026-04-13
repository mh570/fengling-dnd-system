@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set Path=C:\Users\mh570\.jdks\openjdk-17.0.1\bin;%Path%
cd /d C:\Users\mh570\Desktop\fengling\backend
mvn clean package -DskipTests
echo BUILD_EXIT_CODE: %ERRORLEVEL%
pause
