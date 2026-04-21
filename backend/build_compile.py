import subprocess
import os

# 设置环境变量
env = os.environ.copy()
env['JAVA_HOME'] = r'E:\java'
env['PATH'] = r'E:\java\bin;' + env.get('PATH', '')

# 运行 Maven
result = subprocess.run(
    [r'E:\apache-maven-3.8.4\bin\mvn.cmd', 'clean', 'package', '-DskipTests'],
    env=env,
    cwd=r'C:\Users\mh570\Desktop\fengling\backend',
    capture_output=True,
    text=True
)

print("STDOUT:")
print(result.stdout)
print("\nSTDERR:")
print(result.stderr)
print("\nReturn code:", result.returncode)
