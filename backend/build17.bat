@echo off
set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Using Java:
java -version
echo.
echo Building:
mvn clean package -DskipTests
echo.
echo Build done. Checking target:
dir target\classes\com\fengling\remote\entity 2>nul || echo Classes directory empty
pause
