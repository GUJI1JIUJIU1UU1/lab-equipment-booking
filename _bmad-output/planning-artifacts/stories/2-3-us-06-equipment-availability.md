# US-06：维护状态与可用时段

作为管理员或普通用户，我希望切换维护状态并查看指定日期的时段，以便判断设备是否可预约。

## 追溯

- FR：FR-06
- Epic：E2 / Story 2.3
- NFR：NFR-01、NFR-03
- ADR：ADR-04、ADR-05

## 前置条件

- US-04已提供设备。
- C模块的共享预约表已可读取有效占用。
- 固定时钟可用于时区测试。

## 业务规则

- 指定上海日期返回24个槽位。
- 维护设备所有槽位为MAINTENANCE。
- PENDING未到期和APPROVED占用槽位。
- CANCELLED、REJECTED、EXPIRED不占用。
- 时段响应不包含预约人或用途。

## 验收标准

**Given** 管理员切换设备为MAINTENANCE\
**When** 普通用户查询时段\
**Then** 24槽均为MAINTENANCE且不能预约或批准。

**Given** 取消、驳回或过期释放时段\
**When** 查询指定日期时段\
**Then** 对应槽位及时显示为空闲或维护状态。
