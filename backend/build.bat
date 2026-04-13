@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set PATH=%JAVA_HOME%\bin;E:\apache-maven-3.8.4\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
call mvn clean package -DskipTests
pause