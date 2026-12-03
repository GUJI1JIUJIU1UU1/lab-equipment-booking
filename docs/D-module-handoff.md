# D 模块交接与验证

## 当前交付与页面入口

D负责US-10～12（Story 4.1～4.3），三个故事及Epic 4均为done。US-10于2026-11-29记录接受；X/US-11、Y/US-12实验副本接受、原项目增量整合、整合后的联合人工接受三个阶段均已完成。联合接受的原话及记录时间见下方证据；不推断浏览器操作起止，不将总体接受扩大成全部边界逐项通过。

[联合接受原话及源码清单](../evidence/experiment-a/integration/acceptance.json)保留登记、查询、结束、统计及角色隔离的实际反馈。2026-12-01仅整理当前文档，不重开故事、不重测；历史规格和输出中的待验收、失败及修正记录仍保留。实验A已完成并保留统计局限，实验B和每周汇报已取消；其他成员和全组待办见文末。

| 故事 | 页面、菜单与角色 | 已交付操作 |
| --- | --- | --- |
| US-10 使用登记 | `/usage`，普通用户“使用登记”；管理员无此入口且直达被拦截 | 从本人批准预约选择目标，开始、填写可选备注并结束；保留过去预约的结束入口；刷新与丢响应后向服务器恢复状态 |
| US-11 使用记录查询 | `/usage-records`，普通用户、管理员“使用记录” | 普通用户只查本人，管理员可查全部；按设备、状态、日期筛选，管理员另可按用户筛选；分页、空态、失败重试 |
| US-12 使用统计 | `/statistics`，仅管理员“使用统计” | 全历史四项汇总；按日期查看汇总、设备明细和排名；空数据与查询失败分开呈现 |

三页均使用现有登录保护。US-11页面不承担开始／结束操作；US-12不含设备或用户筛选、图表、导出、提醒。

## 接口、数据归属与迁移

请求／响应完整定义见[契约02](contracts/02-接口与数据字典.md)及[OpenAPI](contracts/openapi.json)，下表描述当前已实现能力。

| 故事 | 方法及路径 | 权限及输入／返回要点 |
| --- | --- | --- |
| US-10 | POST `/lab/usage/start/{reservationId}` | 仅普通用户本人预约；无请求体或`{}`；返回UsageDetail，实际时间由服务端记录 |
| US-10 | POST `/lab/usage/{usageId}/finish` | 仅普通用户本人记录；对象请求体，`{}`、省略notes或空串合法；返回首次结束结果 |
| US-10 | GET `/lab/usage/by-reservation/{reservationId}` | 仅普通用户本人预约；无使用记录为HTTP 200、code=200、data=null；他人或不存在404；纯读，不触发预约过期 |
| US-11 | GET `/lab/usage` | 普通用户本人、管理员全部；data数组；基础列表不分页 |
| US-11 | GET `/lab/usage/search` | equipmentId、status、dateFrom/dateTo及分页；userId仅管理员可传；rows、total |
| US-12 | GET `/lab/usage/statistics` | 仅管理员；data为全历史reservationCount、approvedCount、completedUsageCount、totalUsageSeconds |
| US-12 | GET `/lab/usage/statistics/range` | 仅管理员；必填dateFrom/dateTo；data含dateFrom、dateTo、timeZone、totals、equipment、ranking |

- US-10首次开始要求本人APPROVED、设备非维护且`slotStart ≤ 服务器当前时间 < slotEnd`。合法重复开始返回原记录，不再套用首次时间／维护条件；结束允许超时及维护，重复结束不覆盖首次时间、时长和备注。notes最多1000个Unicode码点；显式null、错误类型、未知字段、超长内容返回400，未填写统一空串。不接受客户端指定时间或归属。匿名401、管理员403、他人或不存在404。
- UsageDetail含usageId、reservationId、actualStart、actualEnd、durationSeconds、status、notes；IN_USE的结束与时长明确为null。使用状态独立，不将预约改为“完成”；不增加前人未结束阻止下一人的限制，因此实际使用可能重叠。
- US-11普通用户传userId（含本人）403；合法不存在ID为空结果，非法类型／日期／分页400。pageNum默认1，pageSize默认20、最大100；按actualStart降序、usageId降序。日期成对可选，页面初始不限日期；列表响应沿用Usage结构，不增加reservationId或notes。
- US-12预约数含全部五种状态，批准数仅当前APPROVED，完成数及秒数仅COMPLETED。无完成使用只使完成两项为0，有预约的设备仍显示；无预约才全零／空设备数组，不全设备补零。equipment及ranking按完成秒数降序、设备ID升序；只比较同一数据范围的合计。
- US-11/12日期均按预约开始的上海日期归属，含首尾最多31天；跨午夜完成仍归预约开始日。时间字段UTC保存及返回，页面显示上海时间。US-10持久化前截取到微秒，按持久化起止计算非负整秒。
- D仅写`lab_usage`；账号归A、设备归B、预约归C。使用者及设备通过预约关系追溯。US-11/12只读关联数据，不写预约、设备或使用状态。
- D追加[V3迁移](../backend/src/main/resources/db/migration/V3__usage_records.sql)，每预约最多一条使用记录，外键和状态／时间／时长约束兜底。V1/V2保留；US-11/12没有新增迁移。US-10按设备行→预约行→使用记录加锁，锁后重查；不把所有数据库异常吞成重复成功。

代码入口：后端[usage包](../backend/src/main/java/com/lab/share/auth/usage)含登记及UsageQuery*，统计在[statistics包](../backend/src/main/java/com/lab/share/auth/statistics)；前端为usage.ts／usageQuery.ts／statistics.ts和对应三个View。共同接入仅App.vue菜单与标题、router/index.ts路由、package.json测试入口；认证、公共请求、公共样式、A/B/C及旧测试、依赖版本不因D整合改写。

## FR、ADR、故事验收与实际测试

以下为2026-12-01对已有代码和输出的静态对应；不是本次测试结果。方法名在当前测试源中存在，整合输出记录对应测试类成功；MySQL专项另有逐方法结果，不能把H2跳过的专项算通过。

| 需求与架构依据 | 故事验收及测试方法 | 已有运行证据 |
| --- | --- | --- |
| FR-10；ADR-02权限、ADR-05锁序、ADR-06追加迁移；UTC沿用ADR-04 | [US-10](../_bmad-output/planning-artifacts/stories/4-1-us-10-usage-start-end.md)本人批准预约正常开始／重复不覆盖／他人及非批准拒绝。[UsageIntegrationTest](../backend/src/test/java/com/lab/share/auth/usage/UsageIntegrationTest.java)：`fullLifecycleAndPersistence`、`permissionsAllOperations`、`nonApproved`、`halfOpenBoundary`、`repeatsAndOvertimeMaintenanceFinish`、`concurrentStartAndFinishKeepFirstResult` | [整合后端输出](../evidence/experiment-a/integration/backend-test.txt)该类38项通过；[US-10历史专项](../evidence/us10/mysql-verification.md)补真实引擎约束和锁竞争 |
| FR-11；ADR-02身份；日期沿用ADR-04时区 | [US-11](../_bmad-output/planning-artifacts/stories/4-2-us-11-usage-query.md)本人隔离／管理员组合筛选分页／空数据及非法日期。[UsageQueryIntegrationTest](../backend/src/test/java/com/lab/share/auth/usage/UsageQueryIntegrationTest.java)：`listOwnershipShapeOrderAndNulls`、`paginationIntersectionAndEmptyPageTotal`、`defaultTwentyMaximumHundredAndStablePageTraversal`、`shanghaiBoundaryAndRangeLimits`、`invalidParametersAndForbiddenUserFilter`、`bothQueryEndpointsPreserveSeededUtcTimesAndNullableFields` | [整合后端输出](../evidence/experiment-a/integration/backend-test.txt)该类8项通过；[X外部修正核验](../evidence/experiment-a/x/external-fix-verification.json)分开保留时间断言／焦点修正结果 |
| FR-12；ADR-01复用单体、ADR-04时区；权限沿用ADR-02 | [US-12](../_bmad-output/planning-artifacts/stories/4-3-us-12-usage-statistics.md)四指标／排序／跨午夜／仅预约／空数据。[StatisticsIntegrationTest](../backend/src/test/java/com/lab/share/auth/statistics/StatisticsIntegrationTest.java)：`allStatusesShanghaiBoundariesCrossMidnightAndRankingReconcile`、`tiedDurationsHaveStableIdOrderingAndZeroDurationStillCounts`、`emptyDatabaseReturnsZerosAndEmptyArrays`、`completionChangesCountsOnceAndKeepsApprovedCount`、`inclusive31DaysAllowedBut32Rejected` | [整合后端输出](../evidence/experiment-a/integration/backend-test.txt)该类19项通过；[Y五项核验](../evidence/experiment-a/y/correction-verification.json)、[MySQL完整链路](../evidence/experiment-a/integration/mysql-chain-results.json) |

页面测试：[usage-ui](../frontend/tests/usage-ui.test.mjs)验证刷新、丢响应、重复点击及时间显示；[usage-routing](../frontend/tests/usage-routing.test.mjs)验证生产菜单与守卫；[usage-query-ui](../frontend/tests/usage-query-ui.test.mjs)验证筛选分页、行字段、重试焦点；[statistics-ui](../frontend/tests/statistics-ui.test.mjs)的`date query sends only date strings and renders equipment and descending duration ranking`逐设备验证四指标和排名；[联合路由测试](../frontend/tests/usage-integration-routing.test.mjs)验证三页并存及角色隔离。[整合前端输出](../evidence/experiment-a/integration/frontend-test.txt)保留实际用例名称和结果，共120项通过，包含联合新增7项，不等同于120项D专用测试。

原项目规格为[US-10规格](../_bmad-output/implementation-artifacts/spec-4-1-usage-start-end.md)与[US-11/12共同整合规格](../_bmad-output/implementation-artifacts/spec-d-integration.md)。X原规格留在实验副本；Y未补造上游规划。FR依据见[PRD](../_bmad-output/planning-artifacts/PRD.md)，ADR见[架构](../_bmad-output/planning-artifacts/architecture.md)。

## NFR：D的覆盖与尚未覆盖范围

仅复用PRD的四条NFR，不新增D性能承诺。[UsageMySqlTest](../backend/src/test/java/com/lab/share/auth/usage/UsageMySqlTest.java)简称MySQL专项；上表提供其他三个测试类的源码入口。

| 既有NFR | D责任／场景 | 实际测试名称 | 实际结果证据 | 尚未覆盖及责任边界 |
| --- | --- | --- | --- | --- |
| NFR-01 预约并发一致性（D提供相关一致性证据） | 一预约一使用记录、重复及并发不覆盖首次结果；维护／结束边界等待锁后重查 | `UsageIntegrationTest.concurrentStartAndFinishKeepFirstResult`、`repeatsAndOvertimeMaintenanceFinish`；`UsageMySqlTest.concurrentStartAndFinishKeepSingleFirstResult`、`lockWaitRechecksEndBoundary`、`lockWaitRechecksCommittedMaintenance` | 整合H2 Usage类38项通过；2026-11-25真实MySQL专项7/7，[逐方法结果](../evidence/us10/mysql-test-cases.json)和[实际输出](../evidence/us10/mysql-final.txt)，含4并发开始／结束及真实锁等待；整合回归这7项跳过 | **不替代C的10连接×20轮预约与审批／取消／过期竞争**。C核对原始并发证据；D未覆盖锁等待时预约状态变化的专门交错组合，保留已记录边界，不新增无关压测 |
| NFR-02 角色及归属：US-10 | 匿名、管理员、他人预约／使用记录、停用账号旧令牌拒绝；归属检查不能只靠按钮 | `UsageIntegrationTest.permissionsAllOperations`、`otherAndMissingHaveSameMessage`、`unauthorizedRequestsNeverTakeEquipmentLock` | [整合后端输出](../evidence/experiment-a/integration/backend-test.txt)38项通过；[MySQL链路](../evidence/experiment-a/integration/mysql-chain-results.json)保留管理员开始403、他人预约404等真实请求；[联合接受](../evidence/experiment-a/integration/acceptance.json) | 使用层覆盖不代替A的管理员账号保护及整组安全审计 |
| NFR-02 角色及归属：US-11 | 本人记录隔离、禁止普通用户传userId、匿名与停用旧令牌拒绝 | `UsageQueryIntegrationTest.listOwnershipShapeOrderAndNulls`、`invalidParametersAndForbiddenUserFilter`、`authenticationAndDisabledIdentity` | 整合后端该类8项通过；[整合结果](../evidence/experiment-a/integration/verification-results.json)记录匿名查询401、普通用户userId筛选403 | 前端隐藏筛选不当作后端安全证据；不是所有异常输入的穷举 |
| NFR-02 角色及归属：US-12 | 两统计接口仅管理员，普通用户403、匿名401；真实菜单及直达路由保护 | `StatisticsIntegrationTest.bothEndpointsEnforceAuthenticationAndAdminRole`；statistics-ui的`ordinary user cannot see menu or navigate directly to statistics`及`anonymous direct navigation requires login` | 整合后端Statistics类19项通过、前端实际输出；[Y真实HTTP核验](../evidence/experiment-a/y/correction-verification.json)保留admin200/user403/anonymous401 | 该后端方法使用测试身份；真实令牌由隔离HTTP补证。**统计专用测试未单列停用后旧令牌场景**；A公共认证及D登记／查询已有停用覆盖，不能声称每个统计路径均已单测 |
| NFR-03 设备查询性能 | D复用设备资料，不承担新增查询性能目标 | 无D测试可替代B性能基准 | 已有D功能回归不是性能证据 | B仍需100设备／1000预约，列表与可用性各预热10次、采样100次、各p95≤500ms及机器／数据记录；不是D新增任务 |
| NFR-04 可复现交付 | 交接命令、迁移和运行证据可供复现；密钥不入库 | `UsageMySqlTest.upgradePreservesV1V2SyntheticData`、`connectorUtcMicrosecondsAndDurationRoundTrip`；没有可代替真人独立部署的自动测试 | MySQL逐方法结果、[整合构建与链路](../evidence/experiment-a/integration/README.md)、[接受版本清单](../evidence/experiment-a/integration/source-manifest.json) | **仍缺非编写者按README独立初始化→启动→完整账号/设备/预约/审批/使用/统计流程的实际记录**。本人接受及自动验证不能替代；全组交叉安排，不是微服务或生产SLA任务 |

## 复现环境、命令与结果入口

前置条件：JDK17、Maven3.9+、Node满足package.json的`>=22.18.0`、npm，依赖遵守pom.xml及package-lock.json。[实验前环境记录](experiment-a-plan.md)记载Java17.0.21、Maven3.9.11、Node24.18.0、npm11.16.0；它们是历史实际版本，不是本轮执行结果或新升级要求。数据库验证曾使用MySQL8.4.13；现有Flyway对此版本有兼容提示，实际迁移通过不等于所有8.x版本均获验证。

下列命令是依据已有成功记录整理的通用调用，本轮仅静态检查。使用独立工作副本和新的测试终端，不加载开发`.env`，先清除继承的DB、Spring配置覆盖及Java/Node启动参数。**始终从仓库根目录开始**：

```powershell
# 新测试终端，当前目录=仓库根目录；仅清除本进程继承值。
foreach ($name in @('DB_URL','DB_USERNAME','DB_PASSWORD','ADMIN_USERNAME','ADMIN_PASSWORD','JWT_SECRET','SPRING_APPLICATION_JSON','SPRING_CONFIG_LOCATION','SPRING_CONFIG_ADDITIONAL_LOCATION','SPRING_PROFILES_ACTIVE','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','_JAVA_OPTIONS','MAVEN_OPTS','MAVEN_ARGS','NODE_OPTIONS')) {
    [Environment]::SetEnvironmentVariable($name,$null,'Process')
}
Get-ChildItem Env: | Where-Object { $_.Name -match '^SPRING_(DATASOURCE|FLYWAY|JPA)_' } | ForEach-Object {
    [Environment]::SetEnvironmentVariable($_.Name,$null,'Process')
}
$env:US10_MYSQL_ENABLED='false'
$env:TZ='UTC'
mvn.cmd -f backend/pom.xml '-Dspring.profiles.active=test' test
mvn.cmd -f backend/pom.xml -DskipTests package
Push-Location frontend
try {
    npm.cmd ci
    npm.cmd test
    npm.cmd run build
} finally { Pop-Location }
```

后端普通回归为H2，D三个库分别为`lab_usage_d_test`、`usage_query_isolated`、`statistics_isolated`；MySQL专项默认关闭。H2的Unicode长度行为与MySQL不同，D已有专用用例和真实库补证，不修改业务以迁就内存库。上述命令依赖工具已在PATH且依赖可用；`-DskipTests package`只是构建，不能计为测试通过。Java agent权限故障若再次出现，应核对原失败记录并限定本次测试进程处理，不修改依赖绕过；本轮没有重新验证该故障。

当前接受版本的实际输出：[后端160通过／7跳过](../evidence/experiment-a/integration/backend-test.txt)、[前端120通过](../evidence/experiment-a/integration/frontend-test.txt)、[后端构建](../evidence/experiment-a/integration/backend-build.txt)、[前端构建](../evidence/experiment-a/integration/frontend-build.txt)。这些来自整合阶段，不回写为X/Y首次成绩。US-10专项7/7是2026-11-25独立结果，不与跳过数混算。

### 独立浏览器环境（后续复现用，不代表本轮启动）

1. 准备新的专用MySQL空库和仅有该库权限的应用账号，确认不是开发／演示库；合成数据不复制历史业务记录，保留现有服务。
2. 在新的后端终端安全设置DB_URL、DB_USERNAME、DB_PASSWORD、JWT_SECRET，以及首次管理员初始化所需ADMIN_USERNAME、ADMIN_PASSWORD。连接使用utf8mb4与UTC参数`connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true`；不得用默认业务连接。普通共享启动见根README，本段专供隔离验收。
3. 先核对两个专用端口空闲，示例18080/15173只是可替换示例，**不表示当前正在监听**。启动将仅向已核对的隔离库执行V1～V3。

后端终端当前目录=仓库根目录，已完成安全环境设置：

```powershell
if (!$env:DB_URL -or !$env:DB_USERNAME -or !$env:DB_PASSWORD -or !$env:JWT_SECRET) {
    throw '请先设置并核对隔离数据库连接和密钥，禁止使用默认连接'
}
mvn.cmd -f backend/pom.xml spring-boot:run '-Dspring-boot.run.arguments=--server.address=127.0.0.1 --server.port=18080 --lab.cors-origins=http://127.0.0.1:15173'
```

前端依赖须已按上文在`frontend`目录完成`npm ci`；另开前端终端，从仓库根目录开始：

```powershell
Push-Location frontend
try {
    $env:US10_BACKEND_PORT='18080'
    $env:US10_FRONTEND_PORT='15173'
    node ./node_modules/vite/bin/vite.js --config tests/usage-vite.config.ts --configLoader native
} finally { Pop-Location }
```

[现有D隔离配置](../frontend/tests/usage-vite.config.ts)保留US10环境变量名称，但加载完整前端，三页均可访问；仅监听回环，strictPort拒绝占用，不回退到默认8080/5173。打开示例`http://127.0.0.1:15173`，按角色从菜单进入。通过该隔离页面准备普通用户、设备和符合既有时间规则的批准预约，执行登记→记录查询→结束→统计，并核对普通用户仅本人、管理员统计及无权直达拦截。准备数据不算人工验收通过。真实MySQL专项若需重跑，先读[US-10隔离说明](../evidence/us10/mysql-verification.md)，不可连接业务库或复用已有表的专项库。

## 工具、模型与证据边界

课程第39页要求README声明实际AI工具与模型版本，并保留关键会话记录；第34页另要求实验X/Y同一人、同一天、同宿主与模型及相同评审标准。

已确认的技能分工：US-10的[bmad-build记录](../evidence/us10/bmad-execution.md)和[X会话S13](../evidence/experiment-a/x/conversation-record.md#x-s13)证明实施及内置审查；[Y会话015](../evidence/experiment-a/y/conversation-record.md#y-s17)明确未调用BMAD。另有[bmad-correct-course规划修正](experiment-a-plan.md)、[bmad-code-review外部复审](../evidence/experiment-a/x/external-review.md)、[bmad-build整合](../_bmad-output/implementation-artifacts/spec-d-integration.md)、[bmad-sprint-planning状态校验](../evidence/experiment-a/integration/acceptance.json)记录。这些不转记为Y调用，也不把X内置审查写成另调code-review。

软件／模型见[README声明](../README.md)：US-10、X/Y及评审、核验、整合均为VS Code中的Codex扩展、GPT-6 Astra，全程未切换；依据为事后人工补充确认，历史扩展版本未留存。

2026-12-01使用presentations技能读取课件第29、34、39页原图，仅整理声明与计数口径，未运行BMAD开发流程。评审及计数依据见[实验方案](experiment-a-plan.md)与[复盘](../retrospective.md)；首次、修正、人工接受和本次整理分阶段保留。

D正式决策为D-016及D-017～020；后四条分别为空数据语义、规格批准、日期归属、US-11外部反馈。候选分析已移入本地备份；关键决定及Y反馈原文仍在[实验关键证据](../evidence/experiment-a/README.md)，正式决定以根decision-log.md为准。D-016保留历史review描述，不作为当前交付状态来源。

## 全组课程产物与待办

依据老师《BMAD讲义+作业》第33页原图，结合第32、34、36、37、39页。原PPT SHA-256：`434180b35bc83bf46ffe5c496a8d282de77348c4b63519d56a61b0051bc7ebd5`。2026-12-03重新对照课件内嵌原图和当前文档进行静态核对，未重跑业务测试。用户确认实验B及每周汇报取消，最终交GitHub链接；10分钟演示/录屏未被本次取消，不擅自分配给D。第37页原评分权重记录不自行重分配：决策25、追溯20、质量20、敏捷15、实验15、团队演示5；取消B后的具体评分分配以老师实际安排为准。

下表“满足”只表示本地内容层面；未提交的文件尚不满足“全部进Git仓库”的最终交付要求。

| 产物 | 当前文件位置 | 硬性要求核对 | 缺口 | 建议负责方 |
| --- | --- | --- | --- | --- |
| Product brief | `_bmad-output/planning-artifacts/product-brief.md` | 问题、用户、成功度量、非目标齐备 | 没有本轮发现的内容硬缺口；最终提交统一核查 | 全组产品材料维护者 |
| PRD | 同目录`PRD.md` | FR-01～12、4条可测NFR、范围外齐备 | 文档齐备不等于NFR都已实证，见上方NFR覆盖表 | 全组；各NFR相关成员 |
| Architecture | 同目录`architecture.md` | 6条ADR，每条有备选与否决理由 | 不是6次人工否决的自动证据；规则及实现证据按来源区分 | 全组架构维护者 |
| Epics + stories | 同目录`epics.md`、`stories/` | 4个Epic、12故事；已拆开混合场景并明确状态码、分页、时间和统计断言；D的验收到实际测试可追溯 | A/B/C逐条最终验收/测试对应由所属成员复核，本轮不替代验收 | A/B/C各自负责；D追溯已补齐 |
| Project context | `_bmad-output/project-context.md` | 已按POM、前端锁文件和Compose补齐版本来源；10条具体实现规则齐备 | X/Y原始轨迹不全，不可据静态规则表宣称全过程合规 | 全组 |
| Sprint status | `_bmad-output/implementation-artifacts/sprint-status.yaml` | 已有BMAD格式校验记录；本次补齐A三故事为review，D三故事/Epic4仍为done | A依据实现/自测记录补为review，待人工确认；B仍review、Epic3仍in-progress由所属成员核对；历史已有3次该文件提交，本地更新尚未提交 | A/B/C确认自身接受状态；集成人员负责真实提交 |
| 源码 + 测试 | `backend/`、`frontend/`、`evidence/` | D已接受，整合160后端通过/7跳过、120前端通过、双构建及MySQL链路通过 | NFR-01完整并发原始证据、NFR-03性能、NFR-04非编写者复现仍不足 | 并发以C主导B/D配合；性能B主导；复现全组交叉安排 |
| Decision log | 根`decision-log.md` | 20条，满足≥15数量 | ≥5真实否决/实质修改须逐条核实原始依据，不能只数措辞；D-014/015等自述原文缺失。D-017～020已按明确选择补记；本次新增独立追溯表，保留D-001～016原文；缺少原话的记录由当事人核实 | 各记录当事人核对；未入选候选继续保留 |
| Retrospective | 根`retrospective.md`、`evidence/experiment-a/` | 五指标口径、结果/未知、阶段、局限及条件性结论已整理；B取消 | 每组已识别1条连续开发链；会话数已补齐为每组2次；历史扩展版本、规划耗时及完整历史违规总数仍有证据限制；证据在Git可见目录但尚未入提交 | D整理实验；全组补各自复盘 |
| README + 演示录屏 | 根`README.md`；当前纳入检查目录未找到录屏交付 | README已补十项产物入口、A/B/C/D分工、工具声明与准确的Compose配置步骤 | 完整团队AI工具/模型版本声明不齐；非编写者实际照文档复现未确认；10分钟录屏与最终GitHub链接待全组安排 | 组长协调录屏、提交；各人提供真实AI使用信息 |

`sprint-status.yaml`此前已补generated/project。本次依据A交接与验证说明补上遗漏的A三故事（review），并注明依据；不倒填过去状态，不将A标为done，B/C既有状态保留。Git历史只读核查到该状态文件已有2026-11-04、11-15、11-23三次提交，本轮未提交，不能把文件哈希或本地快照称为Git提交。

## 尚未完成的团队工作与已知边界

- A/B/C各自故事与人工接受仍由所属成员核对；A条目已按现有自测材料补为review，不代替其人工接受。C对D的团队交叉检查尚缺明确完成记录，自动复审及本人的接受不代替C签认。
- C主导预约完整并发证据，B主导设备性能报告；非编写者独立初始化和完整流程由全组交叉安排。D提供已有联调证据，不承接所有全组缺口。
- 其他成员AI使用信息、决策原始依据、录屏、最终仓库发布和提交由全组分工；实验B、每周汇报不补做。
- 既有非阻塞边界仍保留：超大JavaScript数字ID处理、部分锁竞争交错未专项验证、辅助工具曾以form类型请求触发现有公共错误映射500。有效JSON请求的权限验证已有记录；本轮不改A公共处理、不改变业务规则或扩展测试。
- 契约01重复审批措辞已依据FR-09、D-011、`ReservationReviewTransactionService`及既有测试统一：同动作200且不重写审计字段，跨动作／取消／过期409。本次仅修正文档，未改变审批实现。

A历史工具版本及模型信息待本人提供；C历史模型版本未留存，README原指向的`chat.md`未在当前提交目录找到，需补齐关键会话或正确路径。20条决策已达到数量要求，但“至少5次真实否决或实质修改”须按实际建议、人工取舍和改动依据核对；D-014/015明确缺少原始对话，不能只根据标题计满。第36页还要求触发轮次，未留存的准确轮号保持未知，不倒造。

历史规格、首次评审、失败日志、原始会话和接受原话不变；当前状态以本说明、故事及sprint为准。公开证据仅链接必要材料，不包含密码、运行数据库、依赖缓存或完整实验副本。本地完成不等于已提交GitHub。


## A补充材料纳入后的交接更新

A的新增材料已按[A入口](member-a/README.md)纳入，保留本说明中的D已接受状态与原始测试结果。A局部需求、ADR、故事及T01～T11追溯已能查阅；其精确模型与早期会话仍有留存限制，不能全部视为已补齐。

本次没有执行D→A或A→B人工交叉检查，没有把A实验副本修复应用到主程序，也没有替成员确认主项目故事done。B性能、C并发和非编写者独立复现待办保持。A的公共请求及严格类型发现另列于A入口，留待相关成员判断，不改变当前D接受结果。
