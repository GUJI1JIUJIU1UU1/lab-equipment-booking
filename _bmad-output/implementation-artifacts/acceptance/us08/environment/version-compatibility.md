# MySQL 版本兼容性说明

## 1. 团队统一策略

- 最低要求：MySQL 8.0。
- 兼容范围：MySQL 8.0.x、8.1.x、8.4.x。
- 不限定必须使用 MySQL 8.1.0。
- 实际最低支持版本：**8.0.16**，因为 V1/V2 的五状态 CHECK 约束从该版本起才真正生效。
- 简化验收不再使用 CTE、200 条 ballast 或 101 条批量数据，因此不再要求 8.0.19+。
- hostname/IP、port、server_uuid、MySQL 具体版本由每位成员独立配置与审计，不作为团队一致性要求。
- server_uuid 仅作为可选环境审计记录。

## 2. SQL 特性与最低版本

| 特性 | 最低版本 | 使用位置 | 说明 |
|---|---|---|---|
| CTE / 递归 CTE | 8.0.1 | `07`（仅参考，不执行） | 简化验收不使用 |
| `utf8mb4_0900_ai_ci` | 8.0.1 | `01-create-database.sql` | 8.0 默认排序规则之一 |
| CHECK 约束真正生效 | **8.0.16** | V1/V2、M12 | 8.0.15 及以前解析但忽略 |
| `information_schema.CHECK_CONSTRAINTS` | **8.0.16** | `02`、`m12` | 低于该版本查询会失败 |
| `INSERT ... WITH ... SELECT` | 8.0.19 | `07`（仅参考，不执行） | 简化验收不使用 |
| 生成列 | 5.7.6 | V2 `active_slot` | 8.0 全系列支持 |
| 生成列上的唯一索引 | 5.7.6 | V2 `uk_reservation_active_slot` | 多个 NULL 允许共存 |
| `TIMESTAMP(6)` | 5.6.4 | V1/V2 | 8.0 全系列支持 |
| `performance_schema.data_locks` | 8.0 | M5 可选辅助 | 非必需 |
| `@@server_uuid` | 5.7.6 | 可选审计 | 不作为强制条件 |
| Connector/J `connectionTimeZone` | **8.0.23** | 验收配置 | 更早版本改用 `serverTimezone=UTC` |
| `caching_sha2_password` | 8.0 默认 | 账号认证 | MySQL 8.4 默认插件 |

## 3. 版本差异与限制

### 3.1 MySQL 8.0.0–8.0.15

- CHECK 约束被解析但不强制执行。
- 五状态数据库约束无法保证。
- **不支持**作为项目运行或验收环境。

### 3.2 MySQL 8.0.16–8.0.18

- 应用、V1/V2 与简化后的 MySQL 专项脚本均可运行，CHECK 已生效。
- 简化验收不再使用 CTE 或 101 条批量数据；`07` 仅保留参考，不执行。
- 因此 8.0.16–8.0.18 不再被验收脚本阻塞。

### 3.3 MySQL 8.0.16+

- 应用、V1/V2 与全部生效的验收脚本均可执行。
- 旧 8.0.19+ 限制仅适用于已停用的 101/ballast CTE 脚本。
- 仍建议在目标实例上实测 CHECK、生成列与时间行为。

### 3.4 MySQL 8.1.x

- 支持 CTE、CHECK、生成列、`utf8mb4_0900_ai_ci`。
- 与 8.0.16+ 的验收步骤一致。
- 不因版本号更高而跳过 M12 结构核验。

### 3.5 MySQL 8.4.x

- 支持本包使用的 SQL 特性。
- 默认认证插件为 `caching_sha2_password`，`mysql_native_password` 默认关闭。
- Connector/J 必须支持 `caching_sha2_password`；否则连接失败。
- 账号创建脚本不指定认证插件，使用实例默认值。

### 3.6 Connector/J

- `pom.xml` 未显式锁定驱动版本，由 Spring Boot BOM 管理。
- 必须用 `mvn dependency:tree` 确认实际版本 ≥ 8.0.23。
- 低于 8.0.23 时：
  - `connectionTimeZone`、`forceConnectionTimeZoneToSession`、`preserveInstants` 不可用；
  - 改用 `serverTimezone=UTC`；
  - 必须重新执行 M11，确认无 8 小时偏移。

### 3.7 `EXP(710)` Guard

- `EXP(710)` 在 8.0+ 会触发 `DOUBLE value is out of range`。
- 不同小版本对条件表达式求值可能存在差异。
- 首次在某成员环境执行前，必须先用错误条件做一次只读烟雾测试；若未中止，立即停止，不得继续。

### 3.8 MariaDB 与分支版本

- 本包仅针对 Oracle MySQL 8.0+。
- 若 `VERSION()` 包含 `MariaDB`，必须停止，不得按本包执行。
- 分支版本（Percona Server 等）需单独评估 CHECK、生成列和时间行为后再使用。

## 4. 每位成员的环境字段

由成员自行填写并记录，不要求跨成员一致：

| 字段 | 说明 |
|---|---|
| hostname / IP | 本机或团队数据库地址 |
| port | 个人 MySQL 端口，不强制 3306 |
| server_uuid | 可选审计信息 |
| MySQL 版本 | 必须 ≥ 8.0.16 |
| 用户名 / 密码 | 仅保存在本地未跟踪文件 |

验收账号 Host 必须与 JDBC 连接 Host 一致；本包示例为 `lab_acc@127.0.0.1`。

## 5. 版本核验清单

- `SELECT VERSION();`
- `SELECT @@version_comment;`
- 核心表 `ENGINE=InnoDB`。
- 数据库默认字符集为 `utf8mb4`。
- `02-schema-check.sql` 的 `innodb_guard`、`utf8mb4_guard`、`mysql8016_guard` 全部通过。
- `06-synthetic-reservations.sql` 的 `mysql8016_guard` 通过。
- `07-m08-batch-data.sql` 不执行。
- `m12-schema-constraints.sql` 确认 CHECK、生成列、唯一索引存在。
- 在 `results/summary-template.md` 记录实际版本。

## 6. 不在本包范围

- 不修改 V1/V2、数据库结构、业务代码、A/B/D 模块或 OpenAPI。
- 不执行 Flyway。
- 不提供跨版本数据迁移。
