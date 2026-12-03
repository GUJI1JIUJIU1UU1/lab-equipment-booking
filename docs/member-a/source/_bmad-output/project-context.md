> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../README.md)。相对链接已按归档位置调整。

# A 项目规则（交付回溯版）

日期：2026-11-24。以用户共同约定、OpenAPI 和现有实现为依据，用于后续开发/评审；不声称历史开发时已提供给模型。

技术栈：Vue3、TypeScript、Spring Boot3.3.5、Java17、MySQL8；H2 仅隔离测试。完整启动步骤见 [README](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/README.md)。

| 规则 | 约束 | 核对方式 |
| --- | --- | --- |
| PC-A-01 | 角色只为 admin/user；注册固定 user；客户端不决定权限 | DTO、服务层、T01 |
| PC-A-02 | 本人归属来自 CurrentUser；管理接口在服务端验证 admin；管理员不能停用 | 控制器/服务层、T05/T06 |
| PC-A-03 | 资料只允许 nickName/email/phonenumber/sex，未知写入字段400 | ProfileInput、Jackson、T05 |
| PC-A-04 | 使用统一 Bearer 和会话失效检查；退出/停用后旧令牌拒绝；启用不复活旧令牌 | TokenService、T03/T07 |
| PC-A-05 | 禁止删除账号/改角色入口；保留稳定 userId 及业务历史 | 接口清单、T07、跨模块复验 |
| PC-A-06 | JSON camelCase；数据库 snake_case；方法/路径/字段位置遵守 OpenAPI | 控制器、迁移、契约比对 |
| PC-A-07 | 成功code200；401/403/404/409按语义；普通列表data数组；错误类型按code/bizCode | 接口断言、REV-A-01 |
| PC-A-08 | 数据迁移编号；共享环境不改已执行迁移；不提交真实密码/token/私有库 | V1、忽略规则、人工检查 |
| PC-A-09 | 登录/启停/资料写入使用一致用户行锁；同名注册以唯一约束兜底 | 仓库/服务、T11、MySQL复验 |
| PC-A-10 | A/B/C/D共用一个系统与数据库；A字段只由A写；B/C/D设备→预约锁顺序一致 | 团队集成检查 |
| PC-A-11 | 测试结论注明环境；H2不替代MySQL；未实际执行的用例不得标通过 | 原始证据与验证记录 |
| PC-A-12 | 共享约定变更同步接口文档/OpenAPI/调用方，并登记受影响成员 | 交接/变更记录 |

更多系统时间、槽位、状态与统计规则见 [共同约定](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/docs/contracts/01-%E5%9B%9B%E6%A8%A1%E5%9D%97%E8%8C%83%E5%9B%B4%E4%B8%8E%E5%85%B1%E5%90%8C%E5%BC%80%E5%8F%91%E7%BA%A6%E5%AE%9A.md)。本轮用户明确生产代码不改；新增实验必须使用隔离副本。
