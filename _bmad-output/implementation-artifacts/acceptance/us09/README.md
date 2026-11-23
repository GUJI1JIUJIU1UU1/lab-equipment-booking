# US-09 最终验收准备报告（审批与驳回预约）

日期：2026-11-22　范围：验收准备与静态核对。本轮未修改任何业务代码、OpenAPI、PRD、V1/V2、A/B/D 模块、`application.yml`、`sprint-status.yaml`；未执行 Git 写操作与数据库写操作。

## 1. 开发成果核对（静态，通过）

| 核对项 | 位置 | 结论 |
|---|---|---|
| `GET /lab/reservations/pending` | `ReservationController.java` L62–L66，`@PreAuthorize("hasRole('ADMIN')")` → `service.findPending()` | 存在，管理员专属 |
| `PUT /lab/reservations/{reservationId}/review` | `ReservationController.java` L68–L75，`@PreAuthorize("hasRole('ADMIN')")` + `@Positive` | 存在，管理员专属 |
| Service 编排 | `ReservationService.java`：`review` L113、`findPending` L139、`validatedReason` L145、`reviewWithRetry` L159 | 与 spec 一致（事务外重试一次，审批事务 Bean 独立） |
| 前端页面 | `frontend/src/views/AdminReservationsView.vue` | 列表 + 批准确认弹窗 + 驳回原因弹窗，复用 `reservation.ts`/`http.ts`/`shanghaiSlotLabel` |
| 管理员路由 | `frontend/src/router/index.ts` L36：`/reservations/pending`，`meta:{admin:true}`，守卫 L52 强制 admin | 存在 |
| 侧边栏入口 | `frontend/src/App.vue`：`v-if="auth.isAdmin"`「待审批预约」+ pageTitle 分支 | 存在；US-08「我的预约」入口与标题完整保留（纯加法） |

### 前后端契约一致性

| 项 | 后端 | 前端 | 结论 |
|---|---|---|---|
| 响应字段 | `ReservationDtos.Reservation` record 7 字段：`reservationId, equipmentName, applicantName, slotStart, slotEnd, purpose, status` | `reservation.ts` `Reservation` interface 同 7 字段 | 一致，无审计字段 |
| 时间格式 | `Instant` 序列化为 UTC 带 `Z` 字符串 | `slotStart/slotEnd: string`，`shanghaiSlotLabel` 转上海时间显示 | 一致 |
| `/pending` 响应 | `ApiResponse<List<Reservation>>`（`code/msg/data`） | `listPendingReservations()` 解包 `data.data` 为 `Reservation[]` | 一致 |
| 审批请求 | `ReviewInput(String action, String reason)`；REJECT 必填 reason，APPROVE 忽略 reason | `ReviewInput{action, reason?}`；APPROVE 仅发 `{action:"APPROVE"}`，REJECT 发 `{action:"REJECT",reason}` | 一致 |
| 驳回原因校验 | 原始串 ≤200 Unicode 码点，`strip()` 后非空，落库 `strip()` 值 | `[...str].length ≤ 200`，`trim()` 非空；服务端为最终依据 | 一致（NBSP 差异见第 4 节） |
| 错误语义 | 403 非管理员 / 404 不存在 / 400 非法输入 / 409 `STATUS_CONFLICT`、`EQUIPMENT_UNAVAILABLE` | `errorStatus` 分支：409 先刷新列表再提示，403/404/网络异常分别提示，请求中禁重复提交 | 一致 |

## 2. 自动化测试证据核对（现有结果，未重改测试代码）

| 层级 | 证据 | 结果 |
|---|---|---|
| 后端 H2 全量 | `backend/target/surefire-reports/`：`AccountIntegrationTest` 11 + `EquipmentIntegrationTest` 5 + `ReservationIntegrationTest` 35 + `ReservationReviewIntegrationTest` 30 | **81 项，Failures=0 / Errors=0 / Skipped=0** |
| 前端 | `npm test`（time 4 + equipment 5 + reservation 14 + admin-reservations 10） | **33 项全部通过，退出码 0** |
| 类型检查 | `npx vue-tsc -b` | 0 错误 |
| 生产构建 | `npm run build` | 成功，`AdminReservationsView` 分块正常产出 |

## 3. 真实浏览器人工验收（最小流程 B0–B6）

环境复用 US-08 验收体系：验收库 `lab_share_acceptance`、验收应用实例（端口 18080，Flyway 关闭）、合成账号 `acc_user_a`（900001，普通）、`acc_admin`（900003，管理员）、合成设备 `ACC-EQ-01/05/10`。启动方式见 `acceptance/us08/README.md` 第 6–7 节。

**全程约束**：`reservation_id=109、110` 不参与任何写操作；新预约只通过页面提交（不做数据库直接写）；新预约 ID 以页面/接口返回为准并记录。

| 编号 | 操作 | 期望结果 |
|---|---|---|
| B0 前置 | `acc_user_a` 登录，在 `ACC-EQ-01` 提交两条**不同时段**的未来预约，用途分别为 `US09-验收-批准`、`US09-验收-驳回`；记录两条 reservationId | 创建成功，状态「待审批」；时段避开已有预约（active_slot 不冲突） |
| B1 越权 | `acc_user_a` 直接访问 `/reservations/pending`；观察侧边栏 | 路由守卫重定向至 `/profile`；侧边栏**无**「待审批预约」入口 |
| B2 管理员列表 | `acc_admin` 登录 → 侧边栏「待审批预约」 | 入口可见；列表含 B0 两条记录，设备/申请人（验收用户A）/上海时段/用途正确；无 109、110 等历史已处理记录 |
| B3 批准 | 对 `US09-验收-批准` 点「批准」→ 弹窗核对设备/申请人/完整时间/用途及「批准后变为已批准」提示 →「确认批准」 | 确认前不发请求；确认后提示「已批准」，列表自动刷新且该条消失 |
| B4 驳回 | 对 `US09-验收-驳回` 点「驳回」→ 输入原因 `US09-验收-驳回原因：时段与实验室安排冲突` →「确认驳回」 | 空原因/超 200 字时按钮禁用；提交后提示「已驳回」，列表刷新且该条消失 |
| B5 刷新核对 | 点「刷新列表」 | 已处理两条均不再出现（与 B3/B4 合并验证） |
| B6 用户侧终态 | `acc_user_a` →「我的预约」 | 第一条状态「已批准」，第二条状态「已驳回」 |

**驳回原因落库核对（人工只读 SELECT，非写操作）**：

```sql
SELECT reservation_id, status, review_reason, reviewed_by, reviewed_at
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (<B0-批准ID>, <B0-驳回ID>);
```

期望：批准行 `status=APPROVED`、`review_reason IS NULL`；驳回行 `status=REJECTED`、`review_reason` 为上述原因原文；两行 `reviewed_by=900003`、`reviewed_at` 非空。

**收尾**：按 US-08 流程停止验收实例、执行 `cleanup-synthetic-data.sql` 清理 B0 产生的数据，登记新 ID 后归档。

## 4. 遗留问题（如实保留，不在本轮处理）

1. **真实 InnoDB 死锁未专项验证**：H2 测试（含 SQLState 40001 模拟重试）仅覆盖逻辑；真实 MySQL 引擎级死锁与审批/取消/过期三方竞争、NFR-01 真实并发未执行。US-08 的 DB4 死锁流程仅覆盖取消路径。
2. **NBSP 前后端空白校验细微差异**：前端 `trim()` 会去除 NBSP（U+00A0，纯 NBSP 原因在前端被禁止提交），后端 `strip()` 基于 `Character.isWhitespace` 不含 NBSP（后端视为非空可接受）。前端更严格，服务端校验为最终依据，不影响主流程。
3. **PRD L226 重复审批文字冲突**：已记录 D-011，裁定以 FR-09.6～FR-09.9 为准（同动作幂等 200、跨动作/终态 409）；PRD 修订建议「同动作重复审批返回原结果；跨动作或终态预约审批返回 409」留待 PM 处理，本轮不改 PRD。

## 5. 暂停声明

验收准备完成，等待人工浏览器验收（B0–B6）。人工验收通过前不进入签字归档，不修改 `sprint-status.yaml`。
