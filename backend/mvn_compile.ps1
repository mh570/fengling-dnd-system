$env:JAVA_HOME = 'C:\Users\mh570\.jdks\openjdk-17.0.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location 'C:\Users\mh570\Desktop\fengling\backend'
Write-Host "Using Java:"
java -version 2>&1
Write-Host "`nBuilding (skipping clean)..."
mvn compile -DskipTests 2>&1
Write-Host "`nBuild complete."
