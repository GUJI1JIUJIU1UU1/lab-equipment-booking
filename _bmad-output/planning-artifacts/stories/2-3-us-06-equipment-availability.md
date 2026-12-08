# US-06：维护状态与可用时段

作为管理员，我希望切换设备维护状态；作为登录用户，我希望查看指定日期的时段，以便判断设备是否可预约。普通用户不具有切换维护状态的权限。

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
**Then** 返回24个槽位，所有槽位状态均为MAINTENANCE。

**Given** 设备处于MAINTENANCE，且已有未开始的PENDING预约\
**When** 普通用户提交新预约，或管理员批准该PENDING预约\
**Then** 两种操作均返回HTTP 409、bizCode=EQUIPMENT_UNAVAILABLE，原预约状态不变。

**Given** 普通用户持有效令牌\
**When** 直接调用设备状态修改接口\
**Then** 返回HTTP 403，设备状态不变。

**Given** 一个未来槽位的预约已取消或驳回，且设备为AVAILABLE\
**When** 状态事务提交后重新查询该日期时段\
**Then** 该槽位状态为FREE。

**Given** PENDING已到预约开始时间\
**When** 查询该日期时段\
**Then** 在设备AVAILABLE且无其他有效预约的前提下，该槽位状态为PAST；已过开始时刻不可新预约，不把“释放占用”等同于“过去槽位可预约”。
