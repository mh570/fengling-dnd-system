@echo off
chcp 65001 >nul
set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Using Java:
java -version
echo.
echo Compiling:
call mvn.cmd clean package -DskipTests
echo.
echo Build done.
pause
