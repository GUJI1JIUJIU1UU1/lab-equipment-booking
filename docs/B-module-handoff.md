# B 模块交接与验证

本分支从 A 模块的 `1957fba` 派生，复用账号、认证、Vue 路由和 V1 迁移。团队合并时先处理 A 的分支，再审查 B 相对 A 的差异。

## 交付范围

- US-04 / Story 2.1 实现设备创建与编辑。数据库唯一约束保护设备编号，编辑接口只接受名称、位置及说明。
- US-05 / Story 2.2 实现设备列表、名称和状态筛选、详情及空结果提示。
- US-06 / Story 2.3 实现维护状态、按上海日期查询 24 槽和 Vue 时段展示。槽状态按维护、有效占用、已过去、空闲的顺序判定。日期接受上海当天至第六天。
- Flyway 的 `V2__equipment_and_reservation_occupation.sql` 创建 `lab_equipment` 和共享 `lab_reservation` 表。C 接入时沿用该表和有效槽唯一键，D 的使用记录表纳入架构设计，迁移由 D 在接入其服务时提交。

## C、D 的接入点

维护更新在事务内锁定 `lab_equipment` 对应行。C 的提交和审批与 D 的开始使用需先在各自事务内锁定同一设备行，再读取和锁定预约行，重新校验设备状态。B 的时段投影只读 `lab_reservation`，待审批在开始时刻失效。C 仍需将已过期的待审批记录推进到 `EXPIRED` 并释放数据库中的活动槽。

预约提交、审批、取消与实际使用流程由 C、D 交付。维护与这些业务操作的端到端竞争用例等待相应服务接入。B 的 MySQL 测试覆盖数据库重复占用约束及设备行锁。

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

2026-11-15 本机验证使用 Java 17.0.11、Maven 3.9.9、MySQL 8.0.36 和 Node.js 24.21.0。`mvn test` 通过 16 项（含 A 回归），真实 MySQL 空库成功应用 V1 和 V2，设备集成测试 5 项通过。前端 `npm test` 通过 7 项，`npm run build` 成功。打包 JAR 启动后 `/lab/health` 返回 `UP`，设备冒烟测试覆盖六个接口，账号冒烟测试通过 13 项 HTTP 检查。尚待团队完成性能基准、C/D 端到端联调和由非编写者复验。

## 追溯与待评审

| 需求 | 设计 | 故事和验证 |
| --- | --- | --- |
| FR-04 / NFR-02 | ADR-02、03、06 | 2.1 · `EquipmentIntegrationTest` · `scripts/smoke-equipment.mjs` |
| FR-05 | ADR-02、03 | 2.2 · `EquipmentIntegrationTest` · `frontend/tests/equipment-ui.test.mjs` |
| FR-06 / NFR-01 | ADR-04、05 | 2.3 · `EquipmentIntegrationTest` 验证槽位、状态、隐私、唯一键和锁。10 并发×20 轮预约 HTTP 验收等 C 接入 |

PRD、史诗和规约按团队契约整理。M1、M2 实际评审、组内人工决策、实验 A/B 与最终复盘由团队按课程进度填写。
