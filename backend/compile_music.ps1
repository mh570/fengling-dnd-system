# 构建classpath并编译Service类
$m2 = "C:\Users\mh570\.m2\repository"
$projectDir = "C:\Users\mh570\Desktop\fengling\backend"

# 必需的依赖
$cp = @(
    "$m2\org\springframework\boot\spring-boot-starter-web\3.2.3\spring-boot-starter-web-3.2.3.jar",
    "$m2\org\springframework\boot\spring-boot-starter\3.2.3\spring-boot-starter-3.2.3.jar",
    "$m2\org\springframework\spring-web\6.1.4\spring-web-6.1.4.jar",
    "$m2\org\springframework\spring-context\6.1.4\spring-context-6.1.4.jar",
    "$m2\com\fasterxml\jackson\core\jackson-databind\2.15.4\jackson-databind-2.15.4.jar",
    "$m2\org\projectlombok\lombok\1.18.30\lombok-1.18.30.jar",
    "$projectDir\target\classes"
)

$cpStr = $cp -join ";"
Write-Host "Classpath: $cpStr"

# 编译 MusicService
$javac = "C:\Users\mh570\.jdks\openjdk-17.0.1\bin\javac.exe"
& $javac -cp $cpStr -d "$projectDir\target\classes" -encoding UTF-8 "$projectDir\src\main\java\com\fengling\remote\service\MusicService.java"