-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读结构核验
-- MySQL 兼容: 8.0.16+ / 8.1.x / 8.4.x；不强制 8.1.0
-- 前置: V1/V2 结构已由人工导入，未执行 Flyway
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间语义与应用一致
SET SESSION time_zone = '+00:00';

-- MySQL 版本 Guard：最低 8.0.16（CHECK 从该版本起真正生效）
SET @v_major = CAST(SUBSTRING_INDEX(VERSION(), '.', 1) AS UNSIGNED);
SET @v_minor = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(VERSION(), '.', 2), '.', -1) AS UNSIGNED);
SET @v_patch = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(VERSION(), '.', 3), '.', -1) AS UNSIGNED);

SELECT IF(
  @v_major > 8 OR
  (@v_major = 8 AND @v_minor > 0) OR
  (@v_major = 8 AND @v_minor = 0 AND @v_patch >= 16),
  1, EXP(710)
) AS mysql8016_guard;

-- 仅支持 Oracle MySQL；MariaDB 必须停止
SELECT IF(VERSION() NOT LIKE '%MariaDB%', 1, EXP(710)) AS mysql_only_guard;

-- 1. 环境
SELECT VERSION() AS mysql_version,
       @@session.time_zone AS session_time_zone,
       @@global.time_zone AS global_time_zone,
       @@sql_mode AS sql_mode;

-- 2. 数据库与表
SELECT SCHEMA_NAME, DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME
FROM information_schema.SCHEMATA
WHERE SCHEMA_NAME = 'lab_share_acceptance';

SELECT TABLE_NAME, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
ORDER BY TABLE_NAME;

-- 核心表必须使用 InnoDB
SELECT IF((SELECT COUNT(*)
           FROM information_schema.TABLES
           WHERE TABLE_SCHEMA = 'lab_share_acceptance'
             AND TABLE_NAME IN ('sys_user', 'auth_session', 'lab_equipment', 'lab_reservation')
             AND ENGINE = 'InnoDB') = 4,
          1, EXP(710)) AS innodb_guard;

-- 数据库默认字符集必须为 utf8mb4
SELECT IF((SELECT COUNT(*)
           FROM information_schema.SCHEMATA
           WHERE SCHEMA_NAME = 'lab_share_acceptance'
             AND DEFAULT_CHARACTER_SET_NAME = 'utf8mb4') = 1,
          1, EXP(710)) AS utf8mb4_guard;

-- 3. 完整建表语句
SHOW CREATE TABLE lab_share_acceptance.sys_user;
SHOW CREATE TABLE lab_share_acceptance.auth_session;
SHOW CREATE TABLE lab_share_acceptance.lab_equipment;
SHOW CREATE TABLE lab_share_acceptance.lab_reservation;

-- 4. CHECK 约束（应为五状态、设备两状态、用户角色/状态/性别）
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM information_schema.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance'
ORDER BY CONSTRAINT_NAME;

-- 5. active_slot 生成列
SELECT COLUMN_NAME, DATA_TYPE, IS_NULLABLE, EXTRA, GENERATION_EXPRESSION
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME = 'lab_reservation'
  AND COLUMN_NAME = 'active_slot';

-- 6. 唯一索引与普通索引
SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE, SEQ_IN_INDEX, COLUMN_NAME
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX;

-- 7. 外键
SELECT CONSTRAINT_NAME, TABLE_NAME, REFERENCED_TABLE_NAME
FROM information_schema.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance';

-- 8. Flyway 隔离核验
-- 期望: 不存在该表，或该表未被本次启动改写
SELECT TABLE_NAME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME = 'flyway_schema_history';
