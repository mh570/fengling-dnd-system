@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set Path=%JAVA_HOME%\bin;%Path%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Starting backend on port 8080...
"%JAVA_HOME%\bin\java.exe" -jar target\remote-1.0.0.jar
