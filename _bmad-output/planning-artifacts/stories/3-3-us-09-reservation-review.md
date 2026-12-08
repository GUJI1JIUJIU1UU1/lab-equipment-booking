# US-09：审批和驳回预约

作为管理员，我希望审批或驳回未开始的PENDING预约，以便确定预约是否生效。

## 追溯

- FR：FR-09、FR-08（驳回原因可见）
- Epic：E3 / Story 3.3
- NFR：NFR-01、NFR-02
- ADR：ADR-04、ADR-05、D-008

> 2026-11-22 浏览器人工验收反馈：US-09 在保留原有审批与驳回成果的基础上，补充「管理员预约总览」「管理员导航调整」「申请人查看驳回原因」三项需求。原验收记录与测试证据保留，不覆盖历史。补充需求完成后需重新验收。

## 前置条件

- 管理员已登录且令牌有效。
- US-07已创建待审批预约。
- 设备行、预约行和固定时钟可用于状态与并发测试。

## 业务规则

- 普通用户不能审批或驳回。
- 只允许未开始的PENDING。
- 到期PENDING先持久化EXPIRED，事务提交后返回409。
- APPROVE要求设备AVAILABLE。
- REJECT必须提供非空且不超过200字符的原因。
- 驳回不要求设备处于AVAILABLE。
- 重复审批和已取消、已驳回、已过期预约不能覆盖已有状态。

## 验收标准

**Given** 管理员对未开始PENDING执行APPROVE且设备AVAILABLE\
**When** 审批提交\
**Then** 状态变为APPROVED并保留有效槽位。

**Given** 管理员对未开始PENDING执行REJECT且原因有效\
**When** 驳回提交\
**Then** 状态变为REJECTED并释放槽位。

**Given** 管理员执行APPROVE且设备MAINTENANCE\
**When** 审批提交\
**Then** 返回409/EQUIPMENT_UNAVAILABLE且状态不变。

**Given** 驳回原因为空或超过200字符\
**When** 提交驳回\
**Then** 返回400且状态不变。

**Given** 普通用户直接调用审批接口\
**When** 请求执行\
**Then** 返回403。

**Given** PENDING到达或超过开始时间\
**When** 管理员对该预约执行审批并完成锁内校验\
**Then** PENDING持久化为EXPIRED，HTTP返回409，不能批准。

**Given** 待审批范围存在到期PENDING\
**When** 查询待审批列表\
**Then** 响应不包含到期PENDING；未被本批持久化的积压记录由后台任务继续处理。

**Given** 定时过期、取消和审批同时竞争同一PENDING预约\
**When** 三个操作并发完成\
**Then** 操作均在开始前完成时，终态只能为APPROVED或CANCELLED；锁内校验时仍为PENDING且已到开始时间则成为EXPIRED；已经批准或取消的结果不能被过期任务覆盖。

**Given** 预约已为APPROVED或REJECTED\
**When** 分别重复原APPROVE或REJECT动作\
**Then** 返回HTTP 200及原预约，审批人、审批时间和首次驳回原因不变。

**Given** 预约已为APPROVED或REJECTED\
**When** 改为执行相反审批动作\
**Then** 返回HTTP 409且状态不变。CANCELLED和EXPIRED预约的任何审批也返回409。

## 补充需求（2026-11-22 浏览器人工验收反馈）

### 补充一：管理员预约总览

- 管理员可查询全部预约，默认包含五种状态。
- 支持按 `PENDING`、`APPROVED`、`REJECTED`、`CANCELLED`、`EXPIRED` 单一状态筛选。
- 展示设备名称、申请人、预约时间、用途和预约状态。
- 仅 `PENDING` 显示批准与驳回操作；其他状态只读。
- 原有待审批列表接口保留，语义不变。

### 补充二：管理员导航调整

- 普通用户保留「我的预约」入口。
- 管理员侧边栏将「我的预约」替换为「预约管理」。
- 原待审批预约页面功能整合进预约管理。
- 原 `/reservations` 与 `/reservations/pending` 路由保留，确保兼容性。

### 补充三：申请人查看驳回原因

- `REJECTED` 预约详情展示 `reviewReason`。
- 普通用户只能查看本人预约的驳回原因；他人预约详情返回 404。
- 管理员可查看全部 `REJECTED` 预约的驳回原因。
- `PENDING`、`APPROVED`、`CANCELLED`、`EXPIRED` 不展示该字段。
- 不新增数据库字段，复用既有 `review_reason`；不暴露 `reviewed_by`、`reviewed_at`。

### 补充验收标准

**Given** 管理员已登录\
**When** 打开预约管理并保持默认筛选\
**Then** 不按状态排除预约，每行含设备名称、申请人、预约起止时间、用途和状态；合成数据含五种状态时五种均可见。

**Given** 管理员选择某一状态筛选\
**When** 查询执行\
**Then** 只返回该状态的预约。

**Given** 管理员查看 `APPROVED`、`REJECTED`、`CANCELLED` 或 `EXPIRED` 预约\
**When** 打开列表\
**Then** 不显示批准或驳回操作，只能查看。

**Given** 普通用户已登录\
**When** 查看侧边栏与访问管理员总览接口\
**Then** 侧边栏只有「我的预约」，调用管理员总览接口返回 403。

**Given** 管理员已登录\
**When** 查看侧边栏\
**Then** 显示「预约管理」而非「我的预约」，且原待审批功能可在预约管理中完成。

**Given** 本人 `REJECTED` 预约\
**When** 普通用户打开预约详情\
**Then** 展示驳回原因。

**Given** 本人 `PENDING`、`APPROVED`、`CANCELLED` 或 `EXPIRED` 预约\
**When** 普通用户打开预约详情\
**Then** 不展示驳回原因字段。

**Given** 他人 `REJECTED` 预约\
**When** 普通用户请求其详情\
**Then** 返回 404，不泄露驳回原因。

**Given** 管理员查看任意 `REJECTED` 预约\
**When** 打开详情或总览\
**Then** 可看到驳回原因。

**Given** 原有审批、取消、过期与并发场景\
**When** 补充功能上线后执行回归\
**Then** 原 81 项后端测试与 33 项前端测试全部继续通过。
