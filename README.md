# 实验室共享设备平台

本分支覆盖 A 的 **US-01～03**、B 的 **US-04～06** 、C 的 **US-07～09** 和 D 的 **US-10～12**。采用 Vue 3、TypeScript、Spring Boot 3.3.5、Java 17、MySQL 8，包含前后端、认证公共组件、数据库迁移、自动化测试和联调脚本。

B 的设备目录、数据库迁移、复验命令和联调边界见 [B 模块交接](docs/B-module-handoff.md)。B 模块使用 Codex CLI 0.169.0 和 gpt-6.1-sol，详见[会话证据索引](evidence/README.md)。

C 的预约提交（US-07）、我的预约与取消/过期（US-08）、审批与管理员预约管理（US-09）复用同一前后端技术栈（Vue 3、TypeScript、Spring Boot 3.3.5、Java 17、MySQL 8），验收记录见 `_bmad-output/implementation-artifacts/acceptance/`，决策见 `decision-log.md`。C 模块开发使用 GitHub Copilot与TRAE（审查与收尾），模型版本未记录。原交接提及的`chat.md`不在当前提交目录，关键会话需由C补齐或指明现有证据入口。

## 与 BMAD 智能体交互的过程

团队按A账号、B设备、C预约、D使用管理划分任务。成员向智能体提供业务目标、规划材料、模块边界和可检查的验收标准，由智能体提出方案、实现代码并运行测试；成员负责确认业务取舍、限制修改范围和实际操作验收。以下依据已留存记录概括实际过程，具体工具和模型见“团队分工与AI使用声明”。

### 从需求到交付怎样推进

| 阶段 | 成员给出的输入与判断 | 智能体的工作及实际技能 | 留下的产物与依据 |
| --- | --- | --- | --- |
| 明确范围与共同约定 | 确定普通用户、管理员两种角色，划分4个史诗、12个故事；约定接口、数据归属和验收条件 | 依据需求整理规划和技术方案；B的决策记录包含`bmad-architecture`对权限、有效占用和锁顺序的分析 | [PRD](_bmad-output/planning-artifacts/PRD.md)、[架构与ADR](_bmad-output/planning-artifacts/architecture.md)、[共同契约](docs/contracts/01-四模块范围与共同开发约定.md)、[决策日志](decision-log.md) |
| 澄清矛盾并同步规划 | 发现“没有完成使用就全部归零”会漏掉已有预约，确认预约指标与完成使用指标分别统计 | 使用`bmad-correct-course`分析影响，同步D相关PRD、故事、架构和接口约定 | [需求修正过程](docs/experiment-a-plan.md#2-bmad-定向需求一致性修正记录)、D-017 |
| 实施前确认规格 | 为US-11提供PRD、ADR、故事卡、项目规则和接口契约；确认两个接口、一个独立页面及最小公共接入 | `bmad-build`读取上下文、形成实施规格，在批准检查点等待确认；收到“批准并继续”后实施 | [X会话中的规格与批准](evidence/experiment-a/x/conversation-record.md)、D-018 |
| 编写功能和验证结果 | 要求只完成指定故事，保护已有模块，交付可运行功能、测试输出和未验证项 | US-10及US-11使用`bmad-build`实施并执行其内置审查，保留失败和修正记录 | [US-10技能执行](evidence/us10/bmad-execution.md)、[X首次评审](evidence/experiment-a/x/first-review.md)、源码及测试 |
| 独立复审和定向修正 | 依据复审结果确认补齐接口时间断言、修复错误重试后的键盘焦点，限制为本功能页面和测试 | US-11外部复审实际使用`bmad-code-review`；开发会话沿用`bmad-build`定向修正 | [外部复审](evidence/experiment-a/x/external-review.md)、[修正核验](evidence/experiment-a/x/external-fix-verification.json)、D-020 |
| 整合、验收和状态收尾 | 分别验收功能后，实际操作“登记→查询→结束→统计”及角色隔离，确认接受联合交付 | 使用`bmad-build`整合增量并验证；使用`bmad-sprint-planning`校验进度文件，依据人工接受更新状态 | [整合规格](_bmad-output/implementation-artifacts/spec-d-integration.md)、[联合接受](evidence/experiment-a/integration/acceptance.json)、[冲刺进度](_bmad-output/implementation-artifacts/sprint-status.yaml) |

这张表汇总有记录支持的阶段，不表示所有成员都执行过完全相同的技能链。US-11开发会话中的首轮审查属于`bmad-build`内部步骤；后续外部复审才是另一次`bmad-code-review`。A的补充规划包含事后回溯整理，具体范围见[A材料说明](docs/member-a/README.md)。

### 一次实际交互：US-11使用记录查询

以下是已留存交互的摘要，完整任务输入与回复节选见[X关键会话](evidence/experiment-a/x/conversation-record.md)。

1. **提出任务。** 要求读取项目内`bmad-build`技能，结合PRD、架构、故事卡、项目规则和契约完成US-11。交付两个查询接口和独立页面，不开发统计功能；只允许必要的菜单、路由和测试入口接入。
2. **确认方案。** 智能体先形成规格并暂停。检查规格覆盖权限、筛选、分页、日期和排序要求后，明确批准继续，保留批准依据。
3. **检查交付。** 智能体实现并自测，在首次正式评审前保存交付版本。内置评审提出修改后，保留首次结论，另存修正结果。
4. **决定怎样修。** 外部复审发现已完成记录的结束时间断言不足，以及重试后的焦点问题。确认补测试、局部修改页面，保留正确的后端业务逻辑，不扩大修改范围。
5. **实际验收。** 登录不同角色，检查本人记录隔离、管理员筛选、分页、时间和页面操作；确认接受后完成状态收尾，再进行三个D故事的联合验收。

提示词的关键是同时说明**目标、上下文、可改范围、可验证结果和需要人工决定的节点**。例如，“完成查询页面”被具体化为“普通用户只能查本人记录；管理员可筛选；分页和日期边界符合故事；提交实际测试输出；需要改变业务规则时先提出选项”。这些约束让交付可以检查，也让人工取舍有明确依据。

### 交互记录与实验A如何区分

- **关键提示词、追问和回复**保存在[evidence索引](evidence/README.md)指向的会话材料中，分别注明原文节选、摘要或补记。
- **人的取舍和理由**写入[decision-log.md](decision-log.md)，记录触发、智能体建议、判断依据、结果和验证；测试通过或智能体自行修复不自动算成人工否决。
- **实验A主报告**采用D的US-11／US-12：X获得完整规划并使用`bmad-build`；Y在独立会话中只获得自然语言需求和必要工程，未调用BMAD。Y通过提问确认统计日期口径，再开发、接受统一要求下的评审反馈并修正。方法和五项指标见[复盘](retrospective.md)，A的重新实施实验独立作为[补充案例](docs/member-a/README.md#补充案例的定位)。

## 1. 最终项目文件结构

下图列出交付工程的主要目录和关键文件；同类源码、测试及日志作归类展示，不逐个展开。前后端实际代码位于`backend/`和`frontend/`，BMAD技能、规划文档及过程证据分开保存。

```text
BMAD-Team-Project/
├─ README.md                         项目说明、交互过程、启动与交付入口
├─ decision-log.md                   全组人机决策与依据
├─ retrospective.md                  D实验A主报告、项目复盘及A补充案例入口
├─ .agents/skills/                   已安装BMAD技能的调用入口（SKILL.md）
├─ _bmad/                            BMAD工作流、配置及辅助脚本
├─ _bmad-output/
│  ├─ project-context.md             技术栈版本与共同实现规则
│  ├─ planning-artifacts/
│  │  ├─ product-brief.md            问题、目标用户、成功度量与范围
│  │  ├─ PRD.md                      FR、NFR及需求边界
│  │  ├─ architecture.md             架构和ADR（含备选方案与理由）
│  │  ├─ epics.md                    4个史诗
│  │  └─ stories/                    12个用户故事及可验证验收条件
│  └─ implementation-artifacts/
│     ├─ sprint-status.yaml          故事进度
│     ├─ epic-*-context.md           实施时使用的史诗上下文
│     ├─ spec-*.md                   故事实施及整合规格
│     └─ acceptance/                 C模块分故事验收记录
├─ backend/
│  ├─ pom.xml                        Spring Boot及后端依赖
│  ├─ src/main/java/com/lab/share/auth/
│  │  ├─ LabShareApplication.java    后端启动入口
│  │  ├─ config/                    安全配置、UTC时钟及管理员初始化
│  │  ├─ controller/                A账号接口及公共健康检查
│  │  ├─ dto/                       A与公共请求、响应及字段校验
│  │  ├─ entity/                    用户、登录会话
│  │  ├─ exception/                 统一错误处理
│  │  ├─ repository/                账号、会话的数据访问
│  │  ├─ security/                  JWT、会话验证与当前身份
│  │  ├─ service/                   A注册、登录、资料及启停业务
│  │  ├─ equipment/                 B设备管理与可用时段
│  │  ├─ reservation/               C预约、取消、过期及审批
│  │  ├─ usage/                     D使用登记及记录查询
│  │  └─ statistics/                D使用统计
│  ├─ src/main/resources/
│  │  ├─ application.yml            应用配置（从环境读取连接及密钥）
│  │  └─ db/migration/              V1账号、V2设备预约、V3使用记录
│  └─ src/test/                     后端集成测试及H2隔离测试配置
├─ frontend/
│  ├─ package.json / package-lock.json  前端依赖、版本锁定及命令
│  ├─ src/
│  │  ├─ App.vue / main.ts          应用布局、菜单和启动入口
│  │  ├─ api/                      账号、设备、预约、登记、查询及统计请求
│  │  ├─ stores/                   身份、角色和令牌状态
│  │  ├─ router/                   页面路由及登录、管理员访问检查
│  │  ├─ views/                    A/B/C/D业务页面
│  │  ├─ equipment/                设备时段组件与时间处理
│  │  ├─ reservation/              预约审批组件和交互逻辑
│  │  └─ style.css                 公共界面样式
│  └─ tests/                       页面、路由、时间及联合接入测试
├─ docs/
│  ├─ contracts/                   四模块约定、接口字典、交接提示词、OpenAPI
│  ├─ A-module-handoff.md          A基础模块与共享接口交接
│  ├─ B-module-handoff.md          B设备模块交接
│  ├─ D-module-handoff.md          D需求追溯、NFR覆盖与交接
│  ├─ experiment-a-plan.md         D实验方法、输入及计数规则
│  ├─ verification.md              既有验证记录
│  └─ member-a/                    A补充材料入口、来源清单及归档
├─ evidence/
│  ├─ README.md                    全组过程证据入口
│  ├─ B-US04-US06-codex-cli.md     B关键会话留存
│  ├─ us10/                       D使用登记技能执行及验证证据
│  └─ experiment-a/               D实验X/Y、评审、修正与联合接受证据
├─ scripts/
│  ├─ start-backend.ps1            读取本地.env并启动后端
│  ├─ smoke.mjs                   账号等HTTP冒烟检查
│  ├─ smoke-equipment.mjs          设备HTTP冒烟检查
│  └─ migrations/                 历史数据修复及回退参考脚本
├─ third-party/BMAD-LICENSE.txt    BMAD许可文件
├─ demo/                          演示材料预留目录，当前仅占位
├─ src/、tests/                   初期预留目录；实际代码和测试在前后端内
├─ compose.yaml                   可选MySQL开发环境
├─ .env.example                   本地环境配置模板
└─ .gitignore                     排除密钥、缓存、构建产物和本地实验副本
```

四个模块共用同一个应用，查找入口如下：

| 模块 | 后端主要位置（相对`backend/src/main/java/com/lab/share/auth/`） | 前端页面（位于`frontend/src/views/`） |
| --- | --- | --- |
| A：账号与权限 | `controller/`、`service/`及共享认证包 | `LoginView.vue`、`RegisterView.vue`、`ProfileView.vue`、`UserManagementView.vue` |
| B：设备 | `equipment/` | `EquipmentListView.vue`、`EquipmentFormView.vue`、`EquipmentDetailView.vue` |
| C：预约与审批 | `reservation/` | `MyReservationsView.vue`、`AdminReservationsView.vue`、`AdminReservationManageView.vue` |
| D：使用与统计 | `usage/`、`statistics/` | `UsageRegistrationView.vue`、`UsageRecordsView.vue`、`UsageStatisticsView.vue` |

本机的`.env`、`.idea/`、`experimentA/`完整实验副本、`frontend/node_modules/`、`frontend/dist/`与`backend/target/`不属于提交材料。仓库保留配置模板、源码、锁文件及整理后的实验依据；课程十项产物的直接链接见文末。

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

前后端命令均从仓库根目录执行：前端 `npm --prefix frontend test`；后端在隔离测试终端执行 `mvn -f backend/pom.xml -Dspring.profiles.active=test test`，前置环境隔离见D交接。D详细接口、权限、通用测试方法及证据见 [D模块交接](docs/D-module-handoff.md)。实验A的五项指标、限制和阶段记录见 [复盘](retrospective.md) 与 [证据索引](evidence/experiment-a/README.md)。本地实验副本、数据库、依赖与凭证不进入仓库；提交材料使用上述整理后的证据入口。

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
| A | 账号、资料、权限；US-01～03 | 新增材料确认整理与实验使用Codex；初始开发工具、精确版本和历史模型仍待确认，见[A材料入口](docs/member-a/README.md) |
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


## A模块补充材料

在现有四模块系统基础上纳入A的交付补充，入口为[A文档与证据](docs/member-a/README.md)。包含账号需求到测试的追溯、局部ADR、历史验证日志、评审待办及已有故事重新实施的实验A补充案例（US-02／US-03）。原系统启动步骤、D模块与实验结果保持有效。

A留存材料明确使用Codex整理和开展实验，但精确工具版本、历史模型标识及切换条件未充分留存；不沿用D的模型声明。新增会话摘要见[A会话留存](docs/member-a/source/docs/evidence/session-record.md)，仅代表其注明的阶段。

A的局部FR-A／ADR-A／PC-A与全组编号通过映射关联；根决策日志纳入D-021～D-027并按日期排序，原编号保留。课程实验A以[根目录复盘](retrospective.md)中的D实验为主报告，A实验作为[补充案例](docs/member-a/README.md#补充案例的定位)，计数与评审结果不合并。A实验副本修复没有移入根backend/frontend，完整历史副本可从所记录的A源提交取得。
