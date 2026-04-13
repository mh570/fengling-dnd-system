# 凤铃远程管理系统

一个基于 **Vue 3 + Spring Boot** 的远程电脑管理系统，支持进程查看、系统资源监控、安全登录。

## 功能特性

- **安全登录**：账号密码登录，4次失败后锁定1天，防暴力破解
- **JWT 自动登录**：Token 有效期7天，无需重复登录
- **系统概览**：实时 CPU、内存、磁盘使用率，ECharts 动态图表
- **进程管理**：查看所有进程、按 CPU/内存排序、关键字搜索、结束进程
- **自动刷新**：进程列表支持5秒自动刷新
- **暗色主题**：专业暗色 UI 设计

## 技术栈

| 端 | 技术 |
|---|---|
| 前端 | Vue 3 + TypeScript + Vite + Element Plus + ECharts |
| 后端 | Spring Boot 3 + Spring Security + JWT + OSHI |

## 快速启动

### 方式一：一键启动（Windows）

```bat
双击运行 start.bat
```

### 方式二：手动启动

**后端**（需要 JDK 17+ 和 Maven）：
```bash
cd backend
mvn spring-boot:run
```

**前端**（需要 Node.js 18+）：
```bash
cd frontend
npm install
npm run dev
```

## 访问地址

- 前端：http://localhost:5173
- 后端 API：http://localhost:8080

## 默认账号

| 账号 | 密码 |
|---|---|
| admin | admin123 |

> 可在 `backend/src/main/resources/application.yml` 中修改默认账号密码

## 安全特性

- 登录失败 **4次** 后锁定 **1天**
- JWT Token 7天有效，支持自动续期验证
- Spring Security 保护所有 API 接口
- CORS 跨域配置

## API 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /api/auth/login | 登录 |
| GET | /api/auth/verify | 验证 Token |
| GET | /api/system/info | 系统资源信息 |
| GET | /api/system/processes | 获取进程列表 |
| DELETE | /api/system/processes/{pid} | 结束进程 |

## 修改配置

编辑 `backend/src/main/resources/application.yml`：

```yaml
admin:
  username: admin    # 修改用户名
  password: admin123 # 修改密码

security:
  login:
    max-fail-attempts: 4    # 最大失败次数
    lock-duration: 86400000 # 锁定时长（毫秒，1天）

jwt:
  expiration: 604800000 # Token有效期（毫秒，7天）
```
