@echo off
set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Using Java:
java -version
echo.
echo Building with Maven:
call mvn clean package -DskipTests
if %ERRORLEVEL% neq 0 (
    echo Build failed!
    pause
    exit /b 1
)
echo.
echo Build successful. Checking for jar file:
dir target\*.jar
echo.
echo Starting application:
java -jar target\remote-1.0.0.jar
pause
