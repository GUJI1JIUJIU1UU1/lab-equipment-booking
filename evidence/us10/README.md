# US-10 实施与验证证据

提交说明：历史环境及重复阶段输出集中见[历史运行节选](../historical-runs.md)，按原文件名可定位；下文和历史JSON中的旧日志名称仍指当时运行。完整原件保留于本地忽略目录，首次功能失败、最终回归和MySQL核心证据继续单独提交。

## 当前状态：done（用户确认日期 2026-11-29）

用户反馈已完成浏览器实际操作，未发现问题，并确认接受当前交付。本日期仅为本次确认日期，不推断用户实际操作日期，不扩大为所有边界项目逐项通过。当时仅同步状态，不新增人工验收报告、不重跑测试、不操作数据库或启停服务；该阶段decision-log.md保持原样。

US-11/12加入后的2026-11-30整合回归与联合人工接受见[整合索引](../experiment-a/integration/README.md)，不是本页历史专项重跑。当前完整交接见[D模块说明](../../docs/D-module-handoff.md)。

## US-10定向修正验证：2026-11-25（历史结果）

下表为此前实际执行结果。以下“本轮”均指该历史修正阶段。

| 2026-11-25 重新执行 | 通过 | 失败 | 跳过 | 证据 |
| --- | ---: | ---: | ---: | --- |
| 后端常规回归（发现 140 项） | 133（原 95 + D 38） | 0 | 7 | [实际输出](followup-backend-regression.txt) |
| 前端常规入口，测试进程 TZ=UTC | 78（原 49 + D 页面 24 + 真实路由 5） | 0 | 0 | [实际输出](followup-frontend-regression.txt) |
| TypeScript 校验与 Vite 生产构建 | 成功 | — | — | [实际输出](followup-frontend-build.txt) |

7 项跳过均为需显式启用的 MySQL 专项，本轮未执行。**沿用此前** [MySQL 7/7 专项证据](mysql-verification.md)，不计入本轮通过数；本轮未修改迁移、数据库访问或事务逻辑。该阶段**未执行**真实浏览器验收、开发库迁移和部署，当时 US-10 为 review、规格为 in-review。后续用户反馈与当前 done 状态见本页最前说明；不倒写该阶段事实。该阶段未提交、推送、切分支或修改 US-11/12。

### 本轮补齐的验证边界

- [usage-routing.test.mjs](../../frontend/tests/usage-routing.test.mjs) 导入生产 App、生产 router 和真实认证 store，仅模拟 HTTP：普通用户看到菜单并点击进入 /usage、直接访问保留预约参数、管理员无菜单且直达被拦截、匿名回登录。没有复制路由或替换角色守卫。删除生产路由会使页面断言失败；菜单地址错误会使 href/点击断言失败；反转角色守卫会使普通用户/管理员断言失败。
- [UsageIntegrationTest.java](../../backend/src/test/java/com/lab/share/auth/usage/UsageIntegrationTest.java) 的 fullLifecycleAndPersistence 通过真实 Controller HTTP 响应验证 UTC 字符串、使用中两项显式 null、完成结果、按预约查询及 JDBC UTC 读回的一致性；固定 Clock，不依赖机器当前时间。新增非法路径参数 4 组 HTTP 断言。
- [usage-ui.test.mjs](../../frontend/tests/usage-ui.test.mjs) 刷新后重新挂载、重新请求，分别断言 2030-05-01T16:05:00Z / 16:06:01Z 显示为上海 5 月 2 日 00:05:00 / 00:06:01。TZ=UTC 防止错误使用机器本地时区仍通过。另补写入未发生即失败及列表失败重试，共 24 项；原重复点击、丢响应和异步保护用例保留。
- 首次定向运行 D 后端 34/34、D 前端 26/26；后续补充上述错误场景后由完整回归覆盖最终 D 后端 38、D 前端 29。阶段输出见 [后端（节选）](../historical-runs.md#us10-followup-backend-d-first)、[前端（节选）](../historical-runs.md#us10-followup-frontend-d-first)，不要与最终数量相加。

### 本轮实际命令与环境

backend 工作目录，沿用上一轮成功的 Java 17.0.21_0、Maven 3.9.11 和本机依赖缓存。此次没有复现 Java agent 加载失败，无需添加 agent 参数、修改依赖或全局设置。以下个人路径仅为执行证据，组员应按 [通用交接教程](../../docs/D-module-handoff.md) 配置工具。

```powershell
$env:JAVA_HOME='C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\jdk\jdk17.0.21_0'
& 'C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\maven\apache-maven-3.9.11\bin\mvn.cmd' -o -s ../.idea/local-runtime/maven-settings.xml '-Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2' '-Dtest=UsageIntegrationTest' test
& 'C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\maven\apache-maven-3.9.11\bin\mvn.cmd' -o -s ../.idea/local-runtime/maven-settings.xml '-Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2' test
```

frontend 工作目录：

```powershell
node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/usage-ui.test.mjs tests/usage-routing.test.mjs
$env:TZ='UTC'
npm.cmd test
npm.cmd run build
```

以上命令退出码均 0。构建日志包含 npm 升级提示，被 PowerShell 记作 NativeCommandError 输出，但构建成功且退出码 0；没有执行升级。日志按 UTF8 保存并脱敏，45 行含认证输出的后端日志已替换为标记；不是未经处理的原始日志。套件与用例明细见 [本轮验证记录](followup-verification.json)。

### 决策、过程及文档对应关系

| 内容 | 唯一入口 |
| --- | --- |
| 原实施授权与真实选择 | [用户提示词逐字转录，非平台导出](user-implementation-request.md) |
| D-016 的选择依据、实施与事后验证 | [决策日志](../../decision-log.md)；D-016保留当时review描述，当前故事接受状态以上方说明为准；后续正式入选D-017～020见日志，不以历史待核对措辞重新打开故事 |
| 本轮授权、技能实际执行与限制 | [BMAD 执行记录](bmad-execution.md)；以下当前结果与代码、测试映射相互对应 |
| 原审查、原修正与本轮复核 | [逐项裁定](review-triage.md) |
| 组员启动、接口和人工验收步骤 | [D 模块交接](../../docs/D-module-handoff.md) |
| 实施约束与验收任务 | [规格](../../_bmad-output/implementation-artifacts/spec-4-1-usage-start-end.md)、[Epic 上下文](../../_bmad-output/implementation-artifacts/epic-4-context.md) |

文档整理：原 implementation-artifacts 中的 us10-implementation.md 有效交接内容迁至 docs/D-module-handoff.md，环境故障事实继续保留本索引历史段和 BMAD 过程记录；原 review-fix-results.md 完整合入 review-triage.md「原实施阶段修正验证」。两个旧文件按用户授权删除，原提示词、失败日志和团队文件保留。

## 历史阶段记录（以下均非本轮结果）

下面保留原实施阶段依赖故障、失败断言、修复和阶段通过数。各阶段数字只说明当时结果，不作为上方当前结果，不与本轮数量累加。


用户授权逐字转录见 user-implementation-request.md；它不是平台原始导出。本目录测试txt为实际命令输出，经过UTF8规范化与Bearer/密码脱敏，不能称为未经处理原始导出。中文子进程默认编码导致部分早期日志中文字节显示异常，保留错误事实，不据此虚构通过。

## 已执行命令

工作目录backend；JAVA_HOME指向现有JDK17.0.21_0，Maven使用现有3.9.11。下列`mvn.cmd`代表本机已存在完整路径，仓库不提交本机配置。

```powershell
mvn.cmd -o -Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2 -Dtest=UsageIntegrationTest test
mvn.cmd -o -s ../.idea/local-runtime/maven-settings.xml -Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2 -Dtest=UsageIntegrationTest test
mvn.cmd -s ../.idea/local-runtime/maven-settings.xml -Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2 -Dtest=UsageIntegrationTest test
mvn.cmd -U -s ../.idea/local-runtime/us10-maven-settings.xml -Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2 -Dtest=UsageIntegrationTest test
```

- backend-d-first.txt：离线缓存repository ID不匹配，未编译。
- backend-d-second.txt：代码和D测试编译成功，缺Surefire provider 3.2.5，未运行测试。
- backend-d-third/fourth.txt：Java HTTPS连接失败，镜像与Central均无法下载。
- 使用Python urllib.request从Maven Central下载原依赖精确版本并比较.sha1；缓存未提交。工件：surefire-junit-platform/common-java5/surefire-providers 3.2.5、junit-platform-launcher/engine/commons 1.9.3、opentest4j1.2.0、随后自动选择的junit-platform-launcher1.10.5。
- backend-d-fifth.txt：缺launcher1.10.5，未运行测试。
- backend-d-sixth.txt：实际30项，29通过/1失败（H2 emoji容量差异）。
- backend-d-final.txt：加H2局部兼容辅助与锁等待测试后，32项全部通过。后续增加同404断言并恢复维护bizCode，最终结果该阶段结果见backend-regression.txt。

前端工作目录frontend：

```powershell
node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/usage-ui.test.mjs
npm.cmd test
npm.cmd run build
```

- frontend-d-first.txt：12/12通过。
- frontend-regression.txt：原前端回归和D12项通过；之后增加地址切换期间延迟写响应保护。
- frontend-d-final.txt：最终D13/13通过。
- frontend-build.txt：vue-tsc与Vite生产构建成功。
- `npm test`曾因npm.ps1受PowerShell执行策略禁止未启动；用npm.cmd成功，不改策略。

## 原实施阶段 H2 回归

`backend-regression.txt`：128/128通过（原测试95，D33）；D展开测试名及结果见backend-d-test-cases.json。未改变原测试。

最终命令（backend工作目录）：

```powershell
$env:JAVA_HOME='C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\jdk\jdk17.0.21_0'
& 'C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\maven\apache-maven-3.9.11\bin\mvn.cmd' -o -s ../.idea/local-runtime/maven-settings.xml '-Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2' test
```

## 未完成项

真实MySQL专项已顺序执行7/7通过，覆盖迁移、约束、UTC、1000emoji和锁竞争；详见 [MySQL专项](mysql-verification.md)。只有本次新实例被关闭，数据目录保留。独立技能审查与人工浏览器验收仍待完成；状态最多review。

前端回归确切数量：原49/49，最终D13/13。先完整npm test为61/61（原49+D12），随后D新增延迟响应用例重跑13/13。

D隔离Vite配置5项只读导入断言通过（isolated-vite-config.txt）：缺少端口、后端8080、前端5173、相同端口均拒绝；显式127.0.0.1代理及strictPort核对。该验证未启动人工验收后端，不代表浏览器人工验收完成。

## 原实施阶段交付验证（历史结果）

- 后端常规回归：136项被发现，129项实际执行全通过（原95+D34），7项显式开启的MySQL测试按设计跳过；`final-backend-regression.txt`。
- 真实MySQL专项：修正后的7/7通过；`review-fix-mysql.txt`。专项不是跳过，亦不混入H2数量。
- 前端常规入口：69/69通过（原49+D20）；`final-frontend-regression.txt`。
- TypeScript校验及Vite生产构建成功；`final-frontend-build.txt`。
- D隔离Vite配置5项检查通过；`isolated-vite-config.txt`。
- 各套件及D用例明细、受保护文件核对：`final-verification.json`。与完整基线比较，已有文件改动严格限于授权清单；A/B/C业务代码、原测试、V1/V2、US11/12、认证/请求库没有修改。
- bmad-build三层检查13条逐项裁定并完成采纳项修正，见`review-triage.md`（含原修正验证记录）；本轮自动检查不替代另行独立审查或人工验收。
- US-10进度为review，实施spec保留in-review，不标done。未提交/推送/合并/切分支；当前分支仍feat/member-c-reservation。
- 未执行人工浏览器验收、未将V3应用到运行中的开发/演示库、未部署新后端；隔离测试实例均已关闭且数据目录保留。
- 现有Flyway对MySQL8.4给出兼容提示（其验证版本较旧）；本次真实8.4.13迁移及专项通过，不据此声称所有MySQL版本均已验证。

父会话最终命令沿用上文JAVA_HOME、Maven路径/settings/repo，在backend运行`mvn.cmd ... test`；随后在frontend运行`npm.cmd test`、`npm.cmd run build`。三者退出码均0。最终txt经过UTF8规范化和敏感行脱敏。

## 规格矩阵到实际测试

|矩阵|覆盖证据（均已运行通过）|
|---|---|
|首次开始与时间/维护|D halfOpenBoundary、nonApproved、maintenanceFirstStartDenied、checksLatestStateAfterEquipmentLock；MySQL锁等待2项|
|重复/并发|D concurrentStartAndFinishKeepFirstResult、repeatsAndOvertimeMaintenanceFinish；MySQL并发专项|
|结束与时长|D fullLifecycleAndPersistence、clockRegressionDoesNotCorrupt；MySQL connectorUtcMicrosecondsAndDurationRoundTrip|
|权限与归属|D permissionsAllOperations、otherAndMissingHaveSameMessage、越权不取设备锁新增测试|
|纯读与空记录|D queryNullExplicitAndReadOnly、inUseContainsNullEndFields、missingResources|
|输入与备注|D invalidInput、emptyNotes、unicodeCodepoints、startRejectsClientFields；MySQL thousandSupplementaryCharactersFitProductionVarchar|
|刷新、未知状态、重复点击与异步竞态|最终D前端20项，含严格路径/ID及A→B→A、旧GET成功/失败|
|不增加前人在用限制|D nextBookingCanStartWhilePreviousInUse|

此前失败和阶段通过日志继续保留，不把阶段数字改写成最终数字。