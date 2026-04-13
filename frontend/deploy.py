import zipfile
import os
import paramiko

# 服务器信息
host = '8.210.58.98'
port = 22
username = 'root'
password = ''  # 如果需要密码的话

# 本地 ZIP 文件
local_zip = r'C:\Users\mh570\Desktop\fengling\frontend\fengling-dist.zip'

# 连接到服务器并解压部署
ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())

# 使用密钥连接
key = paramiko.RSAKey.from_private_key_file(os.path.expanduser('~/.ssh/id_rsa'))
ssh.connect(host, port=port, username=username, pkey=key)

# 解压到临时目录
stdin, stdout, stderr = ssh.exec_command('cd /root && python3 -c "import zipfile; zipfile.ZipFile(\'fengling-dist.zip\').extractall(\'fengling-new\')"')
print(stdout.read().decode())
print(stderr.read().decode())

# 复制到网站目录
stdin, stdout, stderr = ssh.exec_command('cp -r /root/fengling-new/* /www/wwwroot/fengling/ 2>/dev/null || mkdir -p /www/wwwroot/fengling && cp -r /root/fengling-new/* /www/wwwroot/fengling/')
print(stdout.read().decode())
print(stderr.read().decode())

# 验证
stdin, stdout, stderr = ssh.exec_command('ls /www/wwwroot/fengling/ | head -5')
print('网站目录文件:', stdout.read().decode())

ssh.close()
print('部署完成!')
