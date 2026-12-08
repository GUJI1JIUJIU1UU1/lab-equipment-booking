---
title: 'US-08 第二阶段：预约过期持久化与定时任务'
type: 'feature'
created: '2026-11-22'
status: 'done'
route: 'oneshot'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** 第一阶段只能在响应中把到期 PENDING 投影为 EXPIRED，数据库仍保留 PENDING 和有效槽位；需要让查询兜底与定时任务真正、并发安全地持久化过期状态并自动释放 active_slot。

**Approach:** 新增外层 ReservationExpirationService 和独立事务执行 Bean，由 ReservationExpirationScheduler 以 fixedDelay 60 秒、每批最多 100 条触发。所有批次按设备行、预约行顺序加锁，锁后重新读取 Clock、状态和时间，再以 PENDING 且 slot_start <= now 的条件 UPDATE；死锁在原事务回滚后最多重试一次。/mine 与详情先执行各自作用域的过期兜底，再读取响应，保留 DTO 投影处理批次外记录。仅修改 C 模块及测试，不开发取消、前端或 US-09，不修改其他模块、契约、数据库结构，不执行真实 MySQL 写操作。

</frozen-after-approval>

## Implementation Notes

- ReservationRepository 增加全局/本人到期候选查询（最多100条）、预约行锁和带状态及时间条件的 EXPIRED 更新；ReservationRow 增加内部 equipmentId，响应 DTO 不变。
- ReservationExpirationTransactionService 是独立 @Transactional Bean：设备行按 equipmentId 升序、预约行按 equipmentId/reservationId 升序锁定，锁后重新读取 Clock 和状态；条件更新未命中时重新读取最终状态。
- ReservationExpirationService 不启用事务，候选查询后调用独立事务 Bean；仅对死锁特征异常在事务回滚后最多重试一次。
- ReservationExpirationScheduler 使用 fixedDelay=60_000、initialDelay=60_000；第二轮失败记录告警并等待下一轮。既有 @EnableScheduling 已足够，未修改 A 模块配置。
- /mine 与详情在 ReservationService 中先调用独立过期服务，再查询数据库；普通用户详情仍先校验归属，DTO 投影保留用于批次外或竞争场景。
- 审查补强：增加101条记录的两轮批处理测试；死锁测试在首个事务内真实写入后抛出死锁并验证回滚；并发审批测试增加过期设备锁尝试闩锁；补充条件更新未命中重读和多设备/多预约稳定锁顺序测试。
- `mvn -Dtest=ReservationIntegrationTest test`：19 个测试通过，0 失败、0 错误、0 跳过，包含 US-07 和第一阶段回归。测试仅使用固定 Clock 与内存 H2；既有 V1/V2 迁移由测试上下文应用到内存库，未操作真实 MySQL。

## Review Triage Log

- `false` — `/mine` 对第101条起到期记录可能只做 DTO 投影：每批最多100条是本轮明确约束，未入批记录仍准确显示 EXPIRED，并由后续查询或调度批次持久化，不属于状态错误。
- `false` — 候选查询与响应映射之间跨过开始时间可能留下一条数据库 PENDING：该记录同样由既有 DTO 投影保证响应状态正确，并有后续批次兜底；有界批处理不要求一次调用清空全部到期记录。
- `medium`（已修复）— 原测试未证明单批100条上限：新增 `schedulerProcessesAtMostOneHundredReservationsPerBatch`，以101条记录验证首轮100条、次轮剩余1条及 active_slot 释放。
- `medium`（已修复）— 原死锁测试未证明首次事务真实回滚：改为在首次事务内修改 purpose 后抛出 SQLState 40001/错误码1213，再验证事务 Bean 调用两次、最终 EXPIRED 且 purpose 恢复原值。
- `medium`（已修复）— 原并发审批测试可能退化为顺序执行：增加过期线程设备锁尝试闩锁，使审批在过期加锁期间提交，最终保持 APPROVED、过期更新数为0且 active_slot 不释放。
- `medium`（已修复）— 条件 UPDATE 返回0后的重读缺少覆盖：新增 `zeroConditionalUpdateRereadsFinalState`，验证调用 `findExpirationById` 且不覆盖原状态。
- `medium`（已修复）— 多设备锁顺序缺少覆盖：新增 `expirationLocksMultipleDevicesAndReservationsInStableOrder`，使用乱序候选和 Mockito InOrder 验证设备升序及预约 equipmentId/reservationId 升序。
- `false` — 固定 Clock 无法区分锁前锁后时间值：固定 Clock 是用户明确要求；实现代码中 `clock.instant()` 位于全部设备锁和预约锁之后，锁后状态与时间重检顺序可直接由代码和锁顺序测试确认，无需引入可变时钟。
