# 实验室共享设备平台：成员 A 完整源码

覆盖 **US-01 / Story 1.1、US-02 / Story 1.2、US-03 / Story 1.3**。采用 Vue 3、TypeScript、Spring Boot 3.3.5、Java 17、MySQL 8，包含前后端、认证公共组件、数据库迁移、自动化测试和联调脚本。

原始工作区没有业务代码，本交付为可独立启动的 A 模块基线。团队集成时合并为一个 Spring Boot 应用、一个 Vue 应用、同一个 MySQL 数据库；B/C/D 在此基础上接入设备、预约、使用业务。

## 1. 目录

```text
backend/
  pom.xml
  src/main/java/com/lab/share/auth/
    config/             安全配置、UTC时钟、管理员首次初始化
    controller/         A模块接口、健康检查
    dto/                白名单请求字段、响应模型、输入校验
    entity/             用户、登录会话
    exception/          统一JSON错误
    repository/         用户查询、行锁、会话撤销
    security/           JWT、数据库会话、CurrentUser
    service/            注册、登录、资料、启停事务
  src/main/resources/db/migration/V1__accounts_and_sessions.sql
  src/test/             接口集成测试与独立H2测试库
frontend/
  src/api/              公共Bearer请求和错误处理
  src/stores/           身份、角色、令牌状态
  src/router/           登录/管理员路由检查
  src/views/            登录、注册、资料、用户管理
docs/
  contracts/openapi.json
  A-module-handoff.md
  verification.md
scripts/
  start-backend.ps1     从本地.env读取配置后启动
  smoke.mjs             真实部署的HTTP检查
compose.yaml            可选MySQL 8开发环境
.env.example            本地配置模板
```

## 2. 准备环境

- JDK **17**、Maven **3.9+**。
- Node.js **22.18+**（或24）、npm。
- MySQL **8.0+**；也可用 Docker Compose 启动交付中的 MySQL。

分别打开 `frontend` 与 `backend`，不需要若依基础项目。复制 `.env.example` 为 `.env`，填入自己的 DB_PASSWORD、MYSQL_ROOT_PASSWORD、JWT_SECRET、ADMIN_PASSWORD。JWT_SECRET 至少32字节，可用下面命令生成后保存到本地 `.env`：

```bash
node -e "console.log(require('node:crypto').randomBytes(48).toString('base64url'))"
```

`.env` 已加入忽略规则。没有内置管理员密码。首次启动指定 ADMIN_USERNAME、ADMIN_PASSWORD 创建管理员；以后可移除这两个环境变量。重启不重设已有管理员密码，也不把同名普通用户提升为管理员。

### 已有 MySQL

创建独立数据库 `lab_share`，字符集 utf8mb4、引擎 InnoDB，给应用账号该库的建表、索引、查询和写入权限。将 `.env` 中 DB_URL 改为实际地址。Flyway 自动执行 V1 迁移，Hibernate 只校验表结构，不自动改表。

### Docker MySQL（可选）

在项目根目录执行：

```bash
docker compose up -d mysql
```

默认映射本机3307，与已有3306服务分开；`.env.example` 的 DB_URL 已匹配此端口。数据使用持久卷，修改 `.env` 不会重设已初始化卷内的数据库密码。

## 3. 启动

Windows PowerShell，在项目根目录执行：

```powershell
./scripts/start-backend.ps1
```

脚本把本地 `.env` 的允许项加载到后端进程环境，再运行 Maven。也可在 IDE 的运行配置中设置环境变量，从 `LabShareApplication` 启动。

Linux/macOS 在终端或 IDE 配置 DB_URL、DB_USERNAME、DB_PASSWORD、JWT_SECRET、ADMIN_USERNAME、ADMIN_PASSWORD 后执行：

```bash
cd backend
mvn spring-boot:run
```

另开终端：

```bash
cd frontend
npm ci
npm run dev
```

访问 `http://localhost:5173`。后端为 `http://localhost:8080`。开发服务器将前端 `/api` 请求转发到后端并去掉该前缀；后端业务路径仍按契约使用 `/login`、`/lab/...`。

生产前端运行 `npm run build`，部署 dist，并将 `/api` 反向代理到后端，为 Vue history 路由设置 index.html 回退。后端用 `mvn package` 生成可运行 JAR。生产环境使用 HTTPS 与独立环境密钥。

## 4. 功能和接口

| 故事 | 方法与路径 | 返回/权限 |
| --- | --- | --- |
| US-01 | POST `/register` | 仅创建user；code/msg |
| US-01 | POST `/login` | 顶层token |
| US-01 | GET `/captchaImage` | captchaEnabled=false，当前关闭验证码 |
| US-01 | POST `/logout` | 撤销当前会话 |
| US-02 | GET `/system/user/profile` | data为本人资料 |
| US-02 | PUT `/system/user/profile` | 仅nickName/email/phonenumber/sex |
| US-03 | GET `/getInfo` | 顶层user/roles/permissions |
| US-03 | GET `/getRouters` | data菜单数组 |
| US-03 | GET `/lab/accounts/users` | 仅admin；data数组 |
| US-03 | PUT `/lab/accounts/users/{userId}/status` | 仅admin；管理员受保护 |
| 公共 | GET `/lab/health` | 公开，status=UP |
| 公共 | GET `/lab/overview` | 登录后返回项目名与角色 |

未知写入字段返回400：注册提交role、修改资料提交userId/status/password均被拒绝。注册用户名为3～30位字母/数字/下划线，转为小写；密码8～64字符，UTF-8至多72字节。手机号可空或为11位大陆手机号；邮箱可空或符合邮箱格式。

成功HTTP状态与JSON code均为200。错误使用对应非2xx状态与相同code：未认证401、越权403、不存在404、用户名重复409。一般数据库错误不会被伪装成用户名重复。

## 5. 安全与一致性

密码使用BCrypt；JWT使用HS256，默认2小时有效，可通过 TOKEN_TTL 配置，最多7天。auth_session只保存令牌SHA-256摘要、用户ID、过期时间。每次受保护请求同时检查签名、数据库会话、账号状态。

退出撤销当前会话；停用在同一事务内撤销该用户全部会话。重新启用必须重新登录，旧令牌不会恢复。相同数据库与密钥支持多实例，重启不丢失有效会话。每小时清理过期会话。

登录签发与启停锁定同一用户行；资料更新重新锁定并只改白名单字段，避免旧身份快照覆盖启停状态。不提供删除用户接口，保留历史关联的userId。B/C/D继续按共同约定实现设备→预约的锁顺序。

## 6. 测试和交接

```bash
cd backend
mvn test
```

默认测试使用内存H2的MySQL模式，执行同一Flyway迁移，不连接本地MySQL，不需要真实管理员密码。

```bash
cd frontend
npm run build
```

真实后端启动后，在项目根目录运行：

```bash
node scripts/smoke.mjs
```

如果设置 SMOKE_ADMIN_USERNAME、SMOKE_ADMIN_PASSWORD，脚本追加启停与旧令牌失效检查。只操作其新建的合成测试账号，保留该账号；输出检查数量与账号名，不输出令牌。建议使用独立联调环境。

实际结果见 [验证记录](docs/verification.md)；B/C/D接入方式和共享契约补充见 [A模块交接说明](docs/A-module-handoff.md)。

## 7. 评分与开发过程材料（2026-11-24 补充）

- [A 交付核查与剩余事项](docs/A-delivery-checklist.md)
- [根目录人机决策日志](decision-log.md)
- [A 范围 PRD](_bmad-output/planning-artifacts/PRD.md)
- [架构决策 ADR](docs/architecture-decisions.md)、[需求到测试追溯](docs/traceability.md)、[故事与验收](docs/stories-and-acceptance.md)
- [评审及交叉检查](docs/review-and-handoff.md)、[原始证据索引](docs/evidence/README.md)、[演示与协作](docs/demo-and-collaboration.md)
- [实验 A 协议](docs/experiment-a/protocol.md)、[复盘与实验状态](retrospective.md)

这些是根据现存证据补齐的交付材料，不倒填为历史预规划或人工验收。实验 B 按用户转述的老师后续通知免做；实验 A 五项指标已确认，正式对照仍未完成。生产代码保持原样，开放问题如实登记。


## 最终提交入口（2026-12-02）

请先读[提交说明](00-提交说明.md)和[实验A结果报告](experiments/实验A-结果报告.md)。早期的未执行/待启动描述保留为历史阶段状态，最终状态与跨日限制以这两份文件为准。
