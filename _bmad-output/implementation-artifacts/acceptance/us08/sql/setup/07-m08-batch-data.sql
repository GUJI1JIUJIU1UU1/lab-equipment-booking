-- =============================================================================
-- 保留参考：最终验收不执行本脚本。
-- M8 的 101 条分批过期已由 H2 ReservationIntegrationTest 覆盖。
-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 写入（仅 M8 的 101 条到期 PENDING）
-- MySQL 兼容: 8.0.19+（INSERT ... WITH RECURSIVE）
-- 执行时机（必须最后执行 M8）:
--   1. M1-M7、M9-M12 全部完成
--   2. 验收应用已停止
--   3. 本脚本执行后，先启动轮询监控，再重新启动验收应用
-- 前置:
--   1. 03/04 已执行（用户 900001、设备 900006/900007 存在）
--   2. 900100-900200 区间为空
--   3. 不存在其他已到期的 PENDING（避免定时任务与 M8 混批）
-- 安全边界:
--   1. 仅写入 lab_share_acceptance.lab_reservation
--   2. 不引用真实用户、真实设备
--   3. 不引用 reservation_id=109、110
--   4. 所有时间为 UTC，slot_end = slot_start + 30 分钟
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话
SET SESSION time_zone = '+00:00';

-- MySQL 版本 Guard：INSERT ... WITH RECURSIVE 需要 8.0.19+
SET @v_major = CAST(SUBSTRING_INDEX(VERSION(), '.', 1) AS UNSIGNED);
SET @v_minor = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(VERSION(), '.', 2), '.', -1) AS UNSIGNED);
SET @v_patch = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(VERSION(), '.', 3), '.', -1) AS UNSIGNED);

SELECT IF(
  @v_major > 8 OR
  (@v_major = 8 AND @v_minor > 0) OR
  (@v_major = 8 AND @v_minor = 0 AND @v_patch >= 19),
  1, EXP(710)
) AS mysql8019_guard;

-- 仅支持 Oracle MySQL；MariaDB 必须停止
SELECT IF(VERSION() NOT LIKE '%MariaDB%', 1, EXP(710)) AS mysql_only_guard;

-- 前置 Guard：用户与设备必须存在
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.sys_user
           WHERE user_id = 900001) = 1,
          1, EXP(710)) AS user_guard;

SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_equipment
           WHERE equipment_id IN (900006, 900007)) = 2,
          1, EXP(710)) AS equipment_guard;

-- M8 区间必须为空，防止重复执行
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id BETWEEN 900100 AND 900200) = 0,
          1, EXP(710)) AS m8_range_empty_guard;

SET @now_utc = UTC_TIMESTAMP(6);
SET @base_m8 = DATE_SUB(@now_utc, INTERVAL 400 DAY);

-- 其他到期 PENDING Guard：避免定时任务同时处理非 M8 记录
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE status = 'PENDING'
             AND slot_start <= @now_utc
             AND reservation_id NOT BETWEEN 900100 AND 900200) = 0,
          1, EXP(710)) AS no_other_due_pending_guard;

START TRANSACTION;

-- 101 条已开始的 PENDING（900100-900200）
-- 设备 900006/900007 交替，槽位互不重复
-- slot_end 一律由 slot_start + 30 分钟生成
INSERT INTO lab_share_acceptance.lab_reservation
  (reservation_id, user_id, equipment_id, slot_start, slot_end, purpose, status,
   review_reason, reviewed_by, reviewed_at, cancelled_at)
WITH RECURSIVE seq(n) AS (
  SELECT 0
  UNION ALL
  SELECT n + 1 FROM seq WHERE n < 100
),
slots AS (
  SELECT
    900100 + n AS reservation_id,
    IF(MOD(n, 2) = 0, 900006, 900007) AS equipment_id,
    DATE_ADD(@base_m8, INTERVAL (n * 30) MINUTE) AS slot_start,
    n
  FROM seq
)
SELECT reservation_id,
       900001,
       equipment_id,
       slot_start,
       DATE_ADD(slot_start, INTERVAL 30 MINUTE),
       CONCAT('M8 到期PENDING-', LPAD(n + 1, 3, '0')),
       'PENDING',
       NULL, NULL, NULL, NULL
FROM slots;

-- =============================================================================
-- COMMIT 前 Guard：任一失败即 EXP(710)，COMMIT 不会执行，事务回滚
-- =============================================================================

-- 1. M8 预约总数必须等于 101
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id BETWEEN 900100 AND 900200) = 101,
          1, EXP(710)) AS m8_total_guard;

-- 2. PENDING 数量必须等于 101
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id BETWEEN 900100 AND 900200
             AND status = 'PENDING') = 101,
          1, EXP(710)) AS m8_pending_guard;

-- 3. 已开始预约数量必须等于 101
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id BETWEEN 900100 AND 900200
             AND slot_start <= @now_utc) = 101,
          1, EXP(710)) AS m8_started_guard;

-- 4. slot_end 与 slot_start 必须恰好相差 30 分钟
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id BETWEEN 900100 AND 900200
             AND slot_end <> DATE_ADD(slot_start, INTERVAL 30 MINUTE)) = 0,
          1, EXP(710)) AS m8_slot_interval_guard;

-- 5. 不存在重复的有效预约时段
SELECT IF((SELECT COUNT(*) FROM (
             SELECT equipment_id, slot_start
             FROM lab_share_acceptance.lab_reservation
             WHERE reservation_id BETWEEN 900100 AND 900200
               AND status IN ('PENDING', 'APPROVED')
             GROUP BY equipment_id, slot_start
             HAVING COUNT(*) > 1
           ) AS duplicates) = 0,
          1, EXP(710)) AS m8_slot_unique_guard;

-- 6. 不存在其他到期 PENDING 预约
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE status = 'PENDING'
             AND slot_start <= @now_utc
             AND reservation_id NOT BETWEEN 900100 AND 900200) = 0,
          1, EXP(710)) AS m8_no_other_due_pending_guard;

-- 全部 Guard 通过后才允许提交
COMMIT;

-- =============================================================================
-- COMMIT 后只读证据输出（不参与提交判定）
-- =============================================================================

SELECT COUNT(*) AS m8_total
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200;

SELECT COUNT(*) AS m8_pending
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200
  AND status = 'PENDING';

SELECT COUNT(*) AS m8_not_started
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200
  AND slot_start > @now_utc;

SELECT COUNT(*) AS slot_end_mismatch
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200
  AND slot_end <> DATE_ADD(slot_start, INTERVAL 30 MINUTE);

SELECT equipment_id, slot_start, COUNT(*) AS duplicate_count
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200
  AND status IN ('PENDING', 'APPROVED')
GROUP BY equipment_id, slot_start
HAVING COUNT(*) > 1;

SELECT COUNT(*) AS other_due_pending
FROM lab_share_acceptance.lab_reservation
WHERE status = 'PENDING'
  AND slot_start <= @now_utc
  AND reservation_id NOT BETWEEN 900100 AND 900200;

SELECT COUNT(*) AS orphan_users
FROM lab_share_acceptance.lab_reservation r
LEFT JOIN lab_share_acceptance.sys_user u ON u.user_id = r.user_id
WHERE r.reservation_id BETWEEN 900100 AND 900200 AND u.user_id IS NULL;
