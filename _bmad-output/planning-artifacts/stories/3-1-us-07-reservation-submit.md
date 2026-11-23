# US-07：提交预约

作为普通实验室成员，我希望提交未来合法时段的预约，以便获得设备使用权。

## 追溯

- FR：FR-07
- Epic：E3 / Story 3.1
- NFR：NFR-01、NFR-02
- ADR：ADR-04、ADR-05、ADR-06、D-008

## 前置条件

- 用户已登录且角色为user。
- US-04已提供设备。
- US-06已提供设备维护状态和时段规则。
- 共享lab_reservation表及(active_slot)唯一约束可用。

## 业务规则

- userId由JWT身份取得，不接受客户端归属。
- purpose去除首尾空格后不能为空，长度为1～200。
- 只允许上海整点或半点。
- slotStart必须大于锁定后重新取得的now。
- 可预约上海当天至第六天，共七天。
- slotEnd由服务端增加30分钟。
- MAINTENANCE设备不能新建预约。
- 不为过去时段执行过期兜底。
- PENDING和APPROVED占用有效槽位。

## 验收标准

**Given** 普通用户提交合法未来时段、正常设备和有效purpose\
**When** 提交预约\
**Then** 创建PENDING预约并返回slotStart、slotEnd和PENDING状态。

**Given** purpose为空、纯空格、超过200字符或缺少用途\
**When** 提交预约\
**Then** 返回400。

**Given** slotStart等于或早于锁定后的now、非法整点或非法日期窗口\
**When** 提交预约\
**Then** 返回400且不创建预约。

**Given** 设备不存在或处于MAINTENANCE\
**When** 提交预约\
**Then** 分别返回404或409/EQUIPMENT_UNAVAILABLE。

**Given** 同设备同未来时段已有有效占用\
**When** 用户提交预约\
**Then** 返回409/SLOT_CONFLICT。

**Given** 10个独立连接同时提交同一空闲槽位，重复20轮\
**When** 并发提交完成\
**Then** 每轮恰好1成功、9冲突且数据库只保留1有效预约。
