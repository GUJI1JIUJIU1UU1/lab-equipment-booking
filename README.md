# 实验室共享设备平台

本分支覆盖 A 的 **US-01～03**、B 的 **US-04～06** 、C 的 **US-07～09** 和 D 的 **US-10～12**。采用 Vue 3、TypeScript、Spring Boot 3.3.5、Java 17、MySQL 8，包含前后端、认证公共组件、数据库迁移、自动化测试和联调脚本。

B 的设备目录、数据库迁移、复验命令和联调边界见 [B 模块交接](docs/B-module-handoff.md)。B 模块使用 Codex CLI 0.169.0 和 gpt-6.1-sol，详见[会话证据索引](evidence/README.md)。

C 的预约提交（US-07）、我的预约与取消/过期（US-08）、审批与管理员预约管理（US-09）复用同一前后端技术栈（Vue 3、TypeScript、Spring Boot 3.3.5、Java 17、MySQL 8），验收记录见 `_bmad-output/implementation-artifacts/acceptance/`，决策见 `decision-log.md`。C 模块开发使用 GitHub Copilot与TRAE（审查与收尾），模型版本未记录。原交接提及的`chat.md`不在当前提交目录，关键会话需由C补齐或指明现有证据入口。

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
    equipment/          B设备及可用时段
    reservation/        C预约、取消与审批
    usage/              D使用登记及记录查询
    statistics/         D使用统计
  src/main/resources/db/migration/  V1账号、V2设备预约、V3使用记录
  src/test/             接口集成测试与独立H2测试库
frontend/
  src/api/              公共Bearer请求和错误处理
  src/stores/           身份、角色、令牌状态
  src/router/           登录/管理员路由检查
  src/views/            账号、设备、预约及UsageRegistration/UsageRecords/UsageStatistics页面
docs/
  contracts/openapi.json
  A-module-handoff.md
  B-module-handoff.md
  D-module-handoff.md   D完整交接、需求追溯、NFR与复现
  verification.md
evidence/
  README.md            全组证据入口
  us10/                使用登记验证与历史过程
  experiment-a/        X/Y、整合验证及人工接受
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

在仓库根目录准备配置。PowerShell执行以下命令；已有`.env`时保留原文件：

```powershell
if (!(Test-Path -LiteralPath .env)) { Copy-Item -LiteralPath .env.example -Destination .env }
notepad .env
```

按实际数据库填写DB_URL、DB_USERNAME、DB_PASSWORD；使用Docker时还须填写MYSQL_ROOT_PASSWORD。设置自己的ADMIN_USERNAME、ADMIN_PASSWORD，并替换模板中的示例密码。JWT_SECRET至少32字节，可用下面命令生成后保存到本地`.env`：

```bash
node -e "console.log(require('node:crypto').randomBytes(48).toString('base64url'))"
```

`.env`已加入忽略规则。管理员密码由本地配置决定，没有全组共用的固定登录密码。首次启动指定ADMIN_USERNAME、ADMIN_PASSWORD创建管理员；以后可将`.env`中的这两项清空。重启不重设已有管理员密码，也不把同名普通用户提升为管理员。

### 已有 MySQL

创建独立数据库 `lab_share`，字符集 utf8mb4、引擎 InnoDB，给应用账号该库的建表、索引、查询和写入权限。将 `.env` 中 DB_URL 改为实际地址。Flyway 按顺序执行尚未应用的 V1、V2、V3 迁移，Hibernate 只校验表结构，不自动改表。

### Docker MySQL（可选）

默认映射本机3307，与已有3306服务分开。**模板的DB_URL原值为3306，DB_USERNAME为空，使用Compose前必须在`.env`中调整为下面的对应配置**；密码、JWT_SECRET和首次管理员信息仍需自行填写：

```dotenv
MYSQL_PORT=3307
DB_URL=jdbc:mysql://127.0.0.1:3307/lab_share?useUnicode=true&characterEncoding=utf8&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true&useSSL=false
DB_USERNAME=lab_app
```

如3307被占用，同时修改MYSQL_PORT和DB_URL中的端口。配置保存后，在仓库根目录执行：

```bash
docker compose up -d mysql
docker compose ps
```

确认mysql状态为healthy后再启动后端。数据使用持久卷，修改`.env`不会重设已初始化卷内的数据库密码。

## 3. 启动

Windows PowerShell，在项目根目录执行：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/start-backend.ps1
```

脚本把本地 `.env` 的允许项加载到后端进程环境，再运行 Maven。也可在 IDE 的运行配置中设置环境变量，从 `LabShareApplication` 启动。

Linux/macOS 在终端或 IDE 配置 DB_URL、DB_USERNAME、DB_PASSWORD、JWT_SECRET、ADMIN_USERNAME、ADMIN_PASSWORD 后执行：

```bash
cd backend
mvn spring-boot:run
```

另开终端，从仓库根目录开始：

```bash
cd frontend
npm ci
npm run dev
```

访问`http://127.0.0.1:5173`（以Vite终端输出为准）。后端为`http://localhost:8080`。开发服务器将前端`/api`请求转发到后端并去掉该前缀；后端业务路径仍按契约使用`/login`、`/lab/...`。首次使用本地配置的管理员账号登录；普通用户从注册页创建。若修改后端端口，须同步调整前端代理目标。

生产构建从仓库根目录执行 `npm --prefix frontend run build`，部署 `frontend/dist`，并将 `/api` 反向代理到后端，为 Vue history 路由设置 index.html 回退。后端从仓库根目录用 `mvn -f backend/pom.xml package` 生成可运行 JAR；构建中的测试也须遵守第6节的隔离条件。生产环境使用 HTTPS 与独立环境密钥。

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

登录签发与启停锁定同一用户行；资料更新重新锁定并只改白名单字段，避免旧身份快照覆盖启停状态。不提供删除用户接口，保留历史关联的userId。B/C/D涉及写入时按共同约定采用设备→预约的锁顺序。

## 6. 测试和交接

从仓库根目录、新的隔离测试终端执行；先按[D交接](docs/D-module-handoff.md)排除继承的业务数据库配置并关闭可选MySQL专项：

```bash
mvn -f backend/pom.xml -Dspring.profiles.active=test test
```

默认测试使用内存H2的MySQL模式，执行同一Flyway迁移，不连接本地MySQL，不需要真实管理员密码。

另开终端，从仓库根目录执行：

```bash
npm --prefix frontend ci
npm --prefix frontend test
npm --prefix frontend run build
```

### C 模块复验与验收入口

以下为 C 模块复验命令，均从仓库根目录执行；既有执行结果以各 Story 最终验收归档为准。

```bash
mvn -f backend/pom.xml "-Dtest=ReservationIntegrationTest,ReservationReviewIntegrationTest,ReservationAdminQueryIntegrationTest" test
npm --prefix frontend test
npm --prefix frontend run build
```

- [US-07 最终验收](_bmad-output/implementation-artifacts/acceptance/us07/final-acceptance.md)：预约提交、冲突控制及 MySQL 10×20 历史证据说明。
- [US-08 最终验收](_bmad-output/implementation-artifacts/acceptance/us08/final-acceptance.md)：本人查询、取消、过期及隔离验收保留事项。
- [US-09 最终验收](_bmad-output/implementation-artifacts/acceptance/us09/final-acceptance.md)：审批、管理员预约管理及 B1–B7 证据分类。

真实后端启动后，在项目根目录运行：

```bash
node scripts/smoke.mjs
```

如果设置 SMOKE_ADMIN_USERNAME、SMOKE_ADMIN_PASSWORD，脚本追加启停与旧令牌失效检查。只操作其新建的合成测试账号，保留该账号；输出检查数量与账号名，不输出令牌。建议使用独立联调环境。

实际结果见 [验证记录](docs/verification.md)；B/C/D接入方式和共享契约补充见 [A模块交接说明](docs/A-module-handoff.md)。


## D 模块与实验 A 交付

D负责US-10登记开始/结束、US-11使用记录查询、US-12使用统计。用户已接受整合后的联合流程，Epic4已完成；这不替代其他模块的状态或全部NFR证据。普通用户菜单为“使用登记”和“使用记录”，管理员为“使用记录”和“使用统计”。正常启动方式沿用第2～3节，实验隔离端口不作为正式工程默认值；启动前核对数据库，新环境会执行V1～V3，不要把本地实验配置覆盖到共享工程。

前后端命令均从仓库根目录执行：前端 `npm --prefix frontend test`；后端在隔离测试终端执行 `mvn -f backend/pom.xml -Dspring.profiles.active=test test`，前置环境隔离见D交接。D详细接口、权限、通用测试方法及证据见 [D模块交接](docs/D-module-handoff.md)。实验A的五项指标、限制和阶段记录见 [复盘](retrospective.md) 与 [证据索引](evidence/experiment-a/README.md)。本地实验副本、数据库、依赖与凭证不进入仓库；整理后的证据尚未提交/推送。

| D页面 | 路径 | 可访问角色 |
| --- | --- | --- |
| 使用登记 | `/usage` | 普通用户，仅本人 |
| 使用记录 | `/usage-records` | 普通用户仅本人；管理员按权限筛选 |
| 使用统计 | `/statistics` | 管理员 |

AI使用声明（D）：AI实际参与US-10～12的需求澄清、开发与测试编写、代码评审、反馈修正、整合和文档整理，交付由人工接受。US-10和实验X使用`bmad-build`及其内置审查；实验Y为口述需求组，未调用BMAD。

工具与模型：US-10、X/Y开发及评审、反馈核验、整合均使用VS Code中的Codex扩展、GPT-6 Astra，全程未切换模型（事后人工补充确认）。本机当前登记的扩展版本为26.1123.92249，该安装记录不能倒推实验时的版本；历史版本未留存。详见[会话与工具记录](evidence/experiment-a/conversation-metrics.json)。

关键过程见[US-10技能记录](evidence/us10/bmad-execution.md)、[X会话留存](evidence/experiment-a/x/conversation-record.md)、[Y会话留存](evidence/experiment-a/y/conversation-record.md)及[证据索引](evidence/experiment-a/README.md)；其中包含节选、摘要与补记，不冒充平台完整导出。技能分工详见[D交接](docs/D-module-handoff.md)。完整团队声明、非编写者独立复现、录屏及最终仓库发布仍由全组协调。

## 团队分工与AI使用声明

每位成员负责对应模块的页面、接口、测试和交付说明；字母为成员代号。共同规则见[四模块约定](docs/contracts/01-四模块范围与共同开发约定.md)。

| 成员 | 模块与故事 | 已留存的工具、模型与参与范围 |
| --- | --- | --- |
| A | 账号、资料、权限；US-01～03 | 交接说明记载使用AI辅助实现和验证；具体工具、模型版本待A确认 |
| B | 设备维护、检索、可用时段；US-04～06 | Codex CLI 0.169.0、gpt-6.1-sol；实施与校验，见[关键会话](evidence/B-US04-US06-codex-cli.md) |
| C | 预约、取消、审批；US-07～09 | GitHub Copilot开发、TRAE审查与收尾；模型版本未留存；原交接提到的`chat.md`待C补齐或更正路径 |
| D | 使用登记、记录查询、统计；US-10～12 | VS Code Codex扩展、GPT-6 Astra；澄清、开发、测试、评审、整合和文档整理；详细声明见上节 |

## 课程十项交付物入口

| 项目 | 文件或目录 |
| --- | --- |
| 1. 产品简报 | [product-brief.md](_bmad-output/planning-artifacts/product-brief.md) |
| 2. 产品需求 | [PRD.md](_bmad-output/planning-artifacts/PRD.md) |
| 3. 架构及ADR | [architecture.md](_bmad-output/planning-artifacts/architecture.md) |
| 4. 史诗与故事 | [epics.md](_bmad-output/planning-artifacts/epics.md)、[12个故事](_bmad-output/planning-artifacts/stories/README.md) |
| 5. 项目规则与版本 | [project-context.md](_bmad-output/project-context.md) |
| 6. 冲刺进度 | [sprint-status.yaml](_bmad-output/implementation-artifacts/sprint-status.yaml)；过程以实际Git历史为准 |
| 7. 源码与测试 | [backend](backend/)、[frontend](frontend/)、[验证证据](evidence/README.md) |
| 8. 人机决策 | [decision-log.md](decision-log.md) |
| 9. 复盘与实验A | [retrospective.md](retrospective.md) |
| 10. 使用说明与演示 | 本README；10分钟录屏及其可访问链接待全组补齐 |

`_bmad/`和`.agents/skills/`保存项目安装的BMAD工作流与技能；`_bmad-output/planning-artifacts/`保存共同规划，`implementation-artifacts/`保存实施规格、进度与验收材料。`docs/contracts/`提供模块对接约定，`evidence/`保存可核对的关键过程及实际输出。各产物的最终提交缺口见[D交接中的全组产物表](docs/D-module-handoff.md#全组课程产物与待办)。
