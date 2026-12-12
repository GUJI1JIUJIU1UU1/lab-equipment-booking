# 用户故事与验收

当前交付：US-01～US-12均已完成，4个史诗均已收尾。状态见[冲刺进度](../../implementation-artifacts/sprint-status.yaml)，各故事的验收条件与历史验证记录分别保留。

| 故事 | 目标及依赖 | 需求与 ADR | 验收断言 |
| --- | --- | --- | --- |
| 1.1 / US-01 | 普通用户注册、登录和退出 | FR-01 / ADR-02 | 注册只创建 user，错误密码失败，退出后旧令牌不能再访问 |
| 1.2 / US-02 | 登录用户修改自己资料 | FR-02 / ADR-02 | 合法资料保存后刷新一致，非法联系方式失败，角色无法更新 |
| 1.3 / US-03 | 管理员启停普通用户 | FR-03 / ADR-02 | 停用后旧令牌失效，普通用户不能启停，管理员账号受保护 |
| 2.1 / US-04 | 管理员维护设备，依赖身份和 V2 | FR-04 / ADR-02、03、06 | 创建后读回名称、编号、位置和说明，重复编号冲突，编辑不能改编号或状态，普通用户写入失败 |
| 2.2 / US-05 | 登录用户检索设备，依赖 2.1 | FR-05 / ADR-02、03 | 名称与状态组合查询准确，空数组有页面提示，不存在的设备返回 404 |
| 2.3 / US-06 | 管理员修改维护状态，用户查时段，依赖 2.1 和 C 的有效占用 | FR-06 / ADR-04、05 | 上海日期 08:00 至 20:00 返回 24 槽，UTC 格式；占用和释放与 C 一致，无预约人字段；维护中不可提交预约 |
| 3.1 / US-07 | 普通用户提交预约，依赖 2.1、2.3 | FR-07 / ADR-04、05 | 无用途、过去、非法槽位或维护设备均拒绝；同一槽位并发只留下一个有效预约 |
| 3.2 / US-08 | 用户看与取消自己预约 | FR-08 / ADR-02、04 | 不能访问他人记录；未开始可取消并释放；重复取消返回原结果 |
| 3.3 / US-09 | 管理员审批或驳回 | FR-09 / ADR-04、05 | 普通用户拒绝；仅未开始的待审批可处理；驳回缺理由失败；驳回释放 |
| 4.1 / US-10 | 预约人登记使用，依赖 3.3 | FR-10 / ADR-02、05、06 | 只允许本人批准预约按时开始；重复操作返回同一记录，维护期间能结束已开始使用 |
| 4.2 / US-11 | 按权限查询记录，依赖 4.1 | FR-11 / ADR-02 | 普通用户仅本人且传userId为403；组合筛选分页、actualStart/usageId降序，初始不限日期 |
| 4.3 / US-12 | 管理员查看统计，依赖 4.1 | FR-12 / ADR-01、04 | 预约上海日期；全部预约/当前批准与完成数/秒数分开统计；有预约设备入榜，无预约才全零和空表 |

## 独立 Story 文件

- [1-1-us-01-register-login-logout.md](1-1-us-01-register-login-logout.md)
- [1-2-us-02-profile.md](1-2-us-02-profile.md)
- [1-3-us-03-account-status.md](1-3-us-03-account-status.md)
- [2-1-us-04-equipment-maintenance.md](2-1-us-04-equipment-maintenance.md)
- [2-2-us-05-equipment-search.md](2-2-us-05-equipment-search.md)
- [2-3-us-06-equipment-availability.md](2-3-us-06-equipment-availability.md)
- [3-1-us-07-reservation-submit.md](3-1-us-07-reservation-submit.md)
- [3-2-us-08-reservation-query-cancel.md](3-2-us-08-reservation-query-cancel.md)
- [3-3-us-09-reservation-review.md](3-3-us-09-reservation-review.md)
- [4-1-us-10-usage-start-end.md](4-1-us-10-usage-start-end.md)
- [4-2-us-11-usage-query.md](4-2-us-11-usage-query.md)
- [4-3-us-12-usage-statistics.md](4-3-us-12-usage-statistics.md)


## A模块测试追溯补充

US-01～03对应的T01～T11方法、历史验证范围及局部AC见[A追溯矩阵](../../../docs/member-a/source/docs/traceability.md)和[A补充验收](../../../docs/member-a/source/docs/stories-and-acceptance.md)。当前十二张故事卡及其验收要求保留；局部编号不是新的全组故事编号。
