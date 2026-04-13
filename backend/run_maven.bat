@echo off
echo Starting compilation with Java 17...
set JAVA_TOOL_OPTIONS=-Dfile.encoding=UTF-8
set JAVA_HOME=C:\Users\mh570\.jdks\openjdk-17.0.1
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo JAVA_HOME=%JAVA_HOME%
echo Java version:
java -version
echo.
echo Running Maven compile...
E:\apache-maven-3.8.4\bin\mvn.cmd clean compile -DskipTests
echo.
echo Compilation done.
pause