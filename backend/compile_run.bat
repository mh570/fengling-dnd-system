@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Stopping any java processes...
taskkill /F /IM java.exe 2>nul
timeout /t 2 >nul
echo Compiling...
call mvn package -DskipTests
