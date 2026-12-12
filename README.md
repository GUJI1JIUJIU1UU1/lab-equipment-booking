# 实验室共享设备预约与使用管理系统

本项目面向实验室共享设备的日常管理，提供“查看设备与时段→提交预约→管理员审批→登记使用→查询记录与统计”的完整流程。普通用户管理自己的预约和使用记录，管理员维护设备、处理预约并查看使用情况。

前端采用Vue 3和TypeScript，后端采用Spring Boot 3.3.5和Java 17，数据库采用MySQL 8。项目由四人按模块协作，使用BMAD辅助需求、设计、实施和评审。

## 1. 功能范围与小组分工

项目包含**4个史诗、12个用户故事**，每位成员负责一个史诗。

| 史诗 | 用户故事 |
| --- | --- |
| E1：安全的账号与身份 | US-01 注册、登录与退出；US-02 维护本人资料；US-03 启停普通账号 |
| E2：设备资料与可用时段 | US-04 维护设备资料；US-05 检索和查看设备；US-06 切换维护状态并查询时段 |
| E3：预约申请与审批 | US-07 提交预约与冲突校验；US-08 查询和取消本人预约；US-09 审批和驳回预约 |
| E4：实际使用与统计 | US-10 登记开始和结束使用；US-11 查询使用记录；US-12 统计实际使用 |

### 小组成员与分工

| 顺序 | 姓名 | 负责模块 | 主要工作 |
| --- | --- | --- | --- |
| 1 | 王叶婷 | 史诗E1（US-01～03） | 完成史诗E1、实验A |
| 2 | 李怡涵 | 史诗E2（US-04～06） | 完成史诗E2、演示视频录制 |
| 3 | 郭婷婷 | 史诗E3（US-07～09） | 完成史诗E3、并发控制 |
| 4 | 徐思颖 | 史诗E4（US-10～12） | 完成史诗E4、实验A，补齐非功能验证材料并完成使用链路人工验收 |

王叶婷和徐思颖均自发开展了实验A，实际开发过程中分别独立完成，并未共同实施同一份实验。两份结果均已保存供检查，其中以D的US-11／US-12对照实验为[主报告](retrospective.md)，A的US-02／US-03作为[补充案例](docs/member-a/README.md)保留。

详细验收条件见[故事清单](_bmad-output/planning-artifacts/stories/README.md)，模块边界见[共同开发约定](docs/contracts/01-四模块范围与共同开发约定.md)，完整接口见[接口与数据字典](docs/contracts/02-接口与数据字典.md)及[OpenAPI](docs/contracts/openapi.json)。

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

生产构建从仓库根目录执行 `npm --prefix frontend run build`，部署 `frontend/dist`，并将 `/api` 反向代理到后端，为 Vue history 路由设置 index.html 回退。后端从仓库根目录用 `mvn -f backend/pom.xml package` 生成可运行 JAR；构建中的测试也须遵守第4节的隔离条件。生产环境使用 HTTPS 与独立环境密钥。

## 4. 测试与验证

以下命令从仓库根目录执行。后端测试使用H2；请使用新的测试终端，不加载业务`.env`，先按[隔离测试要求](docs/D-module-handoff.md#复现环境命令与结果入口)排除继承的数据库及Spring配置覆盖，并关闭可选MySQL专项。

```powershell
$env:US10_MYSQL_ENABLED='false'
$env:NFR_MYSQL_ENABLED='false'
$env:TZ='UTC'
mvn -f backend/pom.xml '-Dspring.profiles.active=test' test
npm --prefix frontend ci
npm --prefix frontend test
npm --prefix frontend run build
```

自动化测试覆盖账号、设备、预约和使用管理。[非功能专项报告](evidence/nfr/README.md)提供真实MySQL并发、设备性能、干净副本启动及完整HTTP流程证据，并附重跑方法。真实MySQL专项、浏览器验收及非功能需求的覆盖范围，以[验证证据](evidence/README.md)和各模块交接为准，不能以H2通过代替所有数据库验证。

NFR-04允许任一组员（含开发成员）在干净项目目录、独立空数据库中按本README复现，完成初始化、启动和完整业务流程后，记录执行人、项目版本及实际结果；具体步骤见[复现说明](evidence/nfr/README.md#4-nfr-04自动化复现及真人确认)。已确认的登录及使用链路页面操作见[徐思颖的验收记录](evidence/nfr/human-reproduction.md)，自动化验证与人工操作范围分别注明。

| 模块 | 交接与验证入口 |
| --- | --- |
| A：账号与权限 | [A模块交接](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/feat/member-a-accounts/docs/A-module-handoff.md)、[验证记录](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/feat/member-a-accounts/docs/verification.md)、[补充材料](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/feat/member-a-accounts/docs/A-delivery-checklist.md)|
| B：设备管理 | [B模块交接](docs/B-module-handoff.md) |
| C：预约与审批 | [C模块交接](docs/C-module-handoff.md) |
| D：使用与统计 | [D模块交接](docs/D-module-handoff.md) |

## 5. 最终项目文件结构

以下展示主要目录；同类源码和日志不逐项展开。实际业务代码与测试位于`backend/`和`frontend/`。

```text
BMAD-Team-Project/
├─ README.md                         项目说明、启动及交付入口
├─ decision-log.md                   人机决策、取舍依据及验证
├─ retrospective.md                  项目复盘与实验A主报告
├─ .agents/skills/                   BMAD技能入口（SKILL.md）
├─ _bmad/                            BMAD工作流、配置及辅助脚本
├─ _bmad-output/
│  ├─ project-context.md             技术栈版本与共同实现规则
│  ├─ planning-artifacts/           产品简报、PRD、架构及史诗
│  │  └─ stories/                   12个故事及验收条件
│  └─ implementation-artifacts/     实施规格、进度及验收记录
├─ backend/
│  ├─ pom.xml                       后端依赖及构建配置
│  ├─ src/main/java/com/lab/share/auth/
│  │  ├─ controller/、service/      A账号业务及公共接口
│  │  ├─ security/、config/         共享认证、安全及应用配置
│  │  ├─ dto/、entity/、repository/  账号数据模型及访问
│  │  ├─ exception/                统一错误处理
│  │  ├─ equipment/                B设备与可用时段
│  │  ├─ reservation/              C预约、取消、过期与审批
│  │  └─ usage/、statistics/        D使用登记、查询与统计
│  ├─ src/main/resources/           应用配置及V1～V3数据库迁移
│  └─ src/test/                     后端测试与隔离测试配置
├─ frontend/
│  ├─ package.json、package-lock.json 依赖、命令及版本锁定
│  ├─ src/api/、stores/、router/    请求封装、身份状态及页面路由
│  ├─ src/views/                    A/B/C/D业务页面
│  ├─ src/equipment/、reservation/  设备时段与预约审批组件
│  ├─ src/App.vue、main.ts、style.css 应用入口、布局与公共样式
│  └─ tests/                        页面、路由及联合接入测试
├─ docs/
│  ├─ contracts/                    模块约定、接口字典与OpenAPI
│  ├─ member-a/                     A补充文档与实验案例
│  └─ 其他文档                      模块交接、验证及实验方法
├─ evidence/                        关键会话、评审、测试及验收证据
├─ scripts/                         后端启动、HTTP冒烟及历史修复脚本
├─ third-party/                     BMAD许可文件
├─ demo/演示视频.mp4                 系统演示录屏（Git LFS）
├─ compose.yaml                     可选MySQL开发环境
├─ .env.example                     本地配置模板
└─ .gitignore                       忽略密钥、缓存和构建产物
```

`.env`、`.idea/`、`experimentA/`完整实验副本、依赖缓存和构建产物不进入提交；仓库保存源码、配置模板、锁文件及整理后的证据。

## 6. 与BMAD智能体交互的过程

成员负责提出目标、确认业务取舍与人工验收，智能体辅助分析、实现、测试和评审。已有记录中的主要交互如下：

| 阶段 | 交互与产物 |
| --- | --- |
| 需求与设计 | 提供用户目标、范围和可测试要求，整理PRD、ADR及故事，通过`bmad-architecture`分析权限与占用方案。 |
| 澄清与批准 | 发现需求矛盾时先确认口径，再用`bmad-correct-course`同步相关规划；实施前检查规格并批准范围。 |
| 实施与测试 | 向`bmad-build`提供故事、项目规则和接口约定，限定可改范围，要求交付实现、实际测试输出及未验证项。 |
| 评审与修正 | 依据内置审查或`bmad-code-review`外部复审提出的问题，确认修正范围，保留首次结果及后续修正证据。 |
| 验收与收尾 | 成员实际操作业务流程并确认接受，再同步故事及进度；已有`bmad-sprint-planning`状态校验记录。 |

例如，设备编号是否允许修改、预约何时占用时段、统计日期如何归属，都需要明确业务判断；智能体建议、人工取舍和事后验证记录在[人机决策日志](decision-log.md)。**README概述协作过程，决策日志说明具体取舍，关键会话保留实际输入和答复**，三者通过[证据索引](evidence/README.md)关联，不在此重复全部记录。

上述流程按实际留存材料概括，不表示每位成员调用过完全相同的技能。实验A口述需求组未调用BMAD，其方法与结果见[复盘](retrospective.md)。

## 7. AI使用声明

AI参与需求分析、方案讨论、代码与测试编写、评审修正及文档整理；成员负责确认方案和验收结果。实际工具与模型按已留存信息声明：

| 成员 | 使用工具 | 模型及记录 |
| --- | --- | --- |
| 王叶婷 | OpenAI Codex桌面端，配合BMAD Method工作流 | gpt-6.1-sol,见[会话摘要](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/feat/member-a-accounts/docs/evidence/session-record.md)及[实现与评审会话记录](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/feat/member-a-accounts/experiments/artifacts/session-records/README.md)。|
| 李怡涵 | Codex CLI | gpt-6.1-sol，见[B关键会话](evidence/B-US04-US06-codex-cli.md) |
| 郭婷婷 | GitHub Copilot、TRAE | MAI Code 2 Flash（GitHub Copilot）、DeepSeek-V4.1-Flash（TRAE），见[C模块AI会话关键摘录](evidence/C-module-ai-session-record.md) |
| 徐思颖 | VS Code中的Codex扩展 | GPT-6 Astra，见[会话与工具记录](evidence/experiment-a/conversation-metrics.json) |

关键提示词、澄清和回复的留存入口见[evidence/README.md](evidence/README.md)；原文节选、摘要和补记分别注明，不将摘要视为平台完整导出。

## 8. 课程交付物与演示

Word格式说明见[README.docx](README.docx)，内容与本README同步。

| 产物 | 入口 |
| --- | --- |
| 1. 产品简报 | [product-brief.md](_bmad-output/planning-artifacts/product-brief.md) |
| 2. 产品需求 | [PRD.md](_bmad-output/planning-artifacts/PRD.md) |
| 3. 架构及ADR | [architecture.md](_bmad-output/planning-artifacts/architecture.md) |
| 4. 史诗与故事 | [epics.md](_bmad-output/planning-artifacts/epics.md)、[故事清单](_bmad-output/planning-artifacts/stories/README.md) |
| 5. 项目规则与版本 | [project-context.md](_bmad-output/project-context.md) |
| 6. 冲刺进度 | [sprint-status.yaml](_bmad-output/implementation-artifacts/sprint-status.yaml)；4个史诗、12个故事均已完成，状态流转见Git历史 |
| 7. 源码与测试 | [backend](backend/)、[frontend](frontend/)、[验证证据](evidence/README.md) |
| 8. 人机决策 | [decision-log.md](decision-log.md) |
| 9. 复盘与实验A | [retrospective.md](retrospective.md) |
| 10. 使用说明与演示 | 本README；[演示录屏](demo/演示视频.mp4) |

视频使用Git LFS存储；若GitHub页面不支持直接播放，可点击下载后观看。本地克隆时若跳过了LFS文件下载，在仓库根目录执行 `git lfs pull` 后即可播放。

交付状态以当前故事清单和冲刺进度为准；历史会话、阶段评审及测试日志保留当时状态，用于查看从开发、修正到完成的过程。
