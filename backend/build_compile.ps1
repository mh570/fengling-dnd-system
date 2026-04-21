$env:JAVA_HOME = "E:\java"
$env:PATH = "E:\java\bin;E:\apache-maven-3.8.4\bin;C:\Windows;C:\Windows\System32;C:\Windows\System32\WindowsPowerShell\v1.0"
cd "C:\Users\mh570\Desktop\fengling\backend"
Write-Host "Java version:"
& "$env:JAVA_HOME\bin\java.exe" -version 2>&1
Write-Host "`nMaven version:"
& "E:\apache-maven-3.8.4\bin\mvn.cmd" -version 2>&1
Write-Host "`nBuilding..."
& "E:\apache-maven-3.8.4\bin\mvn.cmd" clean package -DskipTests --no-transfer-progress 2>&1
