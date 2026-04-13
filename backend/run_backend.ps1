$env:JAVA_HOME = "C:\Users\mh570\.jdks\openjdk-17.0.1"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$proc = Start-Process -FilePath "java" -ArgumentList "-jar", "C:\Users\mh570\Desktop\fengling\backend\target\remote-1.0.0.jar" -WorkingDirectory "C:\Users\mh570\Desktop\fengling\backend" -PassThru
Start-Sleep -Seconds 10
if (-not $proc.HasExited) {
    Write-Host "Backend running, PID:" $proc.Id
} else {
    Write-Host "Process exited with code:" $proc.ExitCode
}