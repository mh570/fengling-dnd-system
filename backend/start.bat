@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
start "Fengling Backend" java -jar target\remote-1.0.0.jar