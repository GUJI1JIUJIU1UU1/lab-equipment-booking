# US-07 最终验收与归档记录

- 日期：2026-11-23
- Story：Epic 3 / Story 3.1 / US-07「提交预约」
- 验收范围：后端预约提交与冲突控制、H2 自动化、真实 MySQL 并发、真实 HTTP、前端提交入口与构建。

> 本文件为 US-07 最终归档记录。Story 文件、实施相关代码、`decision-log.md`（D-008～D-015）与历史测试证据均保留，不覆盖、不删除。本轮为归档，未重复运行测试，未修改业务代码。

## 1. 最终验收结论

**通过（PASS），附保留事项。** US-07 六项 Story 验收标准均已满足：后端实现完成，H2 37 项自动化测试通过（含 2026-11-23 新增的 08:00–20:00 时段边界测试），真实 MySQL 8.1.0 上 10 并发×20 轮历史执行通过，真实 HTTP 主流程、权限、维护、重复与时段边界通过，前端提交入口实现、用途字符计数统一为 Unicode 码点并构建成功。

保留事项（不阻断 US-07 Story 验收，但须如实记录，不得写为 PASS）：
- 真实 MySQL 10×20 的原始终端输出未单独留存（被后续 H2 全量回归覆盖），证据为 `chat.md` 中的历史执行命令与结果记录。
- 锁等待期间 slotStart 跨越开始时刻的专项边界测试未执行。
- US-07 浏览器人工验收未单独留档（Story 验收标准均为 API/数据库级，不要求浏览器）。
- 其他已知遗留见第 7 节；08:00–20:00 服务端边界与前后端 Unicode 计数已在 2026-11-23 C 模块最后一轮修复中关闭。

## 2. Story 验收标准逐项对照

来源：`_bmad-output/planning-artifacts/stories/3-1-us-07-reservation-submit.md`。

| # | Given / When / Then | 覆盖方式 | 结果 | 证据 |
|---|---|---|---|---|
| 1 | 合法未来时段、正常设备、有效 purpose → 创建 PENDING 并返回 slotStart/slotEnd/PENDING | H2 `createsReservationAndReturnsUtcTimes` + 真实 HTTP | PASS | `ReservationIntegrationTest`；`chat.md` 真实 HTTP |
| 2 | purpose 为空 / 纯空格 / >200 字 / 缺少 → 400 且不创建 | H2 `rejectsPurposePastSlotInvalidSlotAndMaintenance` | PASS | 同上测试 |
| 3 | slotStart ≤ 锁定后 now / 非法整点 / 非法日期窗口 → 400 且不创建 | H2 `rejectsPurposePastSlotInvalidSlotAndMaintenance` | PASS | 同上测试 |
| 4 | 设备不存在 → 404；MAINTENANCE → 409 / EQUIPMENT_UNAVAILABLE | H2 `rejectsPurposePastSlotInvalidSlotAndMaintenance` | PASS | 同上测试 |
| 5 | 同设备同未来时段已有有效占用 → 409 / SLOT_CONFLICT | H2 `rejectsDuplicateActiveOccupation` | PASS | `ReservationIntegrationTest` |
| 6 | 10 个独立连接并发提交同一空闲槽位，重复 20 轮 → 每轮恰好 1 成功、9 冲突、数据库只保留 1 条有效预约 | H2 `tenConcurrentRequestsLeaveOneReservation` + 真实 MySQL 历史执行 | PASS（真实 MySQL 原始终端输出未留存，见第 4 节） | 源码 L333；surefire XML；`chat.md` |

## 3. H2 自动化测试证据

- 测试类：`com.lab.share.auth.reservation.ReservationIntegrationTest`
- 持久化报告：`backend/target/surefire-reports/TEST-com.lab.share.auth.reservation.ReservationIntegrationTest.xml` 与同名 `.txt`
- 结果：**37 run / 0 failures / 0 errors / 0 skipped**（含 US-07 创建、冲突、并发，US-08 取消/过期回归，及 2026-11-23 新增的 08:00–20:00 时段边界测试：`rejectsShanghaiBeforeEightAndAtTwenty`、`acceptsShanghaiAtEightAndAtNineteenThirty`）
- 并发用例 `tenConcurrentRequestsLeaveOneReservation`：`ExecutorService` 固定 10 线程 × 20 轮，每轮断言 `success == 1`、`conflict == 9`、有效占用数 == 1（`backend/src/test/java/com/lab/share/auth/reservation/ReservationIntegrationTest.java` L333 起）

## 4. 真实 MySQL 10 并发×20 轮历史测试记录

- 执行环境：真实 MySQL 8.1.0，数据库 `lab_share`，通过环境变量覆盖数据源（`SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:3306/lab_share...`、驱动 `com.mysql.cj.jdbc.Driver`、`spring.jpa.hibernate.ddl-auto=validate`），命令见 `chat.md`。
- 历史结果（`chat.md` 记录）：
  - US-07 定向 5 项通过，0 失败。
  - 10 并发×20 轮：每轮 10 个并发请求，恰好 1 成功、9 次 409 冲突，数据库仅保留 1 条有效占用。
  - 时区修复（D-012）后在真实 MySQL 重跑，同样通过。
- **原始输出留存说明**：真实 MySQL 运行的 surefire 原始终端输出未单独留存；磁盘上 `backend/target/surefire-reports/` 现存 5 份 XML 为最后一次 H2 全量回归（2026-11-22 23:50–23:51，`jdbc:h2:mem`）所覆盖。因此本条结论以 `chat.md` 中的历史执行命令与结果叙述为证据，**不以独立原始报告为凭**。
- 不得与 US-08/Epic 层面的 NFR-01 真实高并发专项验收混淆：后者仍未执行（见第 7 节 R-05）。

## 5. 真实 HTTP 测试结果（`chat.md` 历史记录）

- 健康检查 `/lab/health` → UP。
- 普通用户注册、登录成功；管理员登录成功。
- 正常预约成功，返回 PENDING + slotStart/slotEnd。
- 重复预约同一槽位 → 409 `SLOT_CONFLICT`。
- 过去时段 → 400。
- 空用途 / 超长用途（>200）→ 400。
- 维护设备 → 409 `EQUIPMENT_UNAVAILABLE`。
- 管理员调用提交预约 → 403。
- B 设备可用性真实接口：维护设备 24 槽均为 MAINTENANCE。
- 合成预约、用户、设备已清理；未复用或修改 79～82 号历史记录。

## 6. 前端测试与构建结果

- US-07 阶段前端 Mock 测试：8 项通过（`chat.md` 记录）。
- 最终全量前端测试：44 项通过（time 4 + equipment-ui 5 + reservation-ui 15 + admin-reservations-ui 10 + admin-reservation-manage-ui 10），含预约提交与冲突相关用例；证据见 `acceptance/us09/final-acceptance.md` 第 3.2 节。
- `npx vue-tsc -b` 类型检查通过（退出码 0）。
- `npm run build` 生产构建成功，`frontend/dist/` 产物存在（含预约相关分块）。
- US-07 浏览器人工双击/回车/视觉验收：未执行，不写为 PASS。

## 7. 未执行项与已知风险（不得写为 PASS）

| 编号 | 事项 | 状态 | 说明 |
|---|---|---|---|
| R-01 | 锁等待期间 slotStart 跨越开始时刻的专项边界测试 | 未执行 | `decision-log.md` D-012 待验证 ③；H2 覆盖锁后 Clock 校验逻辑，但未做真实锁等待时间边界专项 |
| R-02 | US-07 浏览器人工验收留档 | 未执行 | Story 验收标准为 API/数据库级，不阻断；如需课程留证需补做 |
| R-03 | 真实 MySQL 10×20 原始输出留存 | 未留存 | 见第 4 节；保留 `chat.md` 历史执行命令与结果记录，不要求重新执行，也不得据此将 10×20 记为未执行 |
| R-04 | 真实 InnoDB 引擎级死锁 | 未专项验证 | H2 以 SQLState 40001 模拟回滚与一次重试，非引擎级；属 US-08/Epic NFR-01 范围 |
| R-05 | NFR-01 Epic 级真实 MySQL 高并发专项 | 未执行 | 不得与 US-07 的 10×20 结论混淆 |
| R-06 | 每天 08:00～20:00 服务端时段边界校验 | **已修复**（2026-11-23） | `ReservationService.validateSlot` 新增 `LocalTime.isBefore(LocalTime.of(8, 0)) \|\| !isBefore(20:00)` 校验；新增两项边界测试（37 run 全绿）；`deferred-work.md` 对应项已关闭 |
| R-07 | 前后端用途字符计数规则不一致 | **已修复**（2026-11-23） | 前端 EquipmentDetailView 改为 `Array.from(trimmed).length` 码点计数并移除原生 `maxlength="200"` 截断；后端 `codePointCount` 不变；全量前端 44 项测试通过 |

## 8. 归档说明

- 本记录不替代真实 MySQL 专项验证；R-04、R-05 保持未完成状态。
- 本轮已按人工批准将 `sprint-status.yaml` 中 US-07 标记为 done（US-08/09 保持 done，epic-3 保持 in-progress，其他成员 Story 不变）。
- 未修改 A/B/D 模块业务代码、V1/V2、application.yml、OpenAPI；未删除任何历史验收文件。
