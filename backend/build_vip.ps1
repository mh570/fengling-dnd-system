[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Users\mh570\.jdks\openjdk-17.0.1", "Process")
$env:JAVA_HOME = "C:\Users\mh570\.jdks\openjdk-17.0.1"
$env:PATH = "C:\Users\mh570\.jdks\openjdk-17.0.1\bin;$env:PATH"
& 'E:\apache-maven-3.8.4\bin\mvn.cmd' clean package -DskipTests -f 'C:\Users\mh570\Desktop\fengling\backend\pom.xml'