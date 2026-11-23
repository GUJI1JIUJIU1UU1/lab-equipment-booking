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

**Given** 普通用户查询/mine或详情\
**When** 查询本人预约\
**Then** 只返回本人数据且管理员/mine仍只本人范围。

**Given** 普通用户尝试查询或取消他人预约\
**When** 请求执行\
**Then** 返回404且不泄露资源归属。

**Given** PENDING或APPROVED未开始且属于本人\
**When** 取消预约\
**Then** 状态变为CANCELLED并释放有效槽位。

**Given** 重复取消已为CANCELLED的本人预约\
**When** 再次取消\
**Then** 返回原预约结果且不改变取消时间。

**Given** PENDING到达开始时间且仍为PENDING\
**When** 查询、详情或取消触发锁内校验\
**Then** 数据库持久化为EXPIRED；取消提交后返回409。

**Given** APPROVED到达开始时间且仍为APPROVED\
**When** 用户取消\
**Then** 状态保持APPROVED，取消接口返回409/STARTED_CONFLICT。
