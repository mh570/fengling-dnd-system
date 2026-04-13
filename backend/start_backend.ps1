$env:JAVA_HOME = 'C:\Users\mh570\.jdks\openjdk-17.0.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
Set-Location 'C:\Users\mh570\Desktop\fengling\backend'
& 'C:\Users\mh570\.jdks\openjdk-17.0.1\bin\java.exe' -jar target\remote-1.0.0.jar
