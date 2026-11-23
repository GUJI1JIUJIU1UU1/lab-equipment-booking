# US-09 最终验收与归档记录

日期：2026-11-23
Story：Epic 3 / Story 3.3 / US-09「审批与驳回预约」（含第二轮补充需求）
验收范围：后端、前端、契约、权限、自动化回归、真实浏览器人工验收。

> 本文件为最终归档记录。此前的 `README.md`（第一轮验收准备报告）、Story 文件、实施规格与历史测试证据均保留，不覆盖、不删除。

## 1. 最终验收结论

**通过（PASS）。** US-09 第一轮审批/驳回能力与第二轮补充需求（管理员预约总览、管理员导航调整、申请人查看驳回原因）均已完成，并通过：

- 后端 93 项自动化测试（0 失败、0 错误、0 跳过）。
- 前端 44 项自动化测试（0 失败）。
- `npx vue-tsc -b` 类型检查通过。
- `npm run build` 生产构建通过。
- 真实浏览器人工验收 B1–B6 全部 PASS；B7 后端自动化 404 防泄露测试 PASS。

截至 2026-11-23，`sprint-status.yaml` 中 US-07、US-08、US-09 均为 `done`，Epic 3 保持 `in-progress`；本归档与当前状态一致，其他 Story 不在 C 模块收尾范围内。

## 2. 浏览器人工验收与权限边界验证（B1–B7）

| 编号 | 验收内容 | 结果 | 验证方式 |
|---|---|---|---|
| B1 | 普通用户导航 | PASS | 浏览器人工确认：仅显示「我的预约」，无「预约管理」「待审批预约」 |
| B2 | 管理员导航 | PASS | 浏览器人工确认：显示「预约管理」，不显示「我的预约」「待审批预约」 |
| B3 | 管理员查看全部预约 | PASS | 浏览器人工确认：默认展示全部状态预约及设备、申请人、时间、用途、状态 |
| B4 | 五种状态筛选 | PASS | 浏览器人工确认：PENDING、APPROVED、REJECTED、CANCELLED、EXPIRED 五种筛选结果正确 |
| B5 | 管理员查看 REJECTED 驳回原因 | PASS | 浏览器人工确认：管理员页面显示驳回原因「不可用」 |
| B6 | 普通用户查看本人 REJECTED 详情 | PASS | 浏览器人工确认：本人预约详情显示驳回原因 |
| B7 | 普通用户访问他人 REJECTED 预约 | PASS | 后端自动化测试证明：他人预约返回 404，响应与不存在预约一致，不泄露预约信息与驳回原因（`ReservationAdminQueryIntegrationTest.detailHidesOthersReviewReasonFromRegularUser`） |

## 3. 自动化测试证据

### 3.1 后端（93/93）

| 测试类 | 项数 | 结果 | 证据文件 |
|---|---|---|---|
| `AccountIntegrationTest` | 11 | 通过 | `backend/target/surefire-reports/com.lab.share.auth.AccountIntegrationTest.txt` |
| `EquipmentIntegrationTest` | 5 | 通过 | `.../com.lab.share.auth.equipment.EquipmentIntegrationTest.txt` |
| `ReservationIntegrationTest`（US-07/08） | 35 | 通过 | `.../com.lab.share.auth.reservation.ReservationIntegrationTest.txt` |
| `ReservationReviewIntegrationTest`（US-09 第一轮） | 30 | 通过 | `.../com.lab.share.auth.reservation.ReservationReviewIntegrationTest.txt` |
| `ReservationAdminQueryIntegrationTest`（第二轮新增） | 12 | 通过 | `.../com.lab.share.auth.reservation.ReservationAdminQueryIntegrationTest.txt` |
| **合计** | **93** | **Failures=0 / Errors=0 / Skipped=0** | — |

### 3.2 前端（44/44）

| 测试文件 | 项数 | 结果 |
|---|---|---|
| `tests/time.test.mjs` | 4 | 通过 |
| `tests/equipment-ui.test.mjs` | 5 | 通过 |
| `tests/reservation-ui.test.mjs` | 15 | 通过（含新增驳回原因可见测试） |
| `tests/admin-reservations-ui.test.mjs` | 10 | 通过（US-09 第一轮） |
| `tests/admin-reservation-manage-ui.test.mjs` | 10 | 通过（第二轮新增） |
| **合计** | **44** | **全部通过，退出码 0** |

原 33 项前端测试全部保留并通过，新增 11 项。

### 3.3 其他门禁

- `npx vue-tsc -b`：退出码 0，无类型错误。
- `npm run build`：成功，产出 `AdminReservationManageView`、`useReservationReview` 等分块。

> 本轮为只读归档，未重复运行测试；以上为最近一次完整执行结果，与 surefire 报告一致。

## 4. 最终接口、DTO、权限与状态核对

| # | 核对项 | 结论 | 依据 |
|---|---|---|---|
| 1 | 管理员 `GET /lab/reservations` 与前端调用一致 | 通过 | 后端 `ReservationController.all`（`@GetMapping` + `hasRole('ADMIN')`）；前端 `listAllReservations` 调用 `/lab/reservations` |
| 2 | 默认全部、五种状态筛选 | 通过 | `findAll(null)` 全量；`status` 白名单校验，非法 400；前端 `ALL` 不传参数，其余传 `params.status` |
| 3 | `reviewReason` 仅 REJECTED 返回 | 通过 | `toReservation` 状态门控（非 REJECTED 强制 null）+ 全局 `default-property-inclusion: non_null` |
| 4 | 普通用户只能查询本人预约 | 通过 | `/mine` SQL `user_id` 条件；`/detail` 非本人返回 404 |
| 5 | 管理员查询全部并可看驳回原因 | 通过 | `/lab/reservations` 仅 ADMIN；`/detail` 管理员可访问任意预约 |
| 6 | 仅 PENDING 可批准/驳回 | 通过 | 前端仅 PENDING 行渲染操作按钮；后端审批状态机仅接受未开始 PENDING |
| 7 | 原有 `/mine`、`/pending`、`/review`、详情、取消兼容 | 通过 | 路由与请求契约未变；回归测试 35 + 30 项通过 |
| 8 | US-08 取消/过期与 US-09 审批事务边界、锁顺序、幂等、死锁重试未退化 | 通过 | `ReservationReviewTransactionService` 未被修改：设备行锁 → 预约行锁 → 锁后 Clock → 同动作幂等 → 非 PENDING → 到期 → 设备可用 → 条件 UPDATE；取消/过期相关类未改动；相关测试全绿 |
| 9 | OpenAPI、后端 DTO、前端 TypeScript 类型一致 | 通过 | 后端 `Reservation` 8 字段（`reviewReason` 可选）；OpenAPI `Reservation.reviewReason` 可选（maxLength 200）；前端 `Reservation.reviewReason?: string` |
| 10 | 无第六种状态、无新增数据库字段 | 通过 | 仅五种状态枚举；迁移目录仅 `V1__accounts_and_sessions.sql`、`V2__equipment_and_reservation_occupation.sql`，`review_reason` 为 V2 既有列 |

## 5. 实施记录索引（保留历史）

| 阶段 | 内容 | 记录位置 |
|---|---|---|
| 第一轮后端 | 审批/驳回接口、事务 Bean、幂等与锁顺序、30 项定向测试 | `_bmad-output/implementation-artifacts/spec-3-2-reservation-review.md`「实施记录（2026-11-22，后端阶段）」 |
| 第一轮前端 | `AdminReservationsView.vue`、`/reservations/pending`、审批弹窗、10 项测试 | 同规格文件前端章节；`frontend/tests/admin-reservations-ui.test.mjs` |
| 第二轮后端 | `GET /lab/reservations`、`reviewReason`、12 项测试 | 同规格文件「第二轮补充规格」；`ReservationAdminQueryIntegrationTest` |
| 第二轮前端 | `AdminReservationManageView.vue`、导航调整、驳回原因展示、11 项新增测试 | 同规格文件前端章节；`AdminReservationManageView.vue`、`useReservationReview.ts`、`ReservationReviewDialogs.vue` |

历史验收准备记录：[README.md](./README.md)（保留）。

## 6. 遗留问题与风险

| 编号 | 遗留事项 | 风险等级 | 说明 |
|---|---|---|---|
| L-01 | 管理员预约总览暂未实现分页 | P2（中低） | 当前 `GET /lab/reservations` 返回全部记录；预约量增长后首屏数据与响应体增大。属已记录的产品增强，不影响本轮验收。 |
| L-02 | 真实 InnoDB 引擎级死锁尚未专项验证 | P1（中高） | H2 自动化测试覆盖死锁逻辑与一次重试，但未在真实 MySQL 触发引擎级死锁；审批/取消/过期三方竞争与 NFR-01 真实并发仍待验证。**不得描述为已通过。** |
| L-03 | PRD 重复审批文字冲突 | 已解决 | 2026-11-23 已按 D-011 修订 PRD：同动作重复审批 200 幂等，跨动作及已取消、已过期预约审批 409，幂等不覆盖原审计字段。 |
| L-04 | NBSP 前后端空白校验细微差异 | P3（低） | 前端 `trim()` 会去除 NBSP，后端 `strip()` 不视为空白；前端更严格，服务端校验为最终依据。 |
| L-05 | US-07、US-09 Sprint 状态收尾 | 已解决 | 2026-11-23 已确认 US-07、US-08、US-09 均为 `done`；US-07 MySQL 10×20 为历史执行通过，不再列为未执行。 |

## 7. 归档签署

- 自动化证据：见第 3 节。
- 浏览器人工验收：B1–B6 全部 PASS；B7 为后端自动化 404 防泄露测试，验证方式见第 2 节。
- 本记录不替代真实 MySQL 专项验证；L-02 保持未完成状态。
- `sprint-status.yaml` 已确认 US-07、US-08、US-09 均为 `done`，Epic 3 保持 `in-progress`。
