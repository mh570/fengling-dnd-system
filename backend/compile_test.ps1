# 构建Maven classpath
$m2 = 'C:\Users\mh570\.m2\repository'
$cp = @()

# Spring Boot
$cp += Get-ChildItem "$m2\org\springframework\boot\spring-boot-starter-web\3.2.3\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
$cp += Get-ChildItem "$m2\org\springframework\boot\spring-boot-starter\3.2.3\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
$cp += Get-ChildItem "$m2\org\springframework\spring-web\6.1.4\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
$cp += Get-ChildItem "$m2\org\springframework\spring-context\6.1.4\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1

# Jackson
$cp += Get-ChildItem "$m2\com\fasterxml\jackson\core\jackson-databind\2.15.4\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
$cp += Get-ChildItem "$m2\com\fasterxml\jackson\core\jackson-core\2.15.4\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1

# Lombok
$cp += Get-ChildItem "$m2\org\projectlombok\lombok\1.18.30\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1

# JPA
$cp += Get-ChildItem "$m2\jakarta\persistence\jakarta.persistence-api\3.1.0\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
$cp += Get-ChildItem "$m2\jakarta\validation\jakarta.validation-api\3.0.0\*.jar" -ErrorAction SilentlyContinue | Select-Object -First 1

$cpStr = ($cp.FullName -join ';')

# 编译
$srcDir = 'C:\Users\mh570\Desktop\fengling\backend\src\main\java'
$outDir = 'C:\Users\mh570\Desktop\fengling\backend\target\classes'

& "C:\Users\mh570\.jdks\openjdk-17.0.1\bin\javac.exe" -cp $cpStr -d $outDir "$srcDir\com\fengling\remote\entity\ApiResponse.java" 2>&1