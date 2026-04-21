@echo off
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set PATH=%JAVA_HOME%\bin;%PATH%
echo JAVA_HOME=%JAVA_HOME%
echo Java version:
java -version
cd /d C:\Users\mh570\Desktop\fengling\backend
mvn compile
