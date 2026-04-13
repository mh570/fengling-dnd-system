@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d %~dp0
echo Starting with Java 17...
java -version
echo.
java -jar target\remote-1.0.0.jar
