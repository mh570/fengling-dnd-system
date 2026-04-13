@echo off
setlocal
set "JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1"
set "M2_HOME=E:\apache-maven-3.8.4"
set "PATH=%JAVA_HOME%\bin;%M2_HOME%\bin;%PATH%"
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Building with Java 17...
call mvn clean package -DskipTests
echo.
echo Build finished. Checking JAR...
if exist "target\remote-1.0.0.jar" (
    echo JAR found!
) else (
    echo JAR not found!
)
endlocal
