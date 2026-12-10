# C 模块 AI 会话关键摘录

本文件整理预约与审批模块（US-07～US-09）开发过程中的代表性 AI 交互，依据 GitHub Copilot 与 TRAE 的原始会话记录摘录，涵盖 BMAD 需求与架构规划、技术方案讨论、开发问题分析、人工评审及方案调整等内容。

**工具与模型**

- **GitHub Copilot：MAI Code 2 Flash。** 主要用于 BMAD 规划、架构设计、US-07 早期开发及时间异常诊断。
- **TRAE：DeepSeek-V4.1-Flash。** 主要用于 US-07 后续修复、历史数据保护、US-08 和 US-09 的开发与验收。

**摘录与追溯说明**

本文件以关键对话原文节选为主，对较长交互作必要压缩，并保留相关人工反馈及处理结果。正式技术决策关联 [decision-log.md](../decision-log.md) 中的对应编号，不重复抄写决策日志。完整原始会话导出作为过程资料另行留存，不纳入项目版本库；本文件不是平台完整会话导出。原始记录未提供可核实的平台会话 ID 和全部精确消息时间，因此按工作主题归类，不补录无法确认的元数据。

---

## 一、BMAD 规划与架构设计

### 1. PENDING 预约自动过期机制方案比较（chat.md，关联 D-008）

**用户（节选）：**
> 现在需要为系统设计 PENDING 预约自动过期机制。当预约到达开始时间时，如果仍处于 PENDING 状态，必须自动转为 EXPIRED。请重点比较：1. 后台定时任务主动扫描；2. 查询时检查并更新；3. 定时任务与查询时检查相结合。分析事务边界、锁策略和重复更新，说明如何防止已经过期的预约被管理员审批通过。只分析设计，不新增数据库表，不修改现有团队契约。

**Copilot（节选）：** 比较了三类方案后给出推荐——
> 定时任务不是硬实时机制……多实例重复执行是安全的，第一次更新成功后第二次无法再匹配 PENDING，重复更新为零行。结合方案 A 与 B 的优点，推荐「定时任务 + 查询时检查」：定时任务负责全局持久化，查询/写操作按作用域兜底，依靠行锁和条件 UPDATE 保证幂等。

随后用户追问锁顺序：

**用户（节选）：**
> 我认可你推荐的方案 C……请重新设计批量过期流程，确保先锁定设备行，再锁定预约行；多个设备和预约加锁时使用稳定统一的排序；与预约提交、取消、审批、设备维护的事务锁顺序兼容；不要为了简化实现而破坏 ADR-05。是否确实需要 MySQL GET_LOCK()？

**Copilot（节选）：**
> 所有设备按 `equipment_id ASC` 排序，同设备预约按 `reservation_id ASC` 排序；先锁全部设备行，再锁全部预约行；不允许预约提交、取消、审批或批量过期绕过设备行锁直接锁预约。不手动更新 active_slot，状态更新后生成列自动变为 NULL；每批独立事务；不引入 MySQL GET_LOCK()。

最终采用 fixedDelay=60s、每批 100 条独立事务（D-008）。该参数在决策形成时尚未经过实际运行测试。

### 2. US-07 时间转换问题的只读诊断（chat.md，关联 D-012）

**用户（节选）：**
> 前端选择上海时间 18:00～18:30，POST Payload 为 `2026-11-22T10:00:00Z`（正确）；但 MySQL 中 reservation_id=82 的 slot_start 存为 `2026-11-21 18:00:00`，相差约 16 小时。请只针对预约提交时间链路只读诊断，找出具体文件、代码行和调用链，给出最小修复方案，区分已证实根因和待验证假设。

**Copilot（节选）：**
> 已证实：10:00Z 在 DTO 和 Service 中仍是正确 Instant，错误发生在 Repository 与 JDBC 绑定环节。根因是时区语义未在 JDBC 边界明确固定——`Timestamp.valueOf(LocalDateTime)` 把 UTC 转换结果固化为没有时区的本地壁钟值，`PreparedStatement.setTimestamp` 没有传 UTC Calendar。精确的 16 小时偏移不能只靠静态代码完全证明，需要在服务器 JVM 时区和 MySQL 会话时区完全固定后复现。最小修复：在 Repository 统一 `Timestamp.from(instant)` + 显式 UTC Calendar。

### 3. 人工限定修复范围，避免以配置调整掩盖 JDBC 绑定问题（chat.md，关联 D-012）

**用户（节选）：**
> 现已确认主要风险位于 ReservationRepository 的 Instant 到 MySQL TIMESTAMP 绑定环节。只修改 C 模块预约时间的 JDBC 绑定代码，不修改 A、B、D 模块业务逻辑；将 `Timestamp.valueOf(LocalDateTime)` 改为 `Timestamp.from(instant)`；所有 setTimestamp/getTimestamp 显式使用 UTC Calendar；保留现有锁顺序、条件 UPDATE 和 active_slot 唯一约束；不得盲目修改 application.yml 或 DB_URL。测试时使用新预约，不复用或修改 79～82 号历史记录。

**Copilot（修复后汇报，节选）：**
> 本轮仅修改 ReservationRepository.java。新合成预约 reservationId=106，输入 UTC `2026-11-22T10:00:00Z`，默认查询到 slot_start=10:00:00、slot_end=10:30:00、active_slot 一致；重复提交 409/SLOT_CONFLICT；合成数据已清理，未碰 79～82。仍待确认：是否在 DB_URL 增加 connectionTimeZone/forceConnectionTimeZoneToSession；锁等待期间 slotStart 跨越开始时刻的专门测试仍未执行。

---

## 二、US-07 开发中的重要问题

### 4. 前端模板根节点与类型声明修复（chat.md）

**用户（节选）：**
> VS Code 有 3 条 Problems：AvailabilitySlots.vue 与 EquipmentDetailView.vue 的 vue/no-multiple-template-root，以及 Vetur 无法识别 AvailabilitySlots.vue 模块。请针对性修复：用外层根元素包裹、优先解决语言服务配置冲突，不要为了消除提示随意修改业务代码；只允许修改这两个 Vue 文件及确有必要的类型声明。

**Copilot（节选）：**
> 项目是 Vue 3.5.12 + vue-tsc，缺少 `*.vue` 类型声明。用一个外层根元素包裹两个模板内容，新增 env.d.ts 的 `declare module "*.vue"`。前端测试 8 项通过、`npm run build` 与 `vue-tsc -b` 通过。

### 5. JDBC 时区配置方案 C 的确认（TRAE.md，D-012 后续）

**用户（节选）：**
> JDBC 时区探针测试已经完成，我确认采用方案 C：`connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true`，删除原来的 `serverTimezone=UTC`，不采用 Asia/Shanghai 方案。禁止修改 B 同学负责的 Equipment 模块。

### 6. 历史数据保护（TRAE.md，关联 D-013）

**用户（节选）：**
> 我已经人工确认四条预约的真实业务时间：reservation_id=81 为 11:30–12:00、82 为 10:00–10:30、107 为 14:00–14:30、108 为 17:00–17:30（上海时间）。本轮只进行备份前检查，不执行备份，不执行迁移；如果任何前置条件不满足，立即停止，不要修改迁移 SQL，也不要放宽 guard。79、80 保持原始时间。

**TRAE（节选）：**
> 仍建议在 11-22 10:00 前完成迁移，否则 reservation_id=82 的 10:00 槽位会因“PENDING 且已开始”而不再计入 OCCUPIED，影响 B 模块的完整验收。

**用户后续限制（节选）：**
> 只批准备份，不批准数据库迁移。

随后用户要求先核对记录、校验迁移脚本哈希并完成备份准备；未经进一步批准不得执行迁移。根据 D-013，79～82 号均按受保护记录处理，107、108 号须经备份、核验和人工批准后才能决定是否校正；脚本存在不代表迁移已获批准或已执行。

---

## 三、US-08 开发与验收

### 7. US-08 验收策略从完整 M1–M12 降级为三层（TRAE.md，关联 D-014）

**用户（节选）：**
> 我们重新确定 US-08 的最终验收策略。不再将完整的 M1-M12 全部作为真实 MySQL 验收任务。以现有 H2 自动化为主（后端 35 项、前端 23 项）；真实 MySQL 只保留 H2 无法可靠模拟的关键特性：active_slot 生成列与唯一索引、取消后重订同时段、Connector/J UTC 读写、InnoDB 行锁与真实死锁回滚、五种状态 CHECK 约束；人工验收验证真实业务流程。没有必要在 MySQL 中重复运行已经由 H2 充分覆盖的业务测试。

**TRAE（节选）：**
> 按新策略把验收包收敛为三层：H2 自动化为主、MySQL 仅保留 5 项专项、浏览器人工验收。删除重复的 M3/M4/M6–M10 与 101 条批量数据脚本，只保留最小合成数据。

AI 随后将原 12 项测试重新分类为 H2 自动化、MySQL 专项和浏览器人工验收三层，并将重复业务测试及大批量合成数据方案降级为参考、不执行。最终结论以 H2 自动化、开发库浏览器 B1～B6 和 DB5 结构核验为通过依据，DB1～DB4 如实声明未在隔离验收库执行（D-014）。

---

## 四、US-09 开发与验收

### 8. 重复审批幂等与审批后取消语义（TRAE.md，关联 D-011）

**用户（节选）：**
> 确认采用以下两项业务决策。决策一（重复审批幂等）：APPROVED+APPROVE 返回 200 幂等、REJECTED+REJECT 返回 200 幂等；APPROVED+REJECT、REJECTED+APPROVE、CANCELLED、EXPIRED 返回 409；同动作重复审批不得重写 reviewed_by、reviewed_at、review_reason。PRD L226 的笼统表述与上述规则冲突，记录这一决策及待修订事项，暂不擅自修改 PRD 或 OpenAPI。决策二：管理员批准先提交，用户随后可在开始前正常取消 APPROVED 预约；用户取消先提交，管理员随后审批返回 409；双方使用设备行锁→预约行锁统一顺序。

这修正了 AI 前一版「两个管理员同时审批后者一律 409」和「审批与用户取消并发一律冲突」的结论（D-011）。

### 9. 否决新建 US-13、直接扩展 US-09（TRAE.md，关联 D-015）

**用户（节选）：**
> 我重新考虑了之前的方案，决定不新增 US-13。请直接扩展现有 US-09「预约审批」Story，将本次浏览器验收发现的三个问题（管理员查看全部预约、管理员导航调整、申请人查看驳回原因）纳入 US-09 的补充需求。US-09 从 done 重新调整为 in-progress，保留原有开发成果、测试和验收记录，不覆盖历史记录。不新增数据库字段，复用 review_reason。

**TRAE（节选）：**
> 建议作为新的独立 Story（Epic 3 / Story 3.4 / US-13「预约管理与驳回原因可见」），不纳入 US-09。

AI 提议新建独立 US-13，用户否决该拆分并要求扩展原 US-09；新增 `GET /lab/reservations` 管理员总览、五种状态筛选、管理员导航调整，以及仅 REJECTED 向本人／管理员返回 `reviewReason`（D-015）。最终 US-09 经两轮开发与验收后标记 `done`；浏览器 B1～B6 通过，B7 由后端自动化 404 防泄露测试覆盖。

---

## 五、关键技术决策与测试验证小结

- 过期机制采用定时任务 + 查询兜底（D-008）；重复审批幂等（D-011）；JDBC UTC 绑定链路级修复、否决表层补偿（D-012）；历史数据先核查后处理、79～82 号保留（D-013）；验收分层、MySQL 仅 5 项专项（D-014）；扩展 US-09 而非新建 US-13（D-015）。
- 测试验证按阶段记录：US-07 `ReservationIntegrationTest` 37 项通过，真实 MySQL 10 并发×20 轮历史执行通过（原始终端输出未单独留存，见本地 `chat.md`）；US-08 阶段 H2 后端 35 项、前端 23 项通过；US-09 最终整合回归后端 93 项（其中 C 预约相关 77 项）、前端 44 项（其中 C 预约页面相关 35 项）通过。US-08 浏览器 B1～B6、US-09 浏览器 B1～B6 通过，US-09 B7 由后端自动化 404 防泄露测试覆盖。
- 真实 InnoDB 引擎级死锁、Epic 级 NFR-01 真实 MySQL 高并发及部分锁等待竞争专项未执行，具体验证范围见 [C 模块交接](../docs/C-module-handoff.md) 第 5 节及各 Story 最终验收报告。
