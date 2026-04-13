@echo off
set JAVA_HOME=E:\java
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Starting backend with Java 17...
java -jar target\remote-1.0.0.jar
