# 项目约定

使用 Java 17、Spring Boot 3.3.5、MySQL 8、Flyway、Vue 3、TypeScript、Vite。版本来源为后端 POM、前端锁文件和 compose 配置。BMAD 使用仓库内置 6.12.1。

## 依赖版本与运行环境

| 项目 | 当前工程基线 | 来源 |
| --- | --- | --- |
| Java / Spring Boot | Java 17 / Spring Boot 3.3.5 | `backend/pom.xml` |
| Flyway、MySQL JDBC驱动 | 由Spring Boot 3.3.5的依赖管理统一解析，不单独升级 | `backend/pom.xml`及其父POM |
| MySQL | Compose固定8.0.40；已有数据库使用MySQL 8系列并单独验证 | `compose.yaml` |
| Vue / Vue Router / Pinia | 3.5.45 / 4.6.5 / 2.3.1 | `frontend/package-lock.json` |
| TypeScript / Vite / Axios | 5.6.3 / 6.4.6 / 1.21.1 | `frontend/package-lock.json` |
| Node / npm / Maven | 既有D验证环境为24.18.0 / 11.16.0 / 3.9.11；Java为17.0.21 | [D复现说明](../docs/D-module-handoff.md#复现环境命令与结果入口) |

前端用`npm ci`按锁文件安装；README中的最低运行条件与上表历史实测版本分开理解。修改依赖须同步锁文件、构建及测试证据；上述版本整理不代表重新执行测试。

## 实现规则

| 规则 | 约束 | 验证 |
| --- | --- | --- |
| R-01 | 业务接口以 /lab 开头，JSON camelCase、数据库 snake_case | 对比 OpenAPI 和迁移 |
| R-02 | 前端共用请求库，成功需同时满足 HTTP 成功和 JSON code=200 | 失败响应回归 |
| R-03 | 服务端从 Bearer 身份判断角色和归属，设备写操作限 admin | 用真实 user 令牌请求写接口 |
| R-04 | 设备 ID 为正 int64，编号创建后不可改并由唯一键约束 | 新增重复编号和编辑 DTO 测试 |
| R-05 | 时段以 Asia/Shanghai 为日期口径，UTC 输出，区间左闭右开；C 模块 JDBC 时间写入和查询参数使用 `Timestamp.from(instant)` 并传 UTC Calendar，读取使用带 UTC Calendar 的 `getTimestamp` | 固定时钟验证首尾槽和相邻槽；真实 MySQL 验证 UTC 写入、读回及时间条件查询 |
| R-06 | B 读取 C 的有效占用，查询响应只返回槽位信息 | 对比占用、释放和响应字段 |
| R-07 | B/C/D 相关写操作先锁设备后锁预约，锁内校验 | 审阅事务边界与竞争测试 |
| R-08 | C 负责预约过期及活动槽释放，数据库唯一键防重复占用 | MySQL 独立连接并发验证 |
| R-09 | 已应用迁移追加升级，维护设备保留预约和使用历史 | 空库、V1 开发库迁移 |
| R-10 | 业务证据保存用例、命令、实际输出，密钥只在本机环境配置 | 从干净目录复跑 README |


## A历史规则的对应关系

全组R-01～R-10保持不变。A的[PC-A-01～12](../docs/member-a/source/_bmad-output/project-context.md)是其回溯规划及US-02/03实验的局部规则：权限、白名单、会话撤销细化R-03；命名与接口规则关联R-01/02；迁移与证据规则关联R-09/10；用户行锁不替代R-07的设备→预约锁。A实验中的违规计数仅按当时PC-A规则解释，不重新计入D实验。
