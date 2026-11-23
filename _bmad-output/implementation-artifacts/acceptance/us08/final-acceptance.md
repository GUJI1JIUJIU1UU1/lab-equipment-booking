# US-08 最终验收与归档记录

- 日期：2026-11-23
- Story：Epic 3 / Story 3.2 / US-08「查询和取消本人预约」
- 验收范围：本人预约列表与详情、归属隔离、取消与幂等、PENDING 过期、APPROVED 到开始时间后的状态、前后端自动化回归及真实环境核心流程。

> 本文件为 US-08 最终归档入口。既有 `README.md` 验收方案、`results/summary-template.md` 验收汇总、SQL、环境与 manifest 文件均保留，不覆盖、不删除。本归档引用既有执行记录，未重新运行测试，未执行数据库写操作。

## 1. 最终验收结论

**通过（PASS），附保留事项。** US-08 六项 Story 验收标准均已由现有 H2 自动化证据覆盖；开发库真实应用环境的浏览器 B1–B6 验证了核心用户流程，DB5 结构核验通过。US-08 阶段前端 23 项测试通过；最终全量后端 93 项、前端 44 项回归结果见 US-09 最终归档。

以下事项不记为 PASS，也不扩大上述结论：

- MySQL DB1–DB4 未在隔离验收库 `lab_share_acceptance` 执行。
- US-08 浏览器 B7 的管理员 403、普通用户取消他人预约 404 未单独留存真实 UI 证据；权限规则已有 H2 自动化覆盖。
- 真实 InnoDB 引擎级死锁未专项验证。
- US-08/Epic NFR-01 真实高并发专项未验证。

## 2. Story 验收标准逐项对照

来源：`_bmad-output/planning-artifacts/stories/3-2-us-08-reservation-query-cancel.md`。详细 FR-08 对照及既有证据说明见 `results/summary-template.md` 第 2～4、7 节。

| # | Story 验收标准摘要 | 覆盖方式 | 结果 |
|---|---|---|---|
| 1 | `/mine` 和本人详情只返回本人数据；管理员调用 `/mine` 仍为本人范围 | H2 归属与管理员范围测试；浏览器 B3/B4 | PASS |
| 2 | 普通用户查询或取消他人预约返回 404，不泄露归属 | H2 权限与归属测试 | PASS；真实 UI 边界未单独留证 |
| 3 | 本人未开始 PENDING/APPROVED 可取消，状态转为 CANCELLED 并释放有效槽位 | H2 两类状态取消测试；浏览器 B5/B6 验证取消与重订 | PASS |
| 4 | 重复取消 CANCELLED 返回原预约结果，不重算取消时间 | H2 幂等与审计字段保持测试 | PASS |
| 5 | PENDING 到达开始时间后持久化为 EXPIRED；取消在事务提交后返回 409 | H2 过期持久化与取消冲突测试；开发库 109/110 的 EXPIRED 观察 | PASS |
| 6 | APPROVED 到达开始时间后保持 APPROVED；取消返回 409/`STARTED_CONFLICT` | H2 状态保持与专属错误测试 | PASS |

## 3. 实施与证据索引

| 阶段/证据 | 归档位置 | 结论 |
|---|---|---|
| 第一阶段：列表、详情、归属与 DTO 投影 | `../../spec-3-2-reservation-query-cancel.md` | 规格状态 done |
| 第二阶段：过期持久化、查询兜底与定时任务 | `../../spec-3-2-reservation-expiration.md` | 规格状态 done |
| 第三阶段：取消、幂等、锁顺序与并发回归 | `../../spec-3-2-reservation-cancel.md` | 规格状态 done |
| 五阶段实施整合 | `results/summary-template.md` 第 0 节 | 保留原实施记录，不另建重复规格 |
| 后端 H2 | `backend/target/surefire-reports/com.lab.share.auth.reservation.ReservationIntegrationTest.txt` | 35 run，0 failures，0 errors，0 skipped |
| 前端、类型与构建 | `results/summary-template.md` 第 2 节 | US-08 阶段 23 项及类型检查、构建按既有执行记录归档 |
| 最终全量回归 | `../us09/final-acceptance.md` 第 3 节 | 后端 93 项、前端 44 项；不重复编造输出 |
| MySQL 专项 | `results/summary-template.md` 第 3 节及 `sql/` | DB5 已验证；DB1–DB4 保持未执行/未在验收库执行 |
| 浏览器人工验收 | `results/summary-template.md` 第 4 节 | 开发库 B1–B6 已验证；US-08 B7 未单独留证 |

## 4. 契约与跨 Story 边界

- `GET /lab/reservations/mine`、`GET /lab/reservations/{reservationId}`、`POST /lab/reservations/{reservationId}/cancel` 的后端、前端调用与 OpenAPI 路径和方法一致。
- `reviewReason` 是 US-09 第二轮扩展的可选响应字段，仅 REJECTED 返回；FR-08 中本人驳回原因可见及他人 404 防泄露证据统一归档于 US-09，不重复解释为 US-08 浏览器 B7 已通过。
- 取消、过期与审批共用设备行锁、预约行锁、锁后 Clock 重检和条件 UPDATE；US-09 回归证据用于确认相关能力未退化。

## 5. 遗留事项

| 编号 | 事项 | 当前状态 | 归档要求 |
|---|---|---|---|
| U-01 | 隔离验收库 DB1–DB4 | 未执行或未在验收库执行 | 不得写成 PASS；如后续补做，保存命令与实际输出 |
| U-02 | US-08 浏览器 B7 权限边界留证 | 未单独执行 | H2 已覆盖权限规则，不冒充真实 UI 证据 |
| U-03 | 真实 InnoDB 引擎级死锁 | 未专项验证 | H2 SQLState 40001 模拟不等于真实引擎死锁 |
| U-04 | US-08/Epic NFR-01 真实高并发专项 | 未验证 | 与 US-07 历史 MySQL 10×20 通过分开记录 |
| U-05 | 其他既有 deferred 项 | 见 `results/summary-template.md` 第 8 节与 `../../deferred-work.md` | 不在本归档重复扩展为新需求 |

## 6. 归档说明

- 本归档结论限于 US-08 功能范围，不替代 Epic NFR 或全团队验收。
- US-07 的真实 MySQL 8.1.0、10 个独立连接、20 轮、每轮 1 成功/9 冲突/1 有效占用属于历史执行通过，原始记录来自 `chat.md`，完整终端输出未单独留存；该证据不归入 US-08 DB1–DB4 或 Epic NFR-01。
- 截至 2026-11-23，`sprint-status.yaml` 中 US-07、US-08、US-09 均为 `done`，Epic 3 保持 `in-progress`。
