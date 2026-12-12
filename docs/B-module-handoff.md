# B 模块交接与验证

B模块对应US-04～US-06，三个故事及Epic 2均已完成，并已与A、C、D整合到主项目。开发分支最初从A模块的 `1957fba` 派生，复用账号、认证、Vue路由和V1迁移；当前启动入口与完整交付见[根README](../README.md)。

## 交付范围

- US-04 / Story 2.1 实现设备创建与编辑。数据库唯一约束保护设备编号，编辑接口只接受名称、位置及说明。
- US-05 / Story 2.2 实现设备列表、名称和状态筛选、详情及空结果提示。
- US-06 / Story 2.3 实现维护状态、按上海日期查询 24 槽和 Vue 时段展示。槽状态按维护、有效占用、已过去、空闲的顺序判定。日期接受上海当天至第六天。
- Flyway 的 `V2__equipment_and_reservation_occupation.sql` 创建 `lab_equipment` 和共享 `lab_reservation` 表。C沿用该表和有效槽唯一键，D的使用记录表由已交付的V3迁移创建。

## C、D 的接入点

维护更新在事务内锁定 `lab_equipment` 对应行。C的提交和审批与D的开始使用先在各自事务内锁定同一设备行，再读取和锁定预约行，重新校验设备状态。B的时段投影只读 `lab_reservation`，待审批在开始时刻失效。C的过期服务负责将到期的待审批记录推进到 `EXPIRED` 并释放数据库中的活动槽。

预约提交、审批、取消与实际使用流程已由C、D交付。B的MySQL测试覆盖数据库重复占用约束及设备行锁；D的隔离验证覆盖维护提交后的开始拒绝及使用中的结束操作。跨模块交错竞争的专项覆盖范围见[C交接](C-module-handoff.md)和[D交接](D-module-handoff.md)，不以普通流程通过替代全部竞争场景。

## 运行和复验

先按根目录 README 准备 MySQL 8、数据库连接、JWT 密钥、管理员测试账号。在自建 MySQL 上可用 `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` 固定 JDBC 会话时区。请只对验证用库运行测试，测试会创建合成数据。

```powershell
mvn.cmd -f backend/pom.xml test
mvn.cmd -f backend/pom.xml package '-DskipTests'
java -jar backend/target/lab-share-auth-1.0.0.jar
```

Windows 上若 `spring-boot:run` 在含中文的路径下报告找不到主类，可使用打包后的 JAR。若终端仍有路径编码问题，将 JAR 复制到可写的纯 ASCII 路径再执行。

在另一个终端使用同一测试管理员的 `ADMIN_USERNAME`、`ADMIN_PASSWORD`，可选设置 `SMOKE_BASE_URL`，再执行：

```powershell
node scripts/smoke-equipment.mjs
node scripts/smoke.mjs
Set-Location frontend
npm.cmd ci
npm.cmd test
npm.cmd run build
npm.cmd run dev
```

前端默认代理后端 8080。登录后从侧边栏进入设备目录。用管理员验证新增、编辑及切换维护，用普通用户验证目录、详情和时段查询。

要在 MySQL 重跑 B 的集成测试，使用一个独立空库，通过 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` 设置连接，设置 `SPRING_DATASOURCE_DRIVER_CLASS_NAME=com.mysql.cj.jdbc.Driver`，再运行 `mvn.cmd -f backend/pom.xml test '-Dtest=EquipmentIntegrationTest'`。测试启动时会执行 Flyway。

2026-11-15 本机验证使用 Java 17.0.11、Maven 3.9.9、MySQL 8.0.36 和 Node.js 24.21.0。`mvn test` 通过 16 项（含 A 回归），真实 MySQL 空库成功应用 V1 和 V2，设备集成测试 5 项通过。前端 `npm test` 通过 7 项，`npm run build` 成功。打包 JAR 启动后 `/lab/health` 返回 `UP`，设备冒烟测试覆盖六个接口，账号冒烟测试通过 13 项 HTTP 检查。以上为B开发阶段的历史结果；C/D已完成接入，当前联合验证见[D交接](D-module-handoff.md)。2026-12-12已单独补[设备性能及NFR报告](../evidence/nfr/README.md)：100设备／1000预约，列表和可用性p95分别7.4759ms、6.7174ms，均通过；已补[徐思颖人工检查记录](../evidence/nfr/human-reproduction.md)，范围为登录和D使用链路；B设备创建等前半程仍为自动化证据，不扩写为全部人工复现。

## 需求追溯与验证范围

| 需求 | 设计 | 故事和验证 |
| --- | --- | --- |
| FR-04 / NFR-02 | ADR-02、03、06 | 2.1 · `EquipmentIntegrationTest` · `scripts/smoke-equipment.mjs` |
| FR-05 | ADR-02、03 | 2.2 · `EquipmentIntegrationTest` · `frontend/tests/equipment-ui.test.mjs` |
| FR-06 / NFR-01 | ADR-04、05 | 2.3 · `EquipmentIntegrationTest` 验证槽位、状态、隐私、唯一键和锁；预约10并发×20轮的历史结果及证据范围见[C交接](C-module-handoff.md) |

PRD、史诗和规约按团队契约整理。人机取舍见[决策日志](../decision-log.md)，实验A及结论见[复盘](../retrospective.md)，演示见[录屏](../demo/演示视频.mp4)。性能基准及组员在干净环境复现的证据范围见[PRD的NFR表](../_bmad-output/planning-artifacts/PRD.md#nfr证据与当前结论)。
