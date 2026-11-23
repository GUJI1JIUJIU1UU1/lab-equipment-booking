---
title: 'US-08 第三阶段：取消预约与并发控制'
type: 'feature'
created: '2026-11-22'
status: 'done'
route: 'oneshot'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 当前预约仅支持创建、查询和自动过期，普通用户不能取消本人预约；需要新增后端 `POST /lab/reservations/{reservationId}/cancel`，在不改变共享契约和数据库结构的前提下完成安全的状态转换与槽位释放。

**Approach:** 复用 Controller、Service、Repository、DTO 和过期服务，新增一个独立取消事务 Bean。未来 PENDING/APPROVED 条件更新为 CANCELLED 并写 cancelled_at 后返回200；到期 PENDING 在同一事务持久化 EXPIRED、正常提交后由外层返回409；到期 APPROVED 不变并返回409/STARTED_CONFLICT；CANCELLED 幂等且不重复写 cancelled_at；REJECTED/EXPIRED 返回409。普通用户仅可取消本人预约，他人及不存在均404，管理员由接口权限返回403，身份只取服务端。

事务内仅先无锁读取设备定位信息，随后严格按设备行锁、预约行锁、锁后重读 Clock、重检 userId/状态/slotStart、含预约 ID/原状态/时间条件的 UPDATE、提交的顺序执行；更新为0行时重读最终状态且不覆盖其他事务。外层非事务方法仅在原事务回滚后对死锁最多重试一次。active_slot 仅由生成列释放。使用固定 Clock 与 H2 覆盖功能、权限、状态、并发、重新预约、死锁和旧测试回归；不开发前端/US-09，不修改 A/B/D、OpenAPI、数据库/Flyway/共享契约，不执行真实 MySQL 写或 Git 写操作。

</frozen-after-approval>

## Implementation Notes

- `ReservationController` 新增 USER 专用取消端点，身份仅取 CurrentUser；取消路径 ID 使用 @Positive，0/负数返回400。
- `ReservationService.cancel` 不启用事务：每次尝试先在事务外无锁定位设备，再调用独立 `ReservationCancellationTransactionService`；DataAccessException 死锁在原代理事务回滚后最多重试一次。事务返回结果后，外层才抛出409，确保到期 PENDING 的 EXPIRED 已提交。
- 取消事务严格按设备行锁、预约行锁、锁后 Clock、userId/状态/时间重检、条件 UPDATE 执行；0行时重读最终状态。成功取消写入 cancelled_at，CANCELLED 幂等不重复更新；active_slot 未直接修改。
- `ReservationRepository` 新增 CancellationRow、取消锁读/重读及含 reservation_id、原状态、slot_start>now 的条件 UPDATE；到期 PENDING 复用 expirePending。
- PENDING 到期返回普通409，不占用专属于 APPROVED 的 STARTED_CONFLICT；REJECTED/EXPIRED 同样只返回409，不新增共享业务码。响应继续使用既有 Reservation DTO。
- `ReservationIntegrationTest` 新增16项取消测试，覆盖功能、权限、匿名/停用账号、非法ID、状态、幂等、锁顺序、0行重读、并发、重新预约和死锁回滚/停止重试；既有19项作为回归。
- 初审33项中31项通过，两项 cancelled_at 断言因测试默认时区读取偏移而失败；改用 UTC Calendar 后通过。审查修正业务码、非法ID和认证覆盖后，最终 `mvn -Dtest=ReservationIntegrationTest test` 为35项通过、0失败、0错误、0跳过。
- 全程仅使用固定 Clock 和内存 H2；未操作真实 MySQL，未修改前端、A/B/D、OpenAPI、数据库结构/Flyway或共享契约，未执行 Git 写操作。真实 MySQL 锁、生成列、时区和死锁行为留待人工环境验证。
- 盲审发现的既有 US-07、前端交互和回滚脚本问题已记录在 deferred-work.md，本阶段未扩展修复。

## Review Triage Log

- `defer` — 创建预约缺少08:00–20:00校验：PRD与现有 validateSlot 证实该既有 US-07 问题存在；不是取消变更引入，已记录后续事项。
- `medium`（已修复）— 取消路径非正ID缺少契约校验：仅在本轮取消端点添加 @Validated/@Positive 和400测试；既有详情端点未扩展修改。
- `defer` — 设备/日期切换未重置预约表单：前端第61行证实；本轮明确禁止前端开发，已记录。
- `defer` — 前后端用途字符计数不一致：前端 UTF-16 length 与后端 codePointCount 证实差异；留待前端阶段，已记录。
- `low`（拒绝）— 成功提示包含完整日期而交接示例只要时间：属于既有前端文案且本阶段禁止前端修改，不影响取消后端。
- `defer` — 时段网格无选中视觉/aria-pressed：组件 props 与模板证实；留待前端阶段，已记录。
- `false` — 缺少 US-08 查询/取消前端：第四阶段被用户明确推迟，并非第三阶段缺失或缺陷。
- `defer` — EquipmentDetailView 交互测试不足：现有测试确未覆盖所述交互；本轮不开发前端测试，已记录。
- `false` — 没有真实 MySQL 验证记录：用户禁止真实 MySQL 写并要求在最终报告单列未验证项；H2通过不宣称替代 MySQL 验收。
- `medium`（已修复）— PENDING 到期误用 STARTED_CONFLICT：PRD明确该码专属 APPROVED；新增 EXPIRED_CONFLICT 内部结果并返回普通409，APPROVED仍返回 STARTED_CONFLICT。
- `low`（拒绝）— Story 中 DTO 投影与查询持久化措辞易混淆：第二阶段规格已区分入批持久化和批次外投影；本轮不修改共享 Story。
- `low`（已修复）— 本规格实施记录为空：已补全事务设计、测试、审查和 MySQL 待验证项，状态置为 done。
- `low`（拒绝）— US-07/架构状态文档滞后：属于既有项目管理文档；US-08整体仍有第四阶段，sprint-status 继续保持 in-progress。
- `low`（拒绝）— PRD 的 US-08 依赖写法疑有误：共享 PRD 受保护且不影响本阶段运行，不在取消实现中修改。
- `defer` — 时区回滚脚本无唯一键冲突预检：脚本确为直接 UPDATE；与取消无关且数据库改动受禁，已记录。
- `medium`（已修复）— 取消匿名/停用账号安全覆盖不足：新增匿名及停用账号401测试并验证预约不变；TokenService 本身检查停用状态，不存在认证绕过。
