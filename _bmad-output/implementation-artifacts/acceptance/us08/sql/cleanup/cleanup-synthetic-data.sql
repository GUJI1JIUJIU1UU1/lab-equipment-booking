-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 写入（精确清理最小合成数据）
-- 前置:
--   1. 自动化测试与 MySQL 专项已记录
--   2. 浏览器 B1-B7 已完成
--   3. manifest 已补齐 DB2 与浏览器产生的动态预约 ID
-- 执行方式: mysql CLI，不带 --force；任一 SQL 错误立即停止
-- 事务规则:
--   1. 所有清零检查位于 COMMIT 之前
--   2. 任一 Guard 失败时 EXP(710) 报错，COMMIT 不会执行，连接关闭后事务回滚
--   3. COMMIT 之后只输出证据，不再决定是否提交
-- 安全边界:
--   1. 预约必须同时满足：在 manifest 白名单中 + equipment_id 属于合成设备白名单
--   2. 禁止 TRUNCATE
--   3. 禁止无 WHERE 的 DELETE
--   4. 不引用 reservation_id=109、110
--   5. 不触碰 lab_share
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 1. 清理前基线
SELECT COUNT(*) AS acc_reservations
FROM lab_share_acceptance.lab_reservation r
JOIN lab_share_acceptance.lab_equipment e ON e.equipment_id = r.equipment_id
WHERE e.code LIKE 'ACC-EQ-%';

SELECT COUNT(*) AS acc_equipment
FROM lab_share_acceptance.lab_equipment
WHERE equipment_id IN (900001, 900005, 900010);

SELECT COUNT(*) AS acc_users
FROM lab_share_acceptance.sys_user
WHERE user_id IN (900001, 900002, 900003);

SELECT COUNT(*) AS acc_sessions
FROM lab_share_acceptance.auth_session s
JOIN lab_share_acceptance.sys_user u ON u.user_id = s.user_id
WHERE u.user_id IN (900001, 900002, 900003);

START TRANSACTION;

-- 2. 合成设备白名单（仅实际创建的 3 台）
CREATE TEMPORARY TABLE cleanup_equipment_ids (
  equipment_id BIGINT NOT NULL PRIMARY KEY
);
INSERT INTO cleanup_equipment_ids (equipment_id) VALUES
  (900001), (900005), (900010);

-- 3. 预约白名单：固定 3 条 + DB2/浏览器动态 ID
CREATE TEMPORARY TABLE cleanup_reservation_ids (
  reservation_id BIGINT NOT NULL PRIMARY KEY
);
INSERT INTO cleanup_reservation_ids (reservation_id) VALUES
  (900001),
  (900030),
  (900060),
  (<M2_API_ID>),
  (<BROWSER_B2_ID>),
  (<BROWSER_B6_ID>);

-- 4. 删除前 Guard

-- 4.1 白名单不得为空
SELECT IF((SELECT COUNT(*) FROM cleanup_reservation_ids) > 0,
          1, EXP(710)) AS manifest_nonempty_guard;

-- 4.2 manifest 预约必须真实存在
SELECT IF((SELECT COUNT(*)
           FROM cleanup_reservation_ids c
           LEFT JOIN lab_share_acceptance.lab_reservation r
             ON r.reservation_id = c.reservation_id
           WHERE r.reservation_id IS NULL) = 0,
          1, EXP(710)) AS manifest_exists_guard;

-- 4.3 每条预约必须属于合成设备
SELECT IF((SELECT COUNT(*)
           FROM cleanup_reservation_ids c
           JOIN lab_share_acceptance.lab_reservation r
             ON r.reservation_id = c.reservation_id
           LEFT JOIN cleanup_equipment_ids e
             ON e.equipment_id = r.equipment_id
           WHERE e.equipment_id IS NULL) = 0,
          1, EXP(710)) AS reservation_equipment_guard;

-- 5. 删除预约
DELETE r
FROM lab_share_acceptance.lab_reservation r
JOIN cleanup_reservation_ids c ON c.reservation_id = r.reservation_id
JOIN cleanup_equipment_ids e ON e.equipment_id = r.equipment_id
WHERE r.reservation_id >= 900000;
SET @deleted_reservations = ROW_COUNT();

-- 5.1 manifest 预约不得残留
SELECT IF((SELECT COUNT(*)
           FROM cleanup_reservation_ids c
           JOIN lab_share_acceptance.lab_reservation r
             ON r.reservation_id = c.reservation_id) = 0,
          1, EXP(710)) AS reservation_cleanup_guard;

-- 6. 删除合成用户会话
DELETE s
FROM lab_share_acceptance.auth_session s
JOIN lab_share_acceptance.sys_user u ON u.user_id = s.user_id
WHERE u.user_id IN (900001, 900002, 900003)
  AND u.user_name IN ('acc_user_a', 'acc_user_b', 'acc_admin');
SET @deleted_sessions = ROW_COUNT();

-- 7. 删除合成设备
DELETE FROM lab_share_acceptance.lab_equipment
WHERE equipment_id IN (SELECT equipment_id FROM cleanup_equipment_ids)
  AND code LIKE 'ACC-EQ-%';
SET @deleted_equipment = ROW_COUNT();

-- 8. 删除合成用户
DELETE FROM lab_share_acceptance.sys_user
WHERE user_id IN (900001, 900002, 900003)
  AND user_name IN ('acc_user_a', 'acc_user_b', 'acc_admin');
SET @deleted_users = ROW_COUNT();

-- 9. COMMIT 前五项清零检查
SELECT IF(
  (SELECT COUNT(*)
     FROM lab_share_acceptance.lab_reservation r
     JOIN cleanup_equipment_ids e ON e.equipment_id = r.equipment_id) = 0
  AND
  (SELECT COUNT(*)
     FROM cleanup_reservation_ids c
     JOIN lab_share_acceptance.lab_reservation r
       ON r.reservation_id = c.reservation_id) = 0
  AND
  (SELECT COUNT(*)
     FROM lab_share_acceptance.lab_equipment
     WHERE equipment_id IN (SELECT equipment_id FROM cleanup_equipment_ids)) = 0
  AND
  (SELECT COUNT(*)
     FROM lab_share_acceptance.sys_user
     WHERE user_id IN (900001, 900002, 900003)) = 0
  AND
  (SELECT COUNT(*)
     FROM lab_share_acceptance.auth_session
     WHERE user_id IN (900001, 900002, 900003)) = 0,
  1, EXP(710)
) AS pre_commit_zero_guard;

-- 10. 全部 Guard 通过后提交
COMMIT;

-- 11. 提交后证据输出（不参与提交判定）
SELECT @deleted_reservations AS deleted_reservations,
       @deleted_sessions AS deleted_sessions,
       @deleted_equipment AS deleted_equipment,
       @deleted_users AS deleted_users;

SELECT COUNT(*) AS remaining_acc_reservations
FROM lab_share_acceptance.lab_reservation r
JOIN lab_share_acceptance.lab_equipment e ON e.equipment_id = r.equipment_id
WHERE e.code LIKE 'ACC-EQ-%';

SELECT COUNT(*) AS remaining_manifest_reservations
FROM cleanup_reservation_ids c
JOIN lab_share_acceptance.lab_reservation r
  ON r.reservation_id = c.reservation_id;

SELECT COUNT(*) AS remaining_acc_equipment
FROM lab_share_acceptance.lab_equipment
WHERE equipment_id IN (900001, 900005, 900010);

SELECT COUNT(*) AS remaining_acc_users
FROM lab_share_acceptance.sys_user
WHERE user_id IN (900001, 900002, 900003);

SELECT COUNT(*) AS remaining_acc_sessions
FROM lab_share_acceptance.auth_session
WHERE user_id IN (900001, 900002, 900003);

DROP TEMPORARY TABLE IF EXISTS cleanup_reservation_ids;
DROP TEMPORARY TABLE IF EXISTS cleanup_equipment_ids;

-- 12. 若第 9 步 Guard 失败：
--     COMMIT 未执行，客户端报错退出，连接关闭后事务回滚；
--     必须人工核对 manifest，补齐浏览器/DB2 动态 ID 后重新执行；
--     不得改用 TRUNCATE、范围删除或无条件 DELETE。
