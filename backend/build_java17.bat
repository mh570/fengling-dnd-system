@echo off
chcp 65001
cd /d C:\Users\mh570\Desktop\fengling\backend
echo Using Java 17:
E:\java\bin\java.exe -version
echo.
echo Compiling with classworlds launcher:
E:\java\bin\java.exe -classpath E:\apache-maven-3.8.4\boot\plexus-classworlds-2.6.0.jar "-Dclassworlds.conf=E:\apache-maven-3.8.4\bin\m2.conf" "-Dmaven.home=E:\apache-maven-3.8.4" "-Dmaven.multiModuleProjectDirectory=C:\Users\mh570\Desktop\fengling\backend" org.codehaus.plexus.classworlds.launcher.Launcher clean package -DskipTests
echo.
echo Done.
pause
