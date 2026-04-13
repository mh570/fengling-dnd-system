$env:JAVA_HOME = 'C:\Users\mh570\.jdks\openjdk-17.0.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location 'C:\Users\mh570\Desktop\fengling\backend'
& 'E:\apache-maven-3.8.4\bin\mvn.cmd' clean package -DskipTests
