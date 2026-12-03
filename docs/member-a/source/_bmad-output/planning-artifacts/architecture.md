> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../../README.md)。相对链接已按归档位置调整。

# A 模块架构与 ADR 索引

2026-11-24 交付回溯整理，非历史预规划证据。

## 系统边界

Vue3/TypeScript 前端通过统一 Axios 请求向同一 Spring Boot3/Java17 应用调用；生产数据库 MySQL8，Flyway V1 管理账号/会话表。开发期 /api 前缀由 Vite 转发并去除。
后端请求经 BearerTokenFilter/TokenService 认证取得 CurrentUser，再进入控制器、业务服务及 JPA 仓库。方法权限控制管理操作，资料服务采用用户行锁与字段白名单。
sys_user 是用户唯一来源，auth_session 支持会话撤销；设备、预约、使用记录由 B/C/D 接入，同库与统一身份，不另建账号体系。

## 决策清单

| ADR | 关联需求 | 当前采用方案 | 主要代价/限制 |
| --- | --- | --- | --- |
| ADR-A-01 | FR-A-02/03/07 | JWT＋数据库摘要会话＋实时用户状态 | 每请求访问数据库；需清理过期会话 |
| ADR-A-02 | FR-A-01/04/05/06/08 | 白名单 DTO、服务端身份和权限 | 字段变更需同步多层；非前端菜单即授权 |
| ADR-A-03 | FR-A-01/04/07 | 唯一约束、用户名规范化、用户行锁 | MySQL 竞态待实测 |
| ADR-A-04 | FR-A-08 | 保留契约形状、集中请求与401处理 | REV-A-01 的 code/bizCode 丢失尚未解决 |
| ADR-A-05 | NFR-02/04 | 隔离 H2 与 HTTP 验证，限定结论 | 不替代 MySQL/浏览器/团队验收 |

每条决策的备选、理由、代码和测试见 [完整 ADR](../../docs/architecture-decisions.md)。
安全、并发与数据归属遵守 [共同约定](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/docs/contracts/01-%E5%9B%9B%E6%A8%A1%E5%9D%97%E8%8C%83%E5%9B%B4%E4%B8%8E%E5%85%B1%E5%90%8C%E5%BC%80%E5%8F%91%E7%BA%A6%E5%AE%9A.md)，用户锁与设备→预约锁职责不同。
