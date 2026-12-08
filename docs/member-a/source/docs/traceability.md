> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../README.md)。相对链接已按归档位置调整。

# A 模块需求 → ADR → 故事 → 测试追溯矩阵

日期：2026-11-24。依据用户提供的共同约定、接口与数据字典、联调清单及项目 OpenAPI。FR-A-* 为本次整理的局部编号，团队若已有正式 FR 编号，应补映射后再合并，不改写其原编号。

## 功能需求

| 需求 | 可核对的目标 | ADR | 故事/验收 | 主要实现 | 测试 |
| --- | --- | --- | --- | --- | --- |
| FR-A-01 | 注册固定 user、重名拒绝、密码哈希、额外权限字段拒绝 | A-02/A-03 | US-01 / AC-1.1 | AuthService.register、AuthDtos.RegisterInput、V1 | T01/T11 |
| FR-A-02 | 正确登录返回顶层 token，错误密码/未知用户拒绝 | A-01 | US-01 / AC-1.2 | AuthService.login、TokenService.issue | T02；smoke 登录 |
| FR-A-03 | 退出仅撤销当前会话，伪造、过期、已撤销令牌拒绝 | A-01 | US-01 / AC-1.3 | TokenService、BearerTokenFilter | T03/T04/T09 |
| FR-A-04 | 从身份取得本人，资料持久保存，不修改他人 | A-02/A-03 | US-02 / AC-2.1 | AuthController.profile、AuthService.updateProfile | T05 |
| FR-A-05 | 空姓名、非法联系方式、角色/状态/归属注入拒绝 | A-02 | US-02 / AC-2.2 | ProfileInput、Jackson 配置 | T05 |
| FR-A-06 | 仅管理员管理用户，管理员受保护，无角色修改入口 | A-02 | US-03 / AC-3.1 | AuthController、AuthService.updateStatus | T06 |
| FR-A-07 | 停用拒绝登录并撤销旧会话；恢复要新登录，账号 ID 保留 | A-01/A-03 | US-03 / AC-3.2 | AuthService.updateStatus、SessionRepository | T07；smoke 管理员分支 |
| FR-A-08 | 提供身份/菜单/统一请求，遵守响应与错误约定 | A-02/A-04 | US-03 / AC-3.3；公共 | AuthController、frontend/src/api/http.ts | T08/T09/T10；REV-A-01 尚未闭环 |

源码入口：[AuthService](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/service/AuthService.java)、[AuthController](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/controller/AuthController.java)、[DTO](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/dto/AuthDtos.java)、[V1](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/resources/db/migration/V1__accounts_and_sessions.sql)、[完整 ADR](architecture-decisions.md)、[故事验收](stories-and-acceptance.md)。

## 可定位的自动化测试

全部位于 [AccountIntegrationTest.java](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/test/java/com/lab/share/auth/AccountIntegrationTest.java)。T 编号仅为阅读索引，真实方法名如下。

| 编号 | JUnit 方法名 | 证明范围 |
| --- | --- | --- |
| T01 | registrationHashesPasswordRejectsDuplicateAndPrivilegeInjection | 注册角色、哈希、重名/大小写、注入、用户名和密码输入 |
| T02 | wrongPasswordUnknownUserMissingAndForgedTokensAreRejected | 错误登录与缺少/伪造/错误格式认证 |
| T03 | logoutRevokesOnlyCurrentSessionAndStoresOnlyDigest | 当前会话退出、另一个会话保留、库中仅摘要 |
| T04 | expiredOrTamperedTokenCannotAuthenticate | 会话到期、签名篡改拒绝 |
| T05 | profileOnlyChangesAuthenticatedUsersAllowedFieldsAndPersists | 本人资料保存重读、另一用户不变、非法/额外字段拒绝 |
| T06 | onlyAdminManagesUsersAndAdminCannotBeDisabled | 管理接口权限、管理员保护、不存在用户、非法状态 |
| T07 | disablingRevokesAllTokensAndReenableRequiresNewLoginWithoutDeletingHistory | 停用/恢复/旧新令牌、账号行和 ID 保留 |
| T08 | publicConfigurationAndRoleMenusHaveContractShapes | health/captcha、角色菜单、overview 的关键字段 |
| T09 | everyProtectedAccountEndpointRequiresAuthentication | A 的八类受保护方法/路径缺少认证返回 401 |
| T10 | malformedJsonAndInvalidIdsReturn400RatherThan500 | 非法 JSON/用户 ID、未知路径 |
| T11 | simultaneousRegistrationStillCreatesOnlyOneAccount | H2 四线程同名注册，1 个 200/3 个 409/1 条记录 |

T07 的“history”仅以账号行和 ID 存在为断言，未创建 B/C/D 历史记录，因此不证明预约/使用历史已实测保留。
这 11 个方法不是 11 个单一断言，也不是系统全部验收场景。以方法体和测试报告共同判断覆盖，不只看名字。

历史通过证据：[控制台日志](evidence/backend-test.log.txt)、[JUnit 字段提取](evidence/junit-cases.json)。本轮未重跑业务测试。

## 评分抽查建议：两条完整链

1. **FR-A-03 → ADR-A-01 → US-01/AC-1.3 → T03/T04 → 历史结果**：先看退出失效需求，再看会话撤销的设计代价，再看 TokenService.revoke/authenticate，最后打开 T03 断言和证据报告。不可省略“另一个会话仍有效”这一边界。
2. **FR-A-05 → ADR-A-02 → US-02/AC-2.2 → T05 → 历史结果**：从禁止改角色/归属，到白名单 DTO 与未知字段拒绝，再到测试中的非法资料列表，最后对应报告方法名。区分“服务端拒绝”与“页面没提供输入框”。

<a id="非功能需求"></a>
## 非功能需求

| 团队 NFR | A 的责任与现存证据 | 当前不足 | 关闭条件/负责人 |
| --- | --- | --- | --- |
| NFR-01 一致性 | 用户名唯一约束、T11 的 H2 四线程账号注册；用户行锁代码 | 不等于设备预约 10 并发×20 轮；缺 MySQL 竞态实测 | C 主责预约并发，B/D 配合；A 复核认证和账号并发，留各轮结果 |
| NFR-02 访问控制 | T01/T05/T06/T07/T09；服务端权限与资料边界 | 未覆盖 B/C/D 私人资源及 user 专属操作；初始化管理员边界缺专门用例 | 各成员检查所属接口，D 汇总直接请求的拒绝场景 |
| NFR-03 响应时间 | 本包无设备列表/可用性 p95 测量 | 无 100 设备/1000 预约、预热10次/测100次的原始样本、机器配置 | B 提供接口与数据，D 组织测量，A 配合合法认证；两个接口各自 p95≤500ms |
| NFR-04 可复现性 | README、锁文件、V1、历史构建/HTTP 日志 | 标准 Maven、真实 MySQL、浏览器、非编写者与完整业务链未登记 | D 或其他非编写者按 README 复现，记录版本、命令、结果与完整流程 |

系统级 NFR 不应全部算成 A 独立待开发的功能，也不能用 A 的局部成功统一勾选“通过”。课程实验 A 是规划深度对照，不是 NFR-01 或 NFR-03 的替代测试。
