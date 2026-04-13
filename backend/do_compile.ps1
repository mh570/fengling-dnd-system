# Clean and compile script
$ErrorActionPreference = "Continue"

# Delete target
Remove-Item -Recurse -Force "C:\Users\mh570\Desktop\fengling\backend\target" -ErrorAction SilentlyContinue
Write-Host "Deleted target directory"

# Find spring-web jar
$m2Repo = "C:\Users\mh570\.m2\repository"
$springDirs = Get-ChildItem "$m2Repo\org\springframework\spring-web" -Directory
if ($springDirs) {
    Write-Host "Found spring-web versions:"
    $springDirs | ForEach-Object { Write-Host "  $($_.Name)" }
}

# Now compile
$env:JAVA_HOME = "C:\Users\mh570\.jdks\openjdk-17.0.1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

cd "C:\Users\mh570\Desktop\fengling\backend"
& "E:\apache-maven-3.8.4\bin\mvn.cmd" clean compile