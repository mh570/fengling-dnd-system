$env:JAVA_HOME = "C:\Users\mh570\.jdks\openjdk-17.0.1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

Set-Location "C:\Users\mh570\Desktop\fengling\backend"

Write-Host "Java version:"
& java -version 2>&1

Write-Host "`nMaven version:"
& "E:\apache-maven-3.8.4\bin\mvn.cmd" -version

Write-Host "`nRunning package:"
& "E:\apache-maven-3.8.4\bin\mvn.cmd" package -DskipTests

Write-Host "`nChecking output:"
Get-ChildItem "target\classes\com\fengling\remote\controller" -ErrorAction SilentlyContinue | Select-Object Name