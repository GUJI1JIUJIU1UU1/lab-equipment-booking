> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../README.md)。相对链接已按归档位置调整。

# A 模块架构决策（回溯 ADR）

整理于 2026-11-24。各项“采用”表示当前代码已采用，不代表已找到当时决策者或评审通过记录。备选与代价是根据现状补充的分析。需求编号 FR-A-* 是本交付新增的本地追溯编号，不冒充团队原 PRD 编号。

<a id="adr-a-01"></a>
## ADR-A-01：JWT 与持久化可撤销会话

状态：当前实现采用；关联 FR-A-02/03/07、US-01/03、D-001。
需求：验证身份，并支持当前会话退出、用户停用撤销全部会话。
方案：TokenService 生成 HS256 JWT；数据库只存 SHA-256 摘要、userId 和到期时间；authenticate 同时查 JWT、会话及账号状态。退出删除单条会话，停用在事务内删除该用户全部会话。
备选：只验签的无状态 JWT 撤销能力不足；不透明会话令牌也可以满足需求，但不是当前实现。
代价：每次受保护请求访问数据库；密钥、数据库和清理任务需要统一运维。默认 TTL 两小时，配置不能超过七天。
依据：[TokenService](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/security/TokenService.java)、[AuthService](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/service/AuthService.java)、[V1](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/resources/db/migration/V1__accounts_and_sessions.sql)。
验证：T03/T04/T07 历史通过；MySQL 和多模块仍待验证。

<a id="adr-a-02"></a>
## ADR-A-02：字段白名单与服务端权限作为授权边界

状态：当前实现采用；关联 FR-A-01/04/05/06/08、US-01～03、D-002。
方案：RegisterInput 无 role；ProfileInput 仅 nickName/email/phonenumber/sex；Jackson 拒绝未知字段。归属取 CurrentUser；管理接口使用 ADMIN 权限；不开放角色修改、账号删除和管理员停用入口。
备选：只靠路由守卫、菜单或禁用按钮不足以阻止直接 HTTP 请求；直接把持久化实体作为写入入参不符合白名单要求。
代价：字段扩展需同步契约、表单和测试。注册只能创建 user；首次管理员由环境变量初始化，已有同名普通用户不会自动升权。
依据：[AuthDtos](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/dto/AuthDtos.java)、[AuthController](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/controller/AuthController.java)、[SecurityConfig](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/config/SecurityConfig.java)、[DataInitializer](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/config/DataInitializer.java)。
验证：T01/T05/T06/T09；首次管理员初始化边界无独立自动化用例记录，不能声称全覆盖。

<a id="adr-a-03"></a>
## ADR-A-03：唯一约束和用户行锁负责账号一致性

状态：当前实现采用；关联 FR-A-01/04/07、US-01～03。
方案：用户名统一小写，数据库 uk_sys_user_username 保证最终唯一性；只将该命名约束映射为 USERNAME_CONFLICT。登录签发、启停和资料更新锁定用户行，资料只修改允许字段。
备选：只做“先查询再插入”不能独自避免并发重名；把旧身份实体整个保存可能覆盖新状态。
代价：同用户操作会等待锁，锁语义需在目标 MySQL 验证；A 的用户锁不能替代 B/C/D 的设备→预约锁顺序。
依据：[UserRepository](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/backend/src/main/java/com/lab/share/auth/repository/UserRepository.java)、AuthService、V1。
验证：T11 仅证明 H2 内四线程同名注册一次试验的 1 成功/3 冲突，不证明预约 10×20，也不证明登录/启停的并发竞态均已自动化验证。

<a id="adr-a-04"></a>
## ADR-A-04：保持接口形状与集中请求处理

状态：当前实现采用，错误对象透传存在开放问题；关联 FR-A-08、US-01～03。
方案：登录 token 顶层、getInfo 的 user/roles/permissions 顶层、普通列表 data 数组；前端 /api 由代理去前缀；统一携带 Bearer，HTTP 200 仍检查 JSON code，401 清理身份。
备选：统一强改所有接口为 data 或 rows/total 会破坏既有契约；仅依赖 HTTP 状态会漏掉 HTTP 200 的业务失败。
限制：当前失败分支丢弃 code/bizCode，见 REV-A-01；健康检查的 status=UP 是例外响应，不应套入通用 Envelope 成功检查。
依据：[http.ts](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/frontend/src/api/http.ts)、[account.ts](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/frontend/src/api/account.ts)、[OpenAPI](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/docs/contracts/openapi.json)。
验证：T08/T10 与 HTTP smoke 提供接口侧证据；前端错误码透传暂无通过证据。

<a id="adr-a-05"></a>
## ADR-A-05：隔离测试环境，限定历史验证结论

状态：当前验证策略；关联 NFR-02/04、D-006。
方案：隔离 H2 MySQL 模式执行相同 V1；使用 MockMvc 集成测试与真实 Tomcat HTTP smoke；环境密钥不写入共享记录。
备选：直接对个人真实库跑破坏性测试会污染数据；把 H2 成功视为 MySQL 成功不能证明锁、方言和部署兼容。
代价：还需真实 MySQL、标准 Maven、浏览器及非编写者的复现记录。
历史环境：原文记载 JDK17.0.12/Maven3.9.9/Node24.15.0；ECJ 编译后执行 Surefire，不能改述为完整 mvn clean package。
依据：[验证记录](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/blob/06480809676d1d89873171dd15455672fb5148fe/docs/verification.md)、[证据来源与限制](evidence/README.md)。
