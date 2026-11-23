# US-08 验收汇总（简化版）

> 本轮为审查与归档。所有结论基于现有文件、测试报告与执行人报告；**未执行的测试不记为通过**。自动化测试本轮只读取既有报告，未复跑、未改测试代码。

## 0. 实施记录整合（五阶段）

| 阶段 | 范围 | 主要产物 | 状态 |
|---|---|---|---|
| 第一阶段 | `/mine` 列表、详情查询、归属隔离、管理员详情权限、到期 PENDING DTO 投影 | `spec-3-2-reservation-query-cancel.md`；`ReservationController/Service/Repository` 只读端点 | done（H2 11 项，含 US-07 回归） |
| 第二阶段 | 过期持久化、查询兜底、60 秒定时任务（fixedDelay=60_000、initialDelay=60_000）、每批 100、死锁重试 | `spec-3-2-reservation-expiration.md`；`ReservationExpirationService / TransactionService / Scheduler` | done（H2 19 项） |
| 第三阶段 | 取消预约、状态机、幂等、锁顺序（设备行→预约行→锁后 Clock→重检→条件 UPDATE）、并发、死锁回滚后重试一次 | `spec-3-2-reservation-cancel.md`；`ReservationCancellationTransactionService` | done（H2 35 项，含前两阶段回归） |
| 第四阶段 | 前端「我的预约」页面、五状态筛选 + ALL（仅前端）、详情、取消确认弹窗、409/403/404/网络异常处理、防重复提交 | `frontend/src/views/MyReservationsView.vue`、`frontend/src/api/reservation.ts`、`frontend/tests/reservation-ui.test.mjs`（14 项） | done（前端共 23 项通过） |
| 第五阶段 | 验收准备：独立库/账号、V1/V2 结构导入、合成数据脚本、MySQL 专项与浏览器方案、Guard 与清理 | `acceptance/us08/`（README、`sql/setup`、`sql/verify`、`results`、`manifest`、`environment`） | 结构核验（DB5）已完成；合成数据初始化与专项 DB1–DB4 未执行（见第 3 节） |

说明：第四阶段无独立 spec 文件，产物为未跟踪源码与测试（见 Git 工作区）；第五阶段为验收准备与执行记录，非业务代码。三阶段 spec 的 `status` 均为 `done`。

## 1. 环境

- 执行日期：2026-11-22
- 执行人：成员 C（分支 `feat/member-c-reservation`）
- MySQL 版本（`SELECT VERSION()`）：8.1.0（执行人报告）
- 是否满足最低版本（≥ 8.0.16）：是
- 核心表是否全部 InnoDB：是（4 张，`02-schema-check.sql` 的 `innodb_guard` 通过）
- 数据库字符集是否 utf8mb4：是
- Connector/J 实际版本（`mvn dependency:tree`）：8.3.0（执行人报告；本轮未复跑，≥ 8.0.23 满足最低要求）
- 验收库：`lab_share_acceptance`（已创建、四张表已导入并通过五项只读核验、当前为空）
- 验收账号：`lab_acc@127.0.0.1`（已创建、权限已核验）
- 应用实例：本轮**未**启动 18080 验收实例（合成数据未初始化）
- 实例信息（可选审计）：hostname / port / server_uuid 不要求跨成员一致

## 2. 自动化测试

| 项目 | 命令 | 期望 | 实际 | 证据 |
|---|---|---|---|---|
| 后端 H2 | `mvn -f backend/pom.xml -Dtest=ReservationIntegrationTest test` | 35/35 | 35 run, 0 failures, 0 errors, 0 skipped | `backend/target/surefire-reports/com.lab.share.auth.reservation.ReservationIntegrationTest.txt`（本轮读取核实） |
| 前端 | `cd frontend; npm test` | 23/23 | 23 个用例：`reservation-ui` 14 + `equipment-ui` 5 + `time` 4；执行人报告全部通过 | `frontend/tests/*.test.mjs`（本轮计数核实）；无留存报告文件，本轮未复跑 |
| 类型检查 | `cd frontend; npx vue-tsc -b` | 0 错误 | 执行人报告通过 | 本轮未复跑 |
| 生产构建 | `cd frontend; npm run build` | 成功 | 执行人报告成功；构建产物已存在 | `frontend/dist/assets/MyReservationsView-*.js`（产物存在，佐证构建曾成功） |

## 3. MySQL 专项

> 如实记录；**未执行项不记为 PASS**。`lab_share_acceptance` 仅完成结构初始化，未插入合成数据，未启动验收应用，故 DB1–DB4 脚本均未在验收库执行。

| 编号 | 检查 | 脚本 | 结果 | 证据 / 说明 |
|---|---|---|---|---|
| DB5 | 五状态 CHECK、`active_slot` 生成列、唯一索引、InnoDB、utf8mb4、外键、Flyway 隔离 | `02-schema-check.sql`、`m12-schema-constraints.sql` | **已验证** | 执行人报告五项只读核验通过；四张表结构与 V1/V2 一致 |
| DB1 | `active_slot` 取消后释放 | `m01-cancel-active-slot.sql` | **未在验收库执行** | 功能上已在开发库 `lab_share` 真实 MySQL 经浏览器验证（113 取消→槽位释放→114 重订成功）；未在 `lab_share_acceptance` 经 m01 脚本执行 |
| DB2 | 取消后重新预约同一时段 | `m02-rebook-same-slot.sql` | **未在验收库执行** | 同上，浏览器在 `lab_share` 已验证可重订；未在验收库执行 |
| DB3 | Connector/J UTC 写入与读取 | `m11-utc-roundtrip.sql` | **未执行** | 浏览器详情显示正确时间（读路径），但未做脚本化写入-读取往返；预约 900060 未创建 |
| DB4 | InnoDB 行锁与真实死锁回滚 | `m05-deadlock-retry.sql` + `results/m5-deadlock-procedure.md` | **未执行** | 真实 InnoDB 死锁未专项验证（H2 以 SQLState 40001 模拟了回滚与重试，但非引擎级死锁）；预约 900030 未创建 |

未执行原因：`lab_share_acceptance` 未完成合成数据初始化（03/04/06 未执行），未启动 18080 验收应用实例；BCrypt 本地替换与预约时间窗口需在执行现场完成。

## 4. 浏览器人工验收

> 本轮浏览器验收在**原开发库 `lab_share` 对应的真实应用环境**完成，**未在隔离验收库 `lab_share_acceptance` 复现**。

| 编号 | 步骤 | 期望 | 结果 | 证据 / 说明 |
|---|---|---|---|---|
| B1 | 普通用户登录 | 登录成功 | **已验证** | 执行人报告 |
| B2 | 提交未来预约 | 创建成功，待审批 | **已验证** | 执行人报告；Navicat 见新预约 |
| — | 已占用时段不能重复选择 | 冲突拒绝 | **已验证** | 执行人报告（US-07 冲突，观察项） |
| B3 | 打开「我的预约」 | 列表正确显示取消前后记录 | **已验证** | 执行人报告 |
| B4 | 查看预约详情 | 设备、完整日期时间、用途、状态正确 | **已验证** | 执行人报告 |
| B5 | 取消预约 | 确认框展示设备/时间/用途；取消成功 | **已验证** | Navicat：113 → CANCELLED |
| B6 | 取消后重新预约同一时段 | 创建成功（证明 `active_slot` 已释放） | **已验证** | Navicat：114 → PENDING |
| B7 | 管理员与越权边界 | 管理员无取消入口且调用取消返回 403；普通用户取消他人预约返回 404 | **未在本轮明确执行** | 权限矩阵由 H2 自动化（M9）覆盖；真实 UI 边界未单独截图留证 |

Navicat 观察（开发库 `lab_share`，与人工操作一致）：

- `reservation_id=109、110`：EXPIRED（定时过期任务在真实库生效）。
- `reservation_id=113`：CANCELLED（B5 取消）。
- `reservation_id=114`：PENDING（B6 重订）。
- `reservation_id=109、110` 全程未参与任何写操作。

## 5. 清理

- manifest 是否补齐 DB2 与浏览器动态 ID：**未补齐**（DB2/浏览器动态 ID 产生在 `lab_share`，未登记到验收 manifest）。
- 删除预约数 / 会话数 / 设备数 / 用户数：**未执行**（验收库为空，无需清理；开发库 109/110 永不触碰，113/114 属开发库数据，不在验收清理范围）。
- 清理后五项计数是否全部为 0：验收库结构核验后无数据写入，本就为空。

## 6. 结论

- 是否通过：**US-08 功能范围通过**（H2 自动化 35 + 23 全绿，开发库真实浏览器验证核心流程）。
- 例外（按规则不记为通过）：MySQL 专项 DB1–DB4 未在隔离验收库 `lab_share_acceptance` 执行；真实 InnoDB 死锁（DB4）未专项验证；浏览器验收在开发库而非验收库；浏览器 B7 未单独留证。
- 风险与后续事项：见第 8 节。
- 验收人签字：________________（待人工审查后签字）
- 日期：2026-11-22

## 7. FR-08 验收条件逐项对照

来源：`_bmad-output/planning-artifacts/PRD.md` FR-08（第 182–205 行）与 Story `3-2-us-08-reservation-query-cancel.md` 验收标准。

| # | FR-08 可验证后果 | 覆盖方式 | 状态 |
|---|---|---|---|
| 1 | 普通用户调用 `/mine` 只能查询本人预约 | H2（归属查询）+ 浏览器 B3 | 已验证 |
| 2 | 管理员调用 `/mine` 也只查询本人，不扩展为全部 | H2（管理员 `/mine` 仍本人） | 已验证 |
| 3 | 普通用户不能通过 `/mine` 查询他人预约 | H2（仅按 CurrentUser userId 查询） | 已验证 |
| 4 | 普通用户不能查询或取消他人预约详情 | H2（他人详情/取消 → 404） | 已验证 |
| 5 | 管理员查看他人预约详情遵循现有管理员权限 | H2（管理员详情权限） | 已验证 |
| 6 | 「本人查询」与「管理员详情查询」范围不混淆 | H2（两路径独立断言） | 已验证 |
| 7 | PENDING 未开始可取消并释放有效占用 | H2 + 浏览器 B5（113 → CANCELLED，槽位释放） | 已验证 |
| 8 | APPROVED 未开始可取消并释放有效占用 | H2（APPROVED 取消） | 已验证 |
| 9 | 事务获得设备行锁和预约行锁后重新获取 Clock 时间 | H2（锁顺序 + 锁后 Clock 测试） | 已验证 |
| 10 | PENDING 到达/超过开始时间先持久化为 EXPIRED | H2（持久化）+ 浏览器观察 109/110 EXPIRED | 已验证 |
| 11 | PENDING 过期正常提交后取消接口返回 409 | H2（到期 PENDING → 409） | 已验证 |
| 12 | APPROVED 到达/超过开始时间保持 APPROVED，不允许取消 | H2（到期 APPROVED 不变） | 已验证 |
| 13 | APPROVED 已开始取消返回 409 / `STARTED_CONFLICT` | H2（STARTED_CONFLICT 专属 APPROVED） | 已验证 |
| 14 | 重复取消 CANCELLED 返回原预约结果 | H2（幂等） | 已验证 |
| 15 | 重复取消不重算取消时间或覆盖其他状态 | H2（幂等不重复写 `cancelled_at`） | 已验证 |
| 16 | `/mine` 与 `/detail` 对未持久化到期 PENDING 一致响应投影 | H2（DTO 投影） | 已验证 |

Story 验收标准（Given/When/Then）与上表一一对应，全部已验证。

## 8. 遗留问题与风险等级

**P0 / P1：无。** 未发现影响 US-08 功能正确性或安全性的未解决问题。

**P2（已知限制 / 后续事项，非 US-08 阻塞）：**

| 项 | 说明 | 风险 |
|---|---|---|
| DB4 真实 InnoDB 死锁 | H2 用 SQLState 40001 模拟了回滚与一次重试，但未在真实 MySQL 引擎级制造死锁验证 | 低：代码路径与重试逻辑已测；真实引擎行为未确认 |
| 验收库端到端未闭环 | `lab_share_acceptance` 仅结构核验，未插入合成数据、未启动 18080 实例、未跑 DB1–DB4 脚本 | 低：功能已在开发库真实环境验证；隔离验收库流程未走完 |
| 浏览器 B7 未留证 | 管理员 403 / 他人 404 的真实 UI 边界未单独截图 | 低：权限矩阵由 H2（M9）覆盖 |
| 浏览器验收库不一致 | B1–B6 在开发库 `lab_share` 完成，非验收库 | 低：真实 MySQL 行为已覆盖；隔离性未单独验证 |
| NFR-01 10 并发×20 轮 | Epic 成功标准中的真实 MySQL 高并发占用验收未执行（epic-3-context 明确为「待验证目标」） | 低：属 Epic 级性能验收，非 US-08 故事范围 |
| deferred-work.md 既有项 | US-07 08:00–20:00 服务端校验缺失、前端表单切换不重置、前后端用途字符计数不一致、时段网格无选中 aria、EquipmentDetailView 交互测试不足、US-07 时区回滚脚本无唯一键预检 | 低：均为第三阶段审查发现的**既有**问题（非 US-08 引入），已记录 defer，不在本轮修复范围 |
