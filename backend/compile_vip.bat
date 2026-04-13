@echo off
cd /d C:\Users\mh570\Desktop\fengling\backend
set "JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Java version:
java -version
echo.
echo Running Maven:
E:\apache-maven-3.8.4\bin\mvn.cmd clean package -DskipTests
echo.
echo Build finished. Check target folder.
dir target\remote*.jar
pause