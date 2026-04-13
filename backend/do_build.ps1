$env:JAVA_HOME = "C:\Users\mh570\.jdks\openjdk-17.0.1"
$env:PATH = "$env:JAVA_HOME\bin;E:\apache-maven-3.8.4\bin;$env:PATH"

cd "C:\Users\mh570\Desktop\fengling\backend"
Write-Host "Using JAVA_HOME: $env:JAVA_HOME"
Write-Host "Java version:"
& "$env:JAVA_HOME\bin\java.exe" -version

Write-Host "`nStarting Maven build..."
mvn clean package -DskipTests
