# C 模块交接与验证

预约与审批模块对应史诗 E3：US-07～US-09（Story 3.1～3.3），涵盖预约提交与冲突控制、本人预约查询与取消、预约审批与驳回。三个故事及Epic 3当前均为 `done`。本文件汇总实施规格、最终验收与测试证据；各阶段验收文件和Decision Log（D-008～D-015）保留当时记录，当前进度见[sprint-status.yaml](../_bmad-output/implementation-artifacts/sprint-status.yaml)。

## 1. 交付范围与主要成果

| Story | 接口与实现 | 主要成果 |
| --- | --- | --- |
| US-07 提交预约 | `POST /lab/reservations`，仅普通用户 | 提交合法未来时段（上海当天至第 6 天、整点/半点、08:00～20:00）生成 PENDING；purpose 去空格非空、≤200 码点；设备不存在 404、维护 409/EQUIPMENT_UNAVAILABLE、时段已占用 409/SLOT_CONFLICT；slotEnd 由服务端按 slotStart +30 分钟生成 |
| US-08 查询与取消 | `GET /lab/reservations/mine`、`GET /lab/reservations/{id}`、`POST /lab/reservations/{id}/cancel` | 本人预约列表与详情只返回本人数据，管理员调用 `/mine` 仍限本人；普通用户访问他人/不存在预约 404；本人未开始 PENDING/APPROVED 可取消并释放有效槽位；重复取消 CANCELLED 幂等不重写 cancelledAt；PENDING 到开始时间持久化为 EXPIRED、APPROVED 到开始时间保持 APPROVED 且取消返回 409/STARTED_CONFLICT |
| US-09 审批与驳回 | `GET /lab/reservations/pending`、`PUT /lab/reservations/{id}/review`、`GET /lab/reservations`（第二轮） | 仅管理员；只 PENDING 可审批；批准要求设备 AVAILABLE；驳回原因 strip 后 1～200 码点；同动作重复 200 幂等、跨动作/终态 409、不重写 reviewed_by/reviewed_at/review_reason；第二轮新增管理员预约总览（五种状态筛选）、管理员导航调整、申请人查看本人 REJECTED 详情的 reviewReason |

实施与验收材料入口：

- Story：[US-07](../_bmad-output/planning-artifacts/stories/3-1-us-07-reservation-submit.md)、[US-08](../_bmad-output/planning-artifacts/stories/3-2-us-08-reservation-query-cancel.md)、[US-09](../_bmad-output/planning-artifacts/stories/3-3-us-09-reservation-review.md)
- 实施规格：[查询与取消](../_bmad-output/implementation-artifacts/spec-3-2-reservation-query-cancel.md)、[自动过期](../_bmad-output/implementation-artifacts/spec-3-2-reservation-expiration.md)、[取消处理](../_bmad-output/implementation-artifacts/spec-3-2-reservation-cancel.md)、[审批与驳回](../_bmad-output/implementation-artifacts/spec-3-2-reservation-review.md)。US-07 提交预约的实现与验证见 [US-07 最终验收](../_bmad-output/implementation-artifacts/acceptance/us07/final-acceptance.md)。
- 最终验收：[US-07](../_bmad-output/implementation-artifacts/acceptance/us07/final-acceptance.md)、[US-08](../_bmad-output/implementation-artifacts/acceptance/us08/final-acceptance.md)、[US-09](../_bmad-output/implementation-artifacts/acceptance/us09/final-acceptance.md)
- 代码：后端 [reservation 包](../backend/src/main/java/com/lab/share/auth/reservation)；测试 [ReservationIntegrationTest](../backend/src/test/java/com/lab/share/auth/reservation/ReservationIntegrationTest.java)、[ReservationReviewIntegrationTest](../backend/src/test/java/com/lab/share/auth/reservation/ReservationReviewIntegrationTest.java)、[ReservationAdminQueryIntegrationTest](../backend/src/test/java/com/lab/share/auth/reservation/ReservationAdminQueryIntegrationTest.java)

## 2. 预约冲突与并发控制、状态管理、事务及时区

- **有效占用与唯一约束**：预约写入共享表 `lab_reservation`（B 的 [V2 迁移](../backend/src/main/resources/db/migration/V2__equipment_and_reservation_occupation.sql)）。`active_slot` 为虚拟生成列，仅 PENDING/APPROVED 取 slot_start，`uk_reservation_active_slot (equipment_id, active_slot)` 唯一索引兜底同一设备同一时段不重复占用；取消、驳回、过期置为终态后槽位自动释放，不手动改 active_slot。
- **统一锁顺序**：提交、取消、过期、审批均在事务内先锁设备行（`lab_equipment ... FOR UPDATE`）再锁预约行，并按 `equipment_id ASC, reservation_id ASC` 排序，避免与 B 维护、D 使用登记形成环锁。提交路径见 `ReservationService.create`，取消/审批分别在 `ReservationCancellationTransactionService`、`ReservationReviewTransactionService` 内加锁后重新获取注入 Clock 的 UTC 时间再判定状态。
- **状态管理**：仅五种状态 PENDING/APPROVED/REJECTED/CANCELLED/EXPIRED。判定顺序统一为「锁设备 → 锁预约 → 锁后 Clock → 同动作幂等 → 非 PENDING/非可取消状态 → 到期 → 设备可用性 → 条件 UPDATE」。条件 UPDATE 带状态与 slotStart 双重 WHERE，并发下零行更新时重读最终状态，不覆盖他人结果。
- **过期机制（D-008）**：定时任务 `ReservationExpirationScheduler`（fixedDelay 60s、每批 100 条独立事务）负责全局持久化到期 PENDING → EXPIRED；`/mine`、`/detail`、`/pending`、`/all` 按作用域提供查询兜底，普通用户查询不触发全表更新。到开始时间后的 PENDING 在响应 DTO 对已到期未持久化记录临时投影 EXPIRED，但该投影不代表 active_slot 已释放。
- **死锁处理**：死锁（SQLState 40001 / MySQL 1213 / DeadlockLoser）在事务回滚后于事务外最多重新开启事务重试一次，第二次不再重试。H2 以 SQLState 40001 模拟死锁重试路径；真实 InnoDB 引擎级死锁的专项验证情况见第 5 节。
- **时区（D-012）**：所有 slot_start/slot_end 以 UTC 存储与返回。`ReservationRepository` 写入与读取统一使用 `Timestamp.from(instant)` + 显式 UTC `Calendar` 的 `setTimestamp/getTimestamp`。上海日期归属（08:00～20:00、当天至第 6 天、整点/半点）在 `ReservationService.validateSlot` 内按 Asia/Shanghai 解释，不修改底层 UTC 存储。连接参数 `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true` 在 TRAE 阶段（D-012 后续）确定，删除 `serverTimezone=UTC`。

## 3. A、B、D 模块依赖与接口交接

- **依赖 A（身份）**：复用 Bearer 认证、`CurrentUser.userId()/isAdmin()` 与 `@PreAuthorize`。归属一律以 `identity.userId()` 为准，不接受客户端传入的归属；普通用户写接口（提交/取消）`hasRole('USER')`，管理员接口（pending/all/review）`hasRole('ADMIN')`。匿名 401、管理员越权 403、他人或不存在 404。
- **依赖 B（设备）**：沿用 `lab_equipment` 与共享 `lab_reservation` 表及有效槽唯一键。提交/审批前锁设备行并重读设备状态，维护中（MAINTENANCE）设备拒绝提交与批准；B 的时段投影只读预约表，C 负责过期释放槽位。
- **向 D 交接（使用登记）**：D 的 US-10 开始使用以 C 的 APPROVED 预约为前置。C 保证：预约行含 reservationId/userId/equipmentId/slotStart/slotEnd/status；APPROVED 为唯一可开始使用的状态；设备行锁与预约行锁序与 D 的「设备行→预约行→使用记录」锁序一致。C 不写 `lab_usage`，D 不写 `lab_reservation`（D 只读预约行做开始/结束校验）。接口路径、字段与状态语义见[契约 02](contracts/02-接口与数据字典.md)。

## 4. C→D 接口交接与事后核对

C 模块开发期间，D 模块尚未完成实施。本阶段的交接内容是明确 D 消费的预约数据、开始使用的状态条件、身份归属规则及数据库访问边界；D 的使用登记实现和完整端到端联调不属于当时 C 模块的开发任务。

D 模块完成后，于 2026-12-10 依据当前源码、接口契约和既有测试材料进行了事后核对，未发现预约字段、状态语义、归属权限或锁顺序冲突。该核对属于静态源码与契约检查，不代表 C 开发阶段已完成真实端到端联调，也未在本轮重新运行测试。

- **数据与状态交接**：D 通过 `reservation_id` 读取 `lab_reservation` 中的 `user_id`、`equipment_id`、`status`、`slot_start` 和 `slot_end`。开始使用要求预约为 `APPROVED`，且满足 `slotStart ≤ now < slotEnd`、设备非维护；C 仅将 `PENDING` 审批为 `APPROVED`。
- **数据写入边界**：C 负责 `lab_reservation`，D 负责 `lab_usage`。C 不写使用记录，D 只读预约记录进行开始／结束校验，不回写预约状态。
- **锁顺序**：C 与 D 均遵循设备行 → 预约行的顺序；D 在此基础上再处理使用记录，与团队约定的设备行 → 预约行 → 使用记录顺序一致。
- **已有验证证据**：项目整合 H2 回归记录为后端 160 项通过、7 项可选 MySQL 测试跳过，包含 C、D 测试类；D 的 US-10 MySQL 专项 7/7 属于 D 的独立执行结果，不替代 C 的真实 MySQL 并发证据。
- **团队后续联调边界**：目前没有独立留存由 C 真实提交并审批预约、再由 D 完成开始／结束的端到端 HTTP 记录，也没有 C 审批／取消／过期与 D 开始／结束之间的真实 MySQL 交错竞争专项记录。上述事项属于 D 完成后的团队联调，不作为 C 开发阶段的已完成成果。

## 5. 测试结果与验收证据

- **US-07 后端 H2**：最终验收记录为 `ReservationIntegrationTest` 37 项通过（0 failures / 0 errors / 0 skipped，包含后续增加的 08:00～20:00 时段边界测试）。真实 MySQL 8.1.0 历史测试记录为 10 个独立连接并发提交、重复 20 轮，每轮 1 次成功、9 次冲突、1 条有效占用；原始终端输出未单独留存，历史命令与结果见本地 `chat.md` 及 [US-07 最终验收](../_bmad-output/implementation-artifacts/acceptance/us07/final-acceptance.md)。
- **US-08 验收**：阶段性 H2 后端测试 35 项、前端测试 23 项通过；开发库浏览器 B1～B6 已验证，MySQL DB5 结构核验通过。DB1～DB4 未在隔离验收库执行，B7 权限边界没有单独留存真实 UI 证据，详见 [US-08 最终验收](../_bmad-output/implementation-artifacts/acceptance/us08/final-acceptance.md)。
- **US-09 最终整合回归**：后端共 93 项通过，其中预约相关测试 77 项（`ReservationIntegrationTest` 35 项、`ReservationReviewIntegrationTest` 30 项、`ReservationAdminQueryIntegrationTest` 12 项）；其余 16 项为 A、B 回归。前端共 44 项通过，其中预约相关页面测试 35 项（15 + 10 + 10），其余 9 项为时间工具及设备页面测试。`vue-tsc -b` 与 `npm run build` 通过。上述数量按各阶段验收报告分别记录，不将整合回归全部归为 C 模块独立测试，详见 [US-09 最终验收](../_bmad-output/implementation-artifacts/acceptance/us09/final-acceptance.md)。
- **真实 HTTP 与浏览器**：US-07 真实 HTTP 主流程、权限、维护、重复冲突和时段边界通过；US-08 浏览器 B1～B6 通过；US-09 浏览器 B1～B6 通过，B7 由后端自动化 404 防泄露测试覆盖，并非单独的浏览器 UI 留证。

**验证范围说明：**预约冲突与并发控制机制已实现，应用层并发测试及 US-07 真实 MySQL 10×20 并发提交测试已有通过记录。2026-12-12另完成[真实MySQL NFR-01专项](../evidence/nfr/README.md)：10独立连接×20轮、10HTTP客户端×20轮、60轮审批／取消／过期竞争、终态和锁后边界检查均通过，原始输出已留存。真实InnoDB引擎级死锁注入仍未执行；C→D 端到端联调情况见第 4 节，其他保留事项详见各 Story 最终验收报告。

## 6. 复现入口

按[根 README](../README.md) 与 [B 模块交接](B-module-handoff.md) 准备 MySQL 8、连接、JWT 密钥与管理员账号。后端 H2 回归与前端测试命令见根 README 第 4 节；C 的真实 MySQL 定向测试用独立空库、通过 `SPRING_DATASOURCE_URL` 等环境变量覆盖数据源后执行 `ReservationIntegrationTest`，会执行 Flyway 并创建合成数据，不复用历史预约。

AI 工具、模型与关键会话摘录见 [C 模块 AI 会话记录](../evidence/C-module-ai-session-record.md)。
