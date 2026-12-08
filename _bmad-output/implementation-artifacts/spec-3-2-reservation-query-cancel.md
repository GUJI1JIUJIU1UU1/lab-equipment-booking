---
title: 'US-08 第一阶段：我的预约列表与详情'
type: 'feature'
created: '2026-11-22'
status: 'done'
route: 'oneshot'
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** C 模块目前只能创建预约，用户无法查询本人预约列表或详情；需要补齐归属隔离、管理员详情权限和到期 PENDING 的响应状态投影，同时保持现有七字段契约。

**Approach:** 复用现有 ReservationController、ReservationService、ReservationRepository 和 ReservationDtos，新增 `/mine` 与 `/{reservationId}` 只读端点及真实数据库时间读取；`/mine` 对管理员也仅本人，按 `slotStart DESC, reservationId DESC` 排序。普通用户访问他人详情返回 404，管理员可查看他人详情；到期 PENDING 仅在 DTO 中显示 EXPIRED，不写数据库或 active_slot。使用固定 Clock、MockMvc 和 H2 增加定向测试，不实现取消、持久化过期、定时任务、前端或 US-09，不修改其他模块、契约、数据库结构及现有保留数据。

</frozen-after-approval>

## Implementation Notes

- 在现有 ReservationController、ReservationService、ReservationRepository 中实现列表与详情；ReservationDtos 未改动，响应保持七字段。
- Repository 使用数据库真实 slot_start、slot_end 和 UTC Calendar 读取 Instant；US-07 创建后的响应也复用该读取路径。
- `/mine` 仅按 CurrentUser 的 userId 查询并按 slotStart、reservationId 倒序；普通用户他人详情与不存在详情使用相同 404，管理员可查看他人详情。
- 到期 PENDING 仅在 DTO 映射时投影 EXPIRED，不执行状态或 active_slot 更新。
- 初审后补充七字段严格断言、空列表、管理员不存在详情、PENDING 过去/边界时间、APPROVED/CANCELLED 状态保持和 active_slot 完整值不变检查。
- 最终 `mvn -Dtest=ReservationIntegrationTest test`：11 个测试通过，0 失败、0 错误、0 跳过，包含既有 US-07 回归。
- 本规格仅覆盖第一阶段；完整 US-08 仍有取消、持久化过期和定时任务等后续范围，因此 sprint-status 保持 in-progress。

## Review Triage Log

- low：响应字段集合缺少严格断言；已在用户列表全部元素、本人详情和管理员详情补七字段长度断言。
- low：PENDING 仅有开始时间相等样本；已增加早于固定 Clock 的样本，并分别验证列表和详情投影。
- low：非 PENDING 到期状态缺少回归；已增加到期的 APPROVED、CANCELLED，验证响应及数据库状态不被投影覆盖。
- low：active_slot 仅检查非空不够精确；已改为查询前后完整 Timestamp 值相等且非空。
- false：关于测试环境为 UTC 的前提不成立；测试日志明确为 +08:00，生产读取显式使用 UTC Calendar。H2 仍不替代后续真实 MySQL 时区验收。
- low：空列表语义缺少测试；已验证普通用户和管理员均返回业务码 200 与空数组。
- low：管理员不存在详情缺少测试；已补充 404 与“预约不存在”断言。
