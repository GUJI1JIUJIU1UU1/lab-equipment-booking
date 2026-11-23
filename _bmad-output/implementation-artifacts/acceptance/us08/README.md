# US-08 最终验收方案（简化版）

## 1. 验收策略

US-08 采用三层验收，不再把完整 M1–M12 全部作为真实 MySQL 任务：

1. **H2 自动化测试（主）**：覆盖全部业务规则、权限、状态转换、并发与回归。
2. **MySQL 专项验证**：只验证 H2 无法可靠模拟的数据库特性。
3. **浏览器人工验收**：真实浏览器 + 真实后端 + 测试账号，验证用户可感知流程。

不在 MySQL 中重复已经由 H2 充分覆盖的业务测试。

## 2. 目录结构

```text
us08/
├── README.md
├── environment/
│   ├── acceptance-config.example
│   └── version-compatibility.md
├── manifest/synthetic-ids-template.csv
├── results/
│   ├── acceptance-record-template.md
│   ├── summary-template.md
│   ├── m5-deadlock-procedure.md
│   └── m8-batch-polling-template.csv          # 保留参考，不执行
└── sql/
    ├── setup/
    │   ├── 01-create-database.sql
    │   ├── 02-schema-check.sql
    │   ├── 03-synthetic-users.sql
    │   ├── 04-synthetic-equipment.sql
    │   ├── 05-account-grants-check.sql
    │   ├── 06-synthetic-reservations.sql
    │   ├── 07-m08-batch-data.sql              # 保留参考，不执行
    │   └── 08-create-schema.sql
    ├── verify/
    │   ├── m01-cancel-active-slot.sql
    │   ├── m02-rebook-same-slot.sql
    │   ├── m05-deadlock-retry.sql
    │   ├── m11-utc-roundtrip.sql
    │   ├── m12-schema-constraints.sql
    │   ├── m03-concurrent-cancel.sql          # 保留参考，不执行
    │   ├── m04-cancel-vs-expiration.sql       # 保留参考，不执行
    │   ├── m06-started-pending.sql            # 保留参考，不执行
    │   ├── m07-started-approved.sql           # 保留参考，不执行
    │   ├── m08-batch-101.sql                  # 保留参考，不执行
    │   ├── m09-permissions.sql                # 保留参考，不执行
    │   └── m10-us07-regression.sql            # 保留参考，不执行
    └── cleanup/
        └── cleanup-synthetic-data.sql
```

### 2.1 保留但不执行的文件

以下文件仅保留历史参考，最终验收不得执行，也不得为其恢复 ballast 或 101 条数据：

- `sql/setup/07-m08-batch-data.sql`
- `sql/verify/m03`、`m04`、`m06`、`m07`、`m08`、`m09`、`m10`
- `results/m8-batch-polling-template.csv`

## 3. 自动化测试

| 层级 | 命令 | 期望结果 |
|---|---|---|
| 后端 H2 | `mvn -f backend/pom.xml -Dtest=ReservationIntegrationTest test` | 35 项通过，0 失败、0 错误、0 跳过 |
| 前端 | `cd frontend; npm test` | 23 项通过 |
| 类型检查 | `cd frontend; npx vue-tsc -b` | 0 错误 |
| 生产构建 | `cd frontend; npm run build` | 构建成功 |

要求：

- 保留现有测试，不为 MySQL 验收重复编写业务测试。
- 后端 35 项已覆盖：US-07 创建与冲突、US-08 查询、过期持久化与定时任务、取消状态机、权限、幂等、并发取消、取消与过期竞争、死锁重试、101 条分批、active_slot 释放。
- 前端 23 项已覆盖：列表、五状态筛选、空状态、上海时间、详情、取消确认、刷新、409/403/404/网络异常、防重复提交。

## 4. MySQL 专项验证

只保留以下 5 项：

| 编号 | 检查 | 脚本 | 说明 |
|---|---|---|---|
| DB1 | `active_slot` 生成列、唯一索引、取消后释放 | `m01-cancel-active-slot.sql` | 使用预约 `900001` |
| DB2 | 取消后重新预约同一时段 | `m02-rebook-same-slot.sql` | M2 新 ID 以 API 返回为准 |
| DB3 | Connector/J UTC 写入与读取 | `m11-utc-roundtrip.sql` | 使用预约 `900060` |
| DB4 | InnoDB 行锁与真实死锁回滚 | `m05-deadlock-retry.sql` + `results/m5-deadlock-procedure.md` | 使用预约 `900030` |
| DB5 | 五种状态 CHECK 与数据库结构 | `02-schema-check.sql` + `m12-schema-constraints.sql` | 只读检查 |

不执行以下内容：

- 不在 MySQL 重复 M3 并发取消、M4 取消与过期竞争、M6/M7 已开始状态、M8 101 条分批、M9 权限、M10 US-07 回归。
- 不创建 200 条 ballast。
- 不创建 101 条批量预约。
- `07` 与 `m03`/`m04`/`m06`–`m10` 仅保留参考，不得执行。

### 4.1 预约时间窗口

`06` 在提交后输出三条预约的 UTC 与 Asia/Shanghai 时间，执行人必须记录：

| 预约 | 上海时间规则 | 必须完成 |
|---|---|---|
| 900001 | 明天上海 `:30` | DB1、DB2 在其开始前完成 |
| 900030 | 下一个上海半点 + 2 小时 | DB4 在其开始前完成 |
| 900060 | 下一个上海半点 + 3 小时 | DB3 在其开始前完成 |

超过开始时间后，取消会进入 EXPIRED 分支，测试结果无效；未修改业务时间逻辑。

## 5. 浏览器人工验收

使用真实浏览器、真实后端、`lab_share_acceptance` 和测试账号：

| 编号 | 步骤 | 期望 |
|---|---|---|
| B1 | 普通用户 A 登录 | 登录成功，进入设备/预约页面 |
| B2 | 提交一个未来预约（选择 ACC- 合成设备） | 创建成功，状态为待审批 |
| B3 | 打开「我的预约」 | 能看到刚创建的预约 |
| B4 | 查看预约详情 | 设备、完整日期时间、用途、状态正确 |
| B5 | 取消该预约 | 确认框展示设备/时间/用途；确认后状态为已取消 |
| B6 | 取消后重新预约同一时段（同一 ACC- 设备） | 创建成功，说明 `active_slot` 已释放 |
| B7 | 管理员与越权边界 | 管理员无取消入口且调用取消返回 403；普通用户取消他人预约返回 404 |

## 6. 数据与环境

- 开发库 `lab_share`：只读，不参与破坏性测试。
- 验收库：`lab_share_acceptance`。
- 验收账号：`lab_acc@127.0.0.1`（Host 可按个人环境调整）。
- 合成用户：`900001` 用户 A、`900002` 用户 B、`900003` 管理员。
- 合成设备：`900001`、`900005`、`900010`（`ACC-EQ-01/05/10`）。
- 最小合成预约：
  - `900001`：用户 A，设备 `900001`，未来 PENDING，用于 DB1/DB2。
  - `900030`：用户 A，设备 `900005`，未来 PENDING，用于 DB4。
  - `900060`：用户 A，设备 `900010`，未来 PENDING，用于 DB3。
- DB2 与浏览器 B2/B6 产生的预约 ID 以 API/页面返回为准，必须登记到 manifest。
- 不创建 ballast、101 条批量预约或 M3/M4/M6–M10 数据。
- `reservation_id=109、110` 永远不参与任何写操作。

### 6.1 BCrypt 测试密码生成（本地）

项目使用 `BCryptPasswordEncoder`。三个测试账号的哈希必须本地生成，不得提交到 Git 或写入验收证据。

1. 生成后端依赖 classpath（写入 `target/`，不提交）：

```powershell
cd backend
mvn -q dependency:build-classpath "-Dmdep.outputFile=target/cp.txt"
```

2. 启动 JShell：

```powershell
jshell --class-path "target/classes;$(Get-Content target/cp.txt)"
```

3. 生成三个哈希：

```java
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
var e = new BCryptPasswordEncoder();
e.encode("<LOCAL_PASSWORD_A>");
e.encode("<LOCAL_PASSWORD_B>");
e.encode("<LOCAL_PASSWORD_ADMIN>");
```

4. 将输出分别替换 `03-synthetic-users.sql` 中的三个占位符。
5. 使用本地临时副本；执行后删除，不提交密码或哈希。

## 7. 执行顺序

1. 运行第 3 节全部自动化测试并保存结果。
2. 人工执行 `01-create-database.sql`。
3. 执行 `08-create-schema.sql` 创建四张表，再执行 `02-schema-check.sql`、`05-account-grants-check.sql`。
4. 执行 `03`、`04`、`06`，建立最小合成数据。
5. 执行 MySQL 专项 DB1–DB5，填写 `results/` 记录。
6. 启动一个验收应用实例（端口 18080，Flyway 关闭），执行浏览器 B1–B7。
7. 把 DB2 和浏览器产生的预约 ID 补入 manifest。
8. 停止验收应用，执行 `cleanup-synthetic-data.sql`，确认无残留。
9. 完成 `results/summary-template.md` 并人工签字。

## 8. 原 M1–M12 重分类

| 原编号 | 原意图 | 新归属 | 执行方式 |
|---|---|---|---|
| M1 | 取消后 active_slot 释放 | MySQL DB1 | `m01` |
| M2 | 取消后重新预约 | MySQL DB2 | `m02` |
| M3 | 10 连接并发取消 | H2 自动化 | `ReservationIntegrationTest` |
| M4 | 取消与过期任务竞争 | H2 自动化 | `ReservationIntegrationTest` |
| M5 | 真实 InnoDB 死锁与重试 | MySQL DB4 | `m05` + 手工流程 |
| M6 | 已开始 PENDING 持久化 EXPIRED | H2 自动化 | `ReservationIntegrationTest` |
| M7 | 已开始 APPROVED 冲突 | H2 自动化 | `ReservationIntegrationTest` |
| M8 | 101 条分批过期 | H2 自动化 | `ReservationIntegrationTest` |
| M9 | 普通用户/管理员/匿名权限 | H2 + 浏览器 B7 | 自动化 + 人工 |
| M10 | US-07 创建与冲突回归 | H2 + 浏览器 B2/B6 | 自动化 + 人工 |
| M11 | Connector/J UTC | MySQL DB3 | `m11` |
| M12 | 五状态 CHECK、生成列、唯一索引 | MySQL DB5 | `02` + `m12` |

## 9. 安全与版本

- MySQL 最低要求：8.0.16+（CHECK 真正生效）。
- 支持 8.0.x、8.1.x、8.4.x；不支持 MariaDB。
- 简化后不再使用 CTE/101 条批量脚本，因此不再要求 8.0.19+。
- Connector/J 由 Spring Boot BOM 管理，执行前确认 ≥ 8.0.23。
- Flyway 必须关闭；`ddl-auto: none`。
- 所有写脚本使用 `EXP(710)` 错误中止 Guard。
- 清理脚本所有清零 Guard 位于 `COMMIT` 之前。
- hostname、port、server_uuid、版本、用户名和密码由成员自行配置，不作为团队统一要求。

## 10. 证据与签字

- 自动化：测试输出、类型检查、构建日志。
- MySQL 专项：每项的 HTTP 响应、SQL 查询结果、时间与实例版本。
- 浏览器：每一步的截图或录屏、请求/响应摘要。
- 清理：删除行数与清零验证。
- 汇总：`results/summary-template.md`，人工签字后归档。
