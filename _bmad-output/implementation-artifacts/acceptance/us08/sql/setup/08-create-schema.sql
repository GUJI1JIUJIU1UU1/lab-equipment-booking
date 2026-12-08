-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只创建表结构、索引、外键与约束（DDL）
-- MySQL 兼容: 8.0.16+ / 8.1.x / 8.4.x；不支持 MariaDB
-- 来源: V1__accounts_and_sessions.sql + V2__equipment_and_reservation_occupation.sql
-- 说明:
--   1. 不插入任何数据
--   2. 不执行 Flyway
--   3. 不创建 flyway_schema_history
--   4. 不修改原始 V1/V2
--   5. 仅允许在空的 lab_share_acceptance 中执行
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- MySQL 版本 Guard：CHECK 与生成列要求 8.0.16+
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

-- 统一 UTC 会话（DDL 本身不写入时间，仅保持后续脚本语义一致）
SET SESSION time_zone = '+00:00';

-- 空库 Guard：四张目标表必须都不存在，禁止覆盖已有结构
SELECT IF((SELECT COUNT(*)
           FROM information_schema.TABLES
           WHERE TABLE_SCHEMA = 'lab_share_acceptance'
             AND TABLE_NAME IN ('sys_user', 'auth_session', 'lab_equipment', 'lab_reservation')) = 0,
          1, EXP(710)) AS empty_schema_guard;

-- 不得存在 Flyway 历史表；验收库不得由 Flyway 管理
SELECT IF((SELECT COUNT(*)
           FROM information_schema.TABLES
           WHERE TABLE_SCHEMA = 'lab_share_acceptance'
             AND TABLE_NAME = 'flyway_schema_history') = 0,
          1, EXP(710)) AS no_flyway_history_guard;

-- =============================================================================
-- 外键依赖顺序：
--   sys_user
--   → auth_session
--   → lab_equipment
--   → lab_reservation
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. sys_user
-- -----------------------------------------------------------------------------
CREATE TABLE sys_user (
    user_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_name VARCHAR(64) NOT NULL,
    password VARCHAR(100) NOT NULL,
    nick_name VARCHAR(30) NOT NULL,
    email VARCHAR(50),
    phonenumber VARCHAR(11),
    sex VARCHAR(1) NOT NULL DEFAULT '2',
    role VARCHAR(10) NOT NULL DEFAULT 'user',
    status VARCHAR(1) NOT NULL DEFAULT '0',
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_sys_user_username UNIQUE (user_name),
    CONSTRAINT ck_sys_user_role CHECK (role IN ('admin', 'user')),
    CONSTRAINT ck_sys_user_status CHECK (status IN ('0', '1')),
    CONSTRAINT ck_sys_user_sex CHECK (sex IN ('0', '1', '2'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- 2. auth_session
-- 仅保存 SHA-256 token 摘要，不保存原始 Bearer Token
-- -----------------------------------------------------------------------------
CREATE TABLE auth_session (
    token_hash VARCHAR(64) NOT NULL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_session_user FOREIGN KEY (user_id) REFERENCES sys_user(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX ix_session_user ON auth_session(user_id);
CREATE INDEX ix_session_expires ON auth_session(expires_at);

-- -----------------------------------------------------------------------------
-- 3. lab_equipment
-- -----------------------------------------------------------------------------
CREATE TABLE lab_equipment (
    equipment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(100) NOT NULL,
    location VARCHAR(100) NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
    CONSTRAINT uk_equipment_code UNIQUE (code),
    CONSTRAINT ck_equipment_status CHECK (status IN ('AVAILABLE', 'MAINTENANCE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -----------------------------------------------------------------------------
-- 4. lab_reservation
-- active_slot 为 VIRTUAL 生成列：
--   PENDING / APPROVED → slot_start
--   其他状态          → NULL
-- 唯一索引 uk_reservation_active_slot 防止同一设备同一时段被重复占用；
-- 多个 NULL 不冲突，因此 CANCELLED/REJECTED/EXPIRED 自动释放时段。
-- -----------------------------------------------------------------------------
CREATE TABLE lab_reservation (
    reservation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    equipment_id BIGINT NOT NULL,
    slot_start TIMESTAMP(6) NOT NULL,
    slot_end TIMESTAMP(6) NOT NULL,
    purpose VARCHAR(200) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    review_reason VARCHAR(200),
    reviewed_by BIGINT,
    reviewed_at TIMESTAMP(6),
    cancelled_at TIMESTAMP(6),
    active_slot TIMESTAMP(6) GENERATED ALWAYS AS
        (CASE WHEN status IN ('PENDING', 'APPROVED') THEN slot_start ELSE NULL END),
    CONSTRAINT uk_reservation_active_slot UNIQUE (equipment_id, active_slot),
    CONSTRAINT fk_reservation_equipment
        FOREIGN KEY (equipment_id) REFERENCES lab_equipment(equipment_id),
    CONSTRAINT fk_reservation_user
        FOREIGN KEY (user_id) REFERENCES sys_user(user_id),
    CONSTRAINT fk_reservation_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES sys_user(user_id),
    CONSTRAINT ck_reservation_status
        CHECK (status IN ('PENDING', 'APPROVED', 'CANCELLED', 'REJECTED', 'EXPIRED')),
    CONSTRAINT ck_reservation_interval
        CHECK (slot_end > slot_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE INDEX ix_reservation_equipment_time
    ON lab_reservation(equipment_id, slot_start);

-- =============================================================================
-- 结构核验（只读）
-- =============================================================================

-- 1. 四张表必须存在且为 InnoDB
SELECT TABLE_NAME, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME IN ('sys_user', 'auth_session', 'lab_equipment', 'lab_reservation')
ORDER BY TABLE_NAME;

-- 2. CHECK 约束
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM information_schema.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance'
ORDER BY CONSTRAINT_NAME;

-- 3. active_slot 生成列
SELECT COLUMN_NAME, DATA_TYPE, EXTRA, GENERATION_EXPRESSION
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME = 'lab_reservation'
  AND COLUMN_NAME = 'active_slot';

-- 4. 索引
SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE, SEQ_IN_INDEX, COLUMN_NAME
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX;

-- 5. 外键
SELECT CONSTRAINT_NAME, TABLE_NAME, REFERENCED_TABLE_NAME
FROM information_schema.REFERENTIAL_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance'
ORDER BY TABLE_NAME, CONSTRAINT_NAME;

-- 6. 不得存在 flyway_schema_history（期望 0 行）
SELECT TABLE_NAME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME = 'flyway_schema_history';
