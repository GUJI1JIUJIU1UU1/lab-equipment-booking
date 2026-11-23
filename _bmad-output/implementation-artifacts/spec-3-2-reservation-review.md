---
title: 'US-09：审批与驳回预约'
type: 'feature'
created: '2026-11-22'
status: 'done'
amended: '2026-11-22'
route: 'oneshot'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 当前 PENDING 预约只能被用户取消或到期转 EXPIRED，管理员无法批准或驳回。US-09 需要新增 `GET /lab/reservations/pending` 与 `PUT /lab/reservations/{reservationId}/review` 两个管理员接口，在五种既有状态、既有 OpenAPI 契约、V1/V2 迁移和 US-08 事务架构全部不变的前提下完成审批与驳回。

**Approach:** 复用 Controller、Service、Repository、DTO 与 `ReservationExpirationService`，新增一个独立审批事务 Bean。事务内严格按「设备行锁 → 预约行锁 → 锁后重读 Clock → 同动作幂等判定 → 非 PENDING 判定 → 到期判定 → 设备可用性判定 → 含状态与时间条件的 UPDATE → 提交」执行。同动作重复审批返回 200 并返回原预约、不重写 `reviewed_by/reviewed_at/review_reason`；跨动作与 CANCELLED/EXPIRED 返回 409 且不覆盖。到期 PENDING 先在同一事务持久化 EXPIRED、正常提交后由外层返回 409。批准要求设备 `AVAILABLE`；驳回要求原始原因不超过 200 个 Unicode 码点，且 `strip()` 后非空（落库 `strip()` 结果）。死锁在原事务回滚后于事务外最多重试一次。`/pending` 复用全局单批过期（每批 100，不循环），并用 SQL 硬过滤保证不返回 `slot_start <= now`。本阶段仅用固定 Clock 与 H2 验证；不修改 A/B/D、OpenAPI、PRD、V1/V2、application.yml、sprint-status，不做前端，不执行真实 MySQL 写或 Git 写操作。

</frozen-after-approval>

## 业务决策记录（D-011）

### 决策一：重复审批幂等

| 当前状态 | 动作 | 结果 |
|---|---|---|
| APPROVED | APPROVE | 200，幂等返回原预约，不重写 `reviewed_by`、`reviewed_at` |
| REJECTED | REJECT | 200，幂等返回原预约，不重写 `review_reason`、`reviewed_by`、`reviewed_at` |
| APPROVED | REJECT | 409 `STATUS_CONFLICT`，不覆盖 |
| REJECTED | APPROVE | 409 `STATUS_CONFLICT`，不覆盖 |
| CANCELLED | APPROVE / REJECT | 409 `STATUS_CONFLICT` |
| EXPIRED | APPROVE / REJECT | 409 `STATUS_CONFLICT` |

统一原则：**同动作重复 → 200 幂等；跨动作或终态 → 409；任何重复都不得重写审计字段。**

### 决策二：审批成功后的用户取消

- 管理员批准先提交：用户随后可在预约开始前正常取消 APPROVED 预约（200，APPROVED → CANCELLED），属 FR-08.8 的合法行为，不视为与审批冲突。
- 用户取消先提交：管理员随后审批返回 409。
- 两侧均遵循「设备行锁 → 预约行锁」统一顺序，不允许状态覆盖。
- 终态唯一：一次竞争只产生一个最终状态。

### 决策三：ReviewInput 契约一致性（本轮核对结果）

核对 [openapi.json L2713–L2750](file:///e:/IDEA/Project/bmad/bmad-team-project/docs/contracts/openapi.json#L2713-L2750)：

| 核对项 | 契约实际 | 结论 |
|---|---|---|
| oneOf | 两分支：`{action:APPROVE}`、`{action:REJECT, reason}` | 与规格一致 |
| required | 分支一 `[action]`；分支二 `[action, reason]` | REJECT 必须携带 reason |
| minLength / maxLength | `reason`：1 / 200 | 与「原始串 ≤200 码点」一致 |
| additionalProperties | **ReviewInput 未声明**；同文件 `ProfileInput` 等 4 处显式声明 `false` | 契约**未禁止**额外字段 |

结论：

- JSON Schema 默认 `additionalProperties: true`，`{action:"APPROVE", reason:"..."}` 只匹配分支一，属**契约合法**请求。因此 **APPROVE 携带 reason 不返回 400**，实现为忽略且不落库、返回 200；既不放宽（不新增契约字段），也不收紧（不拒绝契约允许的输入）。
- 全局 `spring.jackson.deserialization.fail-on-unknown-properties: true`（[application.yml L16–L20](file:///e:/IDEA/Project/bmad/bmad-team-project/backend/src/main/resources/application.yml#L16-L20)）会把 DTO 未声明的字段判为 400；DTO 只声明 `action`、`reason`，其他未知字段一律 400。该配置为既有全局策略，本轮不修改。
- 若团队后续决定严格禁止 APPROVE 携带 reason，需在 OpenAPI 为该 schema 增加 `additionalProperties:false`，届时同步改为 400；该契约变更不在本轮范围。
- 前端约束：APPROVE 只发送 `{ "action": "APPROVE" }`；REJECT 发送 `{ "action": "REJECT", "reason": "..." }`。

### 文档冲突与处理决定

- 冲突来源：[PRD.md L226](file:///e:/IDEA/Project/bmad/bmad-team-project/_bmad-output/planning-artifacts/PRD.md#L226)「重复审批或已取消、已驳回、已过期预约的审批返回409状态冲突。」，以及 UJ-3 异常「重复审批拒绝。」。字面含义覆盖了同动作重复，与 FR-09.6～FR-09.9 冲突。
- 裁定：以 FR-09.6～FR-09.9 为准（与本项目 FR-08「重复取消返回原预约结果」以及 `ReservationCancellationTransactionService` 已有的幂等实现一致）。
- 已记录：decision-log 新增 D-011。
- **待修订事项（本轮不做）**：建议 PM 将 PRD L226 改写为「同动作重复审批返回原结果；跨动作或终态预约审批返回 409」。本轮不修改 PRD、不修改 OpenAPI。

## 验收标准（对应 FR-09 与 Story 3.3）

| # | 验收标准 | 覆盖方式 |
|---|---|---|
| 1 | 普通用户调用 `/pending` 或 `/review` 返回 403；匿名返回 401 | 权限测试 |
| 2 | `/pending` 只返回 `slot_start > now` 的 PENDING | 查询 + SQL 过滤 + 进度测试 |
| 3 | 审批事务在设备行锁、预约行锁之后重新获取 Clock | 锁顺序测试 |
| 4 | 到达或超过开始时间的 PENDING 先持久化为 EXPIRED | 到期测试（DB 断言） |
| 5 | 到期 PENDING 事务正常提交后，审批接口返回 409 | 到期测试 |
| 6 | APPROVE 只允许未开始的 PENDING | 状态测试 |
| 7 | 锁等待期间时段已开始则不得批准 | 并发/时钟测试 |
| 8 | APPROVE 要求设备 `AVAILABLE` | 维护设备测试 |
| 9 | REJECT 只允许未开始的 PENDING | 状态测试 |
| 10 | 驳回原因必填：原始串 ≤200 个 Unicode 码点，`strip()` 后非空 | 校验测试 |
| 11 | 驳回不要求设备 `AVAILABLE` | 维护设备下驳回测试 |
| 12 | 同动作重复审批 200 幂等；跨动作与终态 409 | 幂等矩阵测试 |
| 13 | 驳回与过期释放有效槽位，批准保留 | `active_slot` 断言 |
| 14 | 已批准预约不会被过期任务修改 | 过期并发测试 |
| 15 | 过期、批准、驳回和取消遵循统一事务锁顺序 | 并发测试 + 代码审查 |

## 最终状态转换表

判定顺序（加锁后）：同动作幂等 → 非 PENDING → 到期 → 设备可用性 → 条件 UPDATE。

| # | 当前状态 | 动作 | 条件 | 结果状态 | HTTP / JSON code | 审计字段 |
|---|---|---|---|---|---|---|
| 1 | PENDING | APPROVE | `slotStart > now` 且设备 `AVAILABLE` | APPROVED | 200 / 200 | 写 `reviewed_by`、`reviewed_at`；`active_slot` 保留 |
| 2 | PENDING | APPROVE | `slotStart > now` 且设备非 `AVAILABLE` | PENDING（不变） | 409 / `EQUIPMENT_UNAVAILABLE` | 不写 |
| 3 | PENDING | APPROVE | `slotStart <= now` | EXPIRED（先持久化并提交） | 409 / `STATUS_CONFLICT` | 不写 |
| 4 | PENDING | REJECT | `slotStart > now` 且原因合法 | REJECTED | 200 / 200 | 写 `review_reason`（`strip()` 后）、`reviewed_by`、`reviewed_at`；`active_slot` 释放 |
| 5 | PENDING | REJECT | 原因缺失、`strip()` 后为空，或原始串超 200 码点 | PENDING（不变） | 400 | 不写 |
| 6 | PENDING | REJECT | `slotStart <= now` | EXPIRED（先持久化并提交） | 409 / `STATUS_CONFLICT` | 不写 |
| 7 | APPROVED | APPROVE | — | APPROVED（不变） | 200 / 200（幂等） | **不写**，保留原 `reviewed_by`、`reviewed_at` |
| 8 | APPROVED | REJECT | — | APPROVED（不变） | 409 / `STATUS_CONFLICT` | 不写 |
| 9 | REJECTED | REJECT | — | REJECTED（不变） | 200 / 200（幂等） | **不写**，保留原 `review_reason`、`reviewed_by`、`reviewed_at` |
| 10 | REJECTED | APPROVE | — | REJECTED（不变） | 409 / `STATUS_CONFLICT` | 不写 |
| 11 | CANCELLED | APPROVE / REJECT | — | CANCELLED（不变） | 409 / `STATUS_CONFLICT` | 不写 |
| 12 | EXPIRED | APPROVE / REJECT | — | EXPIRED（不变） | 409 / `STATUS_CONFLICT` | 不写 |
| 13 | 不存在 | 任意 | — | — | 404 | — |
| 14 | 任意 | 任意 | 非 admin | — | 403 | — |
| 15 | 任意 | 任意 | `action` 非法或原因非法 | — | 400 | — |

不变式：只使用 PENDING、APPROVED、CANCELLED、REJECTED、EXPIRED 五种状态，不新增第六种；`active_slot` 为虚拟生成列，应用与脚本均不直接写；APPROVED 保留占用，REJECTED/CANCELLED/EXPIRED 释放占用。

## 并发预期

| 并发组合 | 预期 |
|---|---|
| APPROVE ∥ APPROVE | 两个都 200；先者写审计字段，后者幂等返回，`reviewed_at` 不重算 |
| REJECT ∥ REJECT | 两个都 200；原因与 `reviewed_at` 保持先者值，不被覆盖 |
| APPROVE ∥ REJECT | 先提交者生效；后者 409；无覆盖；终态唯一 |
| APPROVE ∥ 用户取消 | 取消先提交 → 审批 409；审批先提交 → 取消合法成功（200，APPROVED → CANCELLED） |
| REJECT ∥ 用户取消 | 先提交者生效，另一方 409；终态 ∈ {REJECTED, CANCELLED} |
| APPROVE ∥ 定时过期 | `slotStart > now`：审批成功，过期任务只处理 PENDING，不触碰 APPROVED；`slotStart <= now`：终态 EXPIRED，审批 409 |
| REJECT ∥ 定时过期 | 终态 ∈ {REJECTED, EXPIRED} |
| 审批 ∥ 取消 ∥ 过期 | 终态唯一，无覆盖；`slotStart <= now` 时终态必须为 EXPIRED |

## API 设计（严格匹配现有 OpenAPI，不修改契约）

### `GET /lab/reservations/pending`

- 权限：`ROLE_ADMIN`。
- 成功：HTTP 200，`{ "code": 200, "msg": "...", "data": Reservation[] }`。
- 处理顺序：先复用单批过期（最多 100 条），再用 `slot_start > now` 过滤查询。
- 排序：`slot_start ASC, reservation_id ASC`（实现约定，不构成契约）。
- 不返回任何 `slot_start <= now` 的记录，无论是否已被持久化。
- 响应仅七个字段（`reservationId`、`equipmentName`、`applicantName`、`slotStart`、`slotEnd`、`purpose`、`status`），不返回审计字段。
- 无分页（契约为数组）。

### `PUT /lab/reservations/{reservationId}/review`

- 权限：`ROLE_ADMIN`；`reservationId` 使用 `@Positive`，非正数返回 400。
- 请求体严格匹配 `ReviewInput` oneOf（契约核对见决策三）：
  - `{ "action": "APPROVE" }`；携带 `reason` 不报错，忽略且不落库。
  - `{ "action": "REJECT", "reason": "..." }`，`reason` 必填；原始串 ≤200 码点，`strip()` 后非空。
- DTO 只声明 `action`、`reason`；其他未知字段受全局 `fail-on-unknown-properties: true` 约束返回 400。
- 成功：HTTP 200，`{ "code": 200, "msg": "...", "data": Reservation }`。
- 错误映射：

| 场景 | HTTP | 业务码 |
|---|---|---|
| 非管理员 | 403 | —（框架拦截） |
| 匿名 | 401 | — |
| 预约不存在 | 404 | — |
| `action` 非法；REJECT 原因缺失、`strip()` 后为空或原始串超 200 码点；未知字段 | 400 | — |
| 设备维护中批准 | 409 | `EQUIPMENT_UNAVAILABLE` |
| 到期、跨动作重复、CANCELLED、EXPIRED | 409 | `STATUS_CONFLICT` |
| 死锁重试后仍失败 | 500 | — |

- 响应包字段为 `code`、`msg`、`data`（见 `ApiResponse`），不是 `message`。

## 事务、并发与锁设计

### 审批事务（新增 `ReservationReviewTransactionService`）

`@Transactional`，方法返回领域结果而非直接抛 409，确保到期 EXPIRED 能正常提交：

1. `lockEquipment(equipmentId)`：锁设备行（批准需读 `status`；驳回也锁，以保持全局锁顺序）。
2. `lockReviewById(reservationId)`：`SELECT ... FOR UPDATE` 锁预约行；不存在抛 404（不写库）。
3. `Instant now = clock.instant()`：**锁后**重新获取时钟。
4. 若当前状态等于目标状态 → 返回 `SUCCESS`（幂等，不执行 UPDATE）。
5. 若当前状态不是 `PENDING` → 返回 `STATUS_CONFLICT`。
6. 若 `!slotStart.isAfter(now)` → 调用既有 `expirePending(reservationId, now)`；影响 1 行返回 `EXPIRED_CONFLICT`；0 行走防御性重读。
7. 若动作为 APPROVE 且设备状态非 `AVAILABLE` → 返回 `EQUIPMENT_UNAVAILABLE`。
8. 条件 UPDATE：
   - 批准：`SET status='APPROVED', reviewed_by=?, reviewed_at=? WHERE reservation_id=? AND status='PENDING' AND slot_start>?`
   - 驳回：`SET status='REJECTED', review_reason=?, reviewed_by=?, reviewed_at=? WHERE reservation_id=? AND status='PENDING' AND slot_start>?`
9. 影响 1 行 → `SUCCESS`；0 行 → 防御性重读（目标状态则幂等成功；到期则 `EXPIRED_CONFLICT`；否则 `STATUS_CONFLICT`）。

说明：并发正确性的**主机制**是「先锁行、再读状态」，不是 0 行分支；0 行重读仅作为条件不满足时的兜底。

### Service 编排（`ReservationService`）

1. 入参校验（400），在进入事务前完成：`action` ∈ {APPROVE, REJECT}；REJECT 的 `reason` 原始串 `codePointCount ≤ 200` 且 `strip()` 后非空，落库值取 `strip()` 结果；APPROVE 携带的 `reason` 忽略且不落库。空白统一用 `String.strip()`（基于 `Character.isWhitespace`，覆盖全角空格 U+3000），不使用仅处理 ≤U+0020 的 `trim()`。
2. `repository.findById(reservationId)` 获取 `equipmentId` 与存在性；不存在返回 404。此处不复用用户作用域的 `findById`，避免额外触发过期。
3. `reviewWithRetry`：事务外循环，首次失败若 `isDeadlock` 则重试一次，否则抛出（→500）。
4. 结果映射：`SUCCESS` → 重新 `findById` + `toReservation` 投影后返回；`EXPIRED_CONFLICT` → 409「预约已过期，不能审批」；`EQUIPMENT_UNAVAILABLE` → 409 + 该业务码；`STATUS_CONFLICT` → 409「当前预约状态不能审批」。
5. `reviewed_by` 取 `CurrentUser.userId()`，不接受客户端指定。

### `/pending` 编排

1. `expirationService.expireScheduledBatch()`：复用现有全局批次，内部 `BATCH_SIZE = 100`，单次调用不循环。
2. `Instant now = clock.instant()`，同一时刻用于查询与投影。
3. `repository.findPending(now)`：`WHERE status='PENDING' AND slot_start > ?`。
4. 超过 100 条的到期记录本次不处理，已被 SQL 过滤排除，由后续调度批次继续持久化。
5. 不修改定时任务配置（`fixedDelay=60_000`、`initialDelay=60_000`、线程池 size=1）。

## 与 US-08 的复用关系

| 复用项 | 来源 | 用法 |
|---|---|---|
| 控制器模式与权限注解 | `ReservationController` | 同类 `@RequestMapping("/lab/reservations")`，方法级 `@PreAuthorize("hasRole('ADMIN')")` |
| 非事务外层 + 事务 Bean + 死锁重试 | `ReservationService.cancelWithRetry`、`isDeadlock` | 审批沿用同一结构，重试次数同为一次 |
| 锁顺序与领域结果返回 | `ReservationCancellationTransactionService.cancel` | 逐条镜像：设备行锁 → 预约行锁 → 锁后 Clock → 幂等 → 状态 → 过期 → 条件 UPDATE |
| 到期持久化 | `ReservationRepository.expirePending` | 与取消完全相同，不新增机制 |
| 全局批量过期 | `ReservationExpirationService.expireScheduledBatch` | `/pending` 直接复用，`BATCH_SIZE = 100` 不变 |
| 单条过期 | `ReservationExpirationService.expireReservation` | 仅保留既有查询路径使用，审批不重复调用 |
| UTC 时间处理 | `ReservationRepository.utcTimestamp`、`utcCalendar` | 新增查询/更新沿用同一工具 |
| 响应投影 | `ReservationService.toReservation` | `/pending` 与审批响应复用，保持 PENDING 到期投影一致 |
| 集成测试基建 | `ReservationIntegrationTest` | 固定 Clock、`@SpyBean`、`TransactionTemplate`、`CountDownLatch`、`insertReservation` 等 helper |

不变项：不修改取消接口行为、不修改 `/mine` 与 `/detail`、不修改 `lockActiveSlot`、不修改调度配置、不修改 `active_slot` 生成列与唯一索引。

## 数据与持久化

- 不需要新增迁移：V2 已包含 `review_reason VARCHAR(200)`、`reviewed_by BIGINT`（外键 → `sys_user`）、`reviewed_at TIMESTAMP(6)`。
- 驳回原因落库为 `strip()` 后的值；原始串与落库值均不超过 200 个码点，与列宽一致。
- `active_slot` 由生成列自动维护，审批代码不写该列。
- 时间一律以 UTC 存取，接口返回带 `Z` 的时间。
- 审计字段不进入响应（遵循 D-010 与 OQ-01）。

## 前端（阶段二，本阶段不做）

- 新增 `listPendingReservations()` 与 `reviewReservation(id, input)` 到 `frontend/src/api/reservation.ts`。
- 新增管理员待审批视图与 `/reservations/pending` 路由（`meta.admin`）。
- 处理 400、403、404、409 与网络异常。
- **`App.vue` 归属未确认，本阶段及阶段二未确认前不得修改**；导航入口后置，先保证直链可用。
- 本阶段不创建任何前端文件。

## 测试计划

### 功能与幂等（12 项）

1. APPROVE 未来 PENDING + 设备 AVAILABLE → 200，APPROVED，`active_slot` 保留，审计字段已写。
2. APPROVE + 设备 MAINTENANCE → 409 `EQUIPMENT_UNAVAILABLE`，状态仍 PENDING，审计字段为 NULL。
3. REJECT 未来 PENDING + 合法原因 → 200，REJECTED，`review_reason` 为 `strip()` 后值，`active_slot` 为 NULL。
4. 设备 MAINTENANCE 下 REJECT → 200（驳回不要求设备可用）。
5. APPROVED + APPROVE → 200 幂等，`reviewed_by`、`reviewed_at` 前后一致。
6. REJECTED + REJECT → 200 幂等，`review_reason`、`reviewed_by`、`reviewed_at` 前后一致。
7. APPROVED + REJECT → 409，仍 APPROVED，`review_reason` 仍 NULL。
8. REJECTED + APPROVE → 409，仍 REJECTED。
9. CANCELLED + APPROVE / REJECT → 409。
10. EXPIRED + APPROVE / REJECT → 409。
11. 已到开始时间 PENDING + APPROVE → 409 且 DB 为 EXPIRED，审计字段为 NULL。
12. 已到开始时间 PENDING + REJECT → 同上，`review_reason` 为 NULL。

### 校验与权限（8 项）

> 码点按 `String.codePointCount` 计算，与 OpenAPI `maxLength` 的码点语义一致（非 UTF-16 `length()`）。

13. REJECT 缺少 `reason` → 400，状态不变。
14. 纯 ASCII 空格、空串、仅全角空格 U+3000 → 400（`strip()` 后为空）。
15. 恰好 200 个码点（含中文或 emoji）→ 200，落库 200 码点。
16. 201 个码点 → 400。
17. 原始 201 码点但首尾空格可被 `strip()` 缩短 → **仍 400**（长度按原始串判定）。
18. 首尾含半角或全角空格、中间含空格 → 200，落库为 `strip()` 后的字符串且保留中间空格。
19. APPROVE 携带 `reason` → 200，`review_reason` 保持 NULL；携带未知字段 → 400（全局 Jackson 策略）。
20. 普通用户调用 `/review`、`/pending` → 403；匿名 → 401；不存在预约 → 404；非正 `reservationId` → 400。

### `/pending`（4 项）

21. 仅返回 `slot_start > now` 的 PENDING；混入其他状态与已到期 PENDING 均不出现。
22. 插入 105 条到期 PENDING → 调用后返回空数组；本次仅持久化 100 条，其余 5 条仍为 PENDING（证明单批上限且不循环）。
23. 到期 PENDING 在 `/pending` 调用后持久化为 EXPIRED（DB 断言）。
24. 排序稳定为 `slot_start ASC, reservation_id ASC`。

### 并发与死锁（4 项）

25. 两管理员并发 APPROVE → 两个 200，终态 APPROVED，仅一个 `reviewed_at`。
26. 两管理员并发 REJECT → 两个 200，`review_reason` 唯一。
27. APPROVE ∥ REJECT → 一个 200、一个 409，无覆盖。
28. 死锁模拟（SQLState 40001）→ 事务外重试一次，最终状态一致、无脏写。

### 待验证（不在 H2 结论内）

- 真实 MySQL 的 InnoDB 死锁与三方竞争（审批/取消/过期）——H2 测试仅覆盖逻辑，不宣称引擎级验证。
- NFR-01 真实 MySQL 10 并发 × 20 轮。

## 范围外与不做项

- 不新增预约状态，不修改 OpenAPI、PRD、V1/V2、application.yml、sprint-status。
- 不修改 A/B/D 模块，不修改共享前端文件中归属未确认的 `App.vue`。
- 不新增第二套过期机制，不修改定时任务参数。
- 不执行真实 MySQL 写操作，不执行 Git 写操作。
- 不统一改写 US-07 `purpose` 的 `trim()` 口径；Unicode 空白统一仅在 US-09 审批原因内使用 `strip()`。
- 不实现审批成功后的通知、审计查询接口或驳回原因展示（契约不含该字段）。
- 本阶段不写 Java、前端、测试代码。

## 风险

| 风险 | 级别 | 说明 |
|---|---|---|
| 事务内抛 409 会回滚 EXPIRED 持久化 | P1 | 事务方法必须返回结果、由 Service 在提交后映射异常 |
| 驳回漏锁设备行导致锁序不一致 | P1 | 驳回也须先锁设备行，仅不校验设备状态 |
| 幂等与 409 混淆 | P1 | 严格按「同动作 200、跨动作/终态 409」判定，先读状态再 UPDATE |
| PRD L226 措辞未修订造成复评歧义 | P2 | 已记录 D-011 与待修订事项，不擅自改 PRD |
| `/pending` 因批量上限返回旧数据 | P2 | SQL 硬过滤 `slot_start > now` 保证不返回已开始记录 |
| `App.vue` 被他人未提交修改 | P2 | 阶段二前先确认归属，未确认不修改 |

## 实施记录（2026-11-22，后端阶段）

实际落地与上文设计的差异仅有一点：`STATUS_CONFLICT` 场景（到期、跨动作、CANCELLED、EXPIRED）统一带业务码 `STATUS_CONFLICT`，与上文状态转换表一致；`EXPIRED_CONFLICT` 的消息为「预约已过期，不能审批」。

### 实施文件

| 文件 | 变更 |
|---|---|
| `backend/src/main/java/com/lab/share/auth/reservation/ReservationDtos.java` | 新增 `ReviewInput(String action, String reason)` |
| `backend/src/main/java/com/lab/share/auth/reservation/ReservationRepository.java` | 新增 `ReviewRow`、`lockReviewById`、`findReviewById`、`approve`、`reject`、`findPending` |
| `backend/src/main/java/com/lab/share/auth/reservation/ReservationReviewTransactionService.java` | 新增审批事务 Bean，返回 `ReviewOutcome` |
| `backend/src/main/java/com/lab/share/auth/reservation/ReservationService.java` | 新增 `review`、`findPending`、`validatedReason`、`reviewWithRetry`；构造函数新增审批事务依赖 |
| `backend/src/main/java/com/lab/share/auth/reservation/ReservationController.java` | 新增 `GET /pending`、`PUT /{reservationId}/review`（方法级 `hasRole('ADMIN')`） |
| `backend/src/test/java/com/lab/share/auth/reservation/ReservationReviewIntegrationTest.java` | 新增 28 项定向测试 + 2 项补充并发/重试测试 |

### 实施结果

- 定向测试：`ReservationReviewIntegrationTest` 30 项通过（28 项计划 + 2 项补充：审批与用户取消并发、第二次死锁不再重试），failures=0, errors=0。
- 回归测试：`ReservationIntegrationTest` 35 项通过（failures=0, errors=0）。
- 全量后端：`AccountIntegrationTest` 11、`EquipmentIntegrationTest` 5、两个预约测试类 65，共 81 项全部通过。
- 未修改：A/B/D 模块、OpenAPI、V1/V2、`application.yml`、PRD、`sprint-status.yaml`、前端。

## 第二轮补充规格（2026-11-22 浏览器验收反馈）

本阶段在保留第一轮全部成果（审批幂等、锁顺序、死锁重试、权限、81 项后端测试、33 项前端测试与验收记录）的前提下，补充三项需求。不新建 Story，US-09 状态由完成回退为 `in-progress`，补充完成后再验收。

### 1. 管理员预约总览

新增 `GET /lab/reservations`（与既有 `POST` 同路径，按 HTTP 方法区分）。

- 权限：`@PreAuthorize("hasRole('ADMIN')")`；普通用户 403，匿名 401。
- 参数：可选 `status`，取值 `PENDING`、`APPROVED`、`REJECTED`、`CANCELLED`、`EXPIRED`；缺失或空串表示全部，其他值返回 400。
- 排序：`slot_start DESC, reservation_id DESC`（复用 `/mine` 约定）。
- 响应：`ApiResponse<List<Reservation>>`，字段与既有 `Reservation` 一致。
- 到期一致性：先调用一次 `expirationService.expireScheduledBatch()`（同 `/pending`，单批 100、不循环），再查询与投影。
- 不新增分页；数据量增长另立需求。

### 2. 驳回原因可见

`Reservation` DTO 增加第 8 个可选字段 `String reviewReason`。

- 仅 `status = REJECTED` 时返回；其他四种状态在 `toReservation` 中强制置为 `null`，配合全局 `default-property-inclusion: non_null` 直接从响应中省略。
- 不新增 `reviewedBy`、`reviewedAt`。
- 不新增数据库字段；复用 V2 既有 `review_reason VARCHAR(200)`。
- 数据可见范围：
  - `/mine`：本人全部预约，REJECTED 返回原因。
  - `/detail`：本人或管理员；他人普通用户 404，不泄露原因。
  - `/lab/reservations`：管理员全部，REJECTED 返回原因。
  - `/pending`：仅 PENDING，恒不返回。

### 3. 后端改动点

| 文件 | 变更 |
|---|---|
| `ReservationDtos.java` | `Reservation` 增加 `String reviewReason` |
| `ReservationRepository.java` | `RESERVATION_SELECT` 增加 `r.review_reason`；`ReservationRow` 增加字段；`mapReservation` 增加映射；新增 `findAll(String status)` |
| `ReservationService.java` | 新增 `findForAdmin(String status)`（校验状态、触发一次批量过期、查询投影）；`toReservation` 增加 REJECTED 门控 |
| `ReservationController.java` | 新增 `@GetMapping` 管理员总览 |
| 新增测试类 | `ReservationAdminQueryIntegrationTest` |

不变项：审批事务、锁顺序、幂等矩阵、取消、过期、`/mine`、`/pending`、`/review` 行为、V1/V2、`application.yml`、A/B/D 模块。

### 4. 前端改动点

| 文件 | 变更 |
|---|---|
| `src/api/reservation.ts` | `Reservation` 增加 `reviewReason?: string`；新增 `listAllReservations(status?)` |
| `src/views/AdminReservationManageView.vue`（新） | 预约管理：状态筛选、表格、仅 PENDING 批准/驳回 |
| `src/reservation/useReservationReview.ts`（新） | 抽取审批状态、码点校验、提交、409 刷新、防重复提交 |
| `src/reservation/ReservationReviewDialogs.vue`（新） | 抽取批准/驳回弹窗模板 |
| `src/views/AdminReservationsView.vue` | 改用共用逻辑，DOM 与行为不变 |
| `src/views/MyReservationsView.vue` | 详情在 REJECTED 且有 `reviewReason` 时展示「驳回原因」 |
| `src/router/index.ts` | 新增 `/reservations/manage`，`meta.admin=true`；保留既有路由 |
| `src/App.vue` | 普通用户「我的预约」；管理员显示「预约管理」，隐藏「我的预约」与「待审批预约」入口 |
| `tests/admin-reservation-manage-ui.test.mjs`（新） | 导航、筛选、只读、审批、驳回原因、异常与防重复 |

### 5. 测试计划

后端新增 12 项：

1. 管理员全量 200，五种状态齐全。
2. 五种状态筛选分别正确。
3. 非法 status → 400。
4. 普通用户 403；匿名 401。
5. 缺失 status 等价全部。
6. 排序稳定。
7. 到期 PENDING 投影/持久化为 EXPIRED。
8. REJECTED 返回 `reviewReason`；其他四种响应不含该键。
9. `/mine` 本人 REJECTED 含原因。
10. 普通用户访问他人详情 404。
11. 管理员访问他人 REJECTED 详情含原因。
12. 响应不含 `reviewedBy`/`reviewedAt`；`/pending` 语义不变。

前端新增 10 项：

1. 普通用户导航有「我的预约」、无「预约管理」。
2. 管理员导航有「预约管理」、无「我的预约」「待审批预约」。
3. 默认全量列表字段正确。
4. 五种状态筛选。
5. 仅 PENDING 显示批准/驳回。
6. 批准二次确认与刷新。
7. 驳回原因校验与刷新。
8. 409/403/404/网络异常。
9. REJECTED 详情展示驳回原因。
10. 非 REJECTED 不展示驳回原因。

回归门禁：后端原 81 项、前端原 33 项必须继续全绿；`npx vue-tsc -b` 与 `npm run build` 必须通过。

### 6. 阶段划分

- **阶段 A（本轮）**：PRD FR-08/FR-09、US-09 Story、OpenAPI、本规格、`sprint-status.yaml`。不编码。
- **阶段 B**：后端 DTO/Repository/Service/Controller + 12 项测试。
- **阶段 C**：前端 API/页面/导航/详情/共用组件 + 10 项测试。
- **阶段 D**：全量回归与浏览器重新验收（B0–B6 扩展：预约管理筛选、驳回原因可见）。

### 7. 风险

| 风险 | 级别 | 处理 |
|---|---|---|
| 全量列表无分页 | P2 | 本轮接受，后续按需立分页需求 |
| 抽取审批弹窗改动既有页面 | P1 | 保持 DOM 与行为不变，回归 10 项既有测试 |
| 历史脏数据非 REJECTED 却有 `review_reason` | P2 | `toReservation` 状态门控，强制 null |
| 管理员导航隐藏「待审批预约」影响使用习惯 | P2 | 路由与页面保留，可直链；预约管理整合功能 |
