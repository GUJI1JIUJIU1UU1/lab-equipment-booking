-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 写入（最小合成设备）
-- 前置: 02-schema-check.sql 通过
-- 安全边界:
--   1. 仅写入 lab_share_acceptance.lab_equipment
--   2. 固定 ID 900001、900005、900010
--   3. 编号 ACC-EQ-01、ACC-EQ-05、ACC-EQ-10
--   4. 不引用真实设备
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

START TRANSACTION;

INSERT INTO lab_share_acceptance.lab_equipment
  (equipment_id, code, name, location, description, status)
VALUES
  (900001, 'ACC-EQ-01', 'ACC-设备01', 'ACC-LAB-01', 'US-08 验收合成设备', 'AVAILABLE'),
  (900005, 'ACC-EQ-05', 'ACC-设备05', 'ACC-LAB-02', 'US-08 验收合成设备', 'AVAILABLE'),
  (900010, 'ACC-EQ-10', 'ACC-设备10', 'ACC-LAB-03', 'US-08 验收合成设备', 'AVAILABLE');

COMMIT;

-- 核验：应为 3 行，全部 AVAILABLE
SELECT equipment_id, code, name, status
FROM lab_share_acceptance.lab_equipment
WHERE equipment_id IN (900001, 900005, 900010)
ORDER BY equipment_id;

SELECT COUNT(*) AS synthetic_equipment_count
FROM lab_share_acceptance.lab_equipment
WHERE equipment_id IN (900001, 900005, 900010)
  AND code LIKE 'ACC-EQ-%';
