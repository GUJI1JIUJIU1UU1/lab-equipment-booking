-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读结构验证
-- 测试: M12 五种状态 CHECK、active_slot 生成列、唯一索引
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话
SET SESSION time_zone = '+00:00';

-- 1. 预约状态 CHECK
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM information_schema.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance'
  AND CONSTRAINT_NAME = 'ck_reservation_status';

-- 2. active_slot 生成列
SELECT COLUMN_NAME, EXTRA, GENERATION_EXPRESSION
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME = 'lab_reservation'
  AND COLUMN_NAME = 'active_slot';

-- 3. 唯一索引
SELECT INDEX_NAME, NON_UNIQUE, SEQ_IN_INDEX, COLUMN_NAME
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = 'lab_share_acceptance'
  AND TABLE_NAME = 'lab_reservation'
  AND INDEX_NAME = 'uk_reservation_active_slot'
ORDER BY SEQ_IN_INDEX;

-- 4. 时段区间 CHECK
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM information_schema.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance'
  AND CONSTRAINT_NAME = 'ck_reservation_interval';

-- 5. 设备状态 CHECK
SELECT CONSTRAINT_NAME, CHECK_CLAUSE
FROM information_schema.CHECK_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'lab_share_acceptance'
  AND CONSTRAINT_NAME = 'ck_equipment_status';

-- PASS:
--   ck_reservation_status 仅包含 PENDING/APPROVED/CANCELLED/REJECTED/EXPIRED
--   active_slot 的 GENERATION_EXPRESSION 为
--     (case when (`status` in (_utf8mb4'PENDING',_utf8mb4'APPROVED'))
--      then `slot_start` else NULL end)
--   uk_reservation_active_slot 的 NON_UNIQUE=0，列为 (equipment_id, active_slot)
--   ck_reservation_interval 为 slot_end > slot_start
-- FAIL:
--   出现第六种状态；生成列或唯一索引缺失/定义不同
