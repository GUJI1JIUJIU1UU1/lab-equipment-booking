# US-08：查询和取消本人预约

作为普通成员，我希望查询和取消本人预约，以便管理自己的设备使用计划。

## 追溯

- FR：FR-08
- Epic：E3 / Story 3.2
- NFR：NFR-01、NFR-02
- ADR：ADR-02、ADR-04、ADR-05、D-008

## 前置条件

- 用户已登录且令牌有效。
- US-07已创建预约或测试数据已准备。
- 定时过期和DTO投影规则可被Story验收引用。

## 业务规则

- 普通用户和管理员调用/mine都只查询本人预约。
- 普通用户不能查询或取消他人预约。
- 管理员查看他人详情遵循现有管理员详情权限。
- 未开始PENDING或APPROVED可取消。
- PENDING到达开始时间先持久化EXPIRED，事务提交后返回409。
- APPROVED到达开始时间保持APPROVED并返回STARTED_CONFLICT。
- 重复取消CANCELLED返回原结果。
- /mine和/detail对到期但尚未持久化的PENDING临时投影为EXPIRED，不修改实体或active_slot。

## 验收标准

**Given** 普通用户与管理员分别持有效令牌，库中存在其他账号的预约\
**When** 各自请求`/mine`\
**Then** 两者均只返回各自本人的预约，不能因管理员角色扩大为全部预约。

**Given** 普通用户尝试查询或取消他人预约\
**When** 请求执行\
**Then** 返回404且不泄露资源归属。

**Given** PENDING或APPROVED未开始且属于本人\
**When** 取消预约\
**Then** 状态变为CANCELLED并释放有效槽位。

**Given** 重复取消已为CANCELLED的本人预约\
**When** 再次取消\
**Then** 返回原预约结果且不改变取消时间。

**Given** 本人PENDING预约已到开始时间\
**When** 调用取消接口并完成锁内校验\
**Then** 数据库状态提交为EXPIRED，随后HTTP返回409。

**Given** 本人列表中有到期PENDING尚未被批量任务持久化\
**When** 查询`/mine`\
**Then** 响应状态为EXPIRED；本断言不要求单次列表请求把全部积压记录写回数据库，持久化由有界兜底和后台任务完成。

**Given** APPROVED到达开始时间且仍为APPROVED\
**When** 用户取消\
**Then** 状态保持APPROVED，取消接口返回409/STARTED_CONFLICT。
