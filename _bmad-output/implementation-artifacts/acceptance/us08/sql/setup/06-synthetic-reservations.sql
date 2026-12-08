-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 写入（最小合成预约）
-- MySQL 兼容: 8.0.16+ / 8.1.x / 8.4.x；不支持 MariaDB
-- 用途:
--   900001  DB1/DB2：active_slot 释放与取消后重新预约
--   900030  DB4：InnoDB 死锁与回滚
--   900060  DB3：Connector/J UTC 往返
-- 说明:
--   1. 只创建 3 条未来 PENDING，不创建 ballast、不创建 101 条批量数据
--   2. DB2 与浏览器产生的预约 ID 以 API/页面返回为准
--   3. 不引用真实用户、真实设备，不引用 reservation_id=109、110
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话
SET SESSION time_zone = '+00:00';

-- MySQL 版本 Guard：最低 8.0.16（CHECK 真正生效）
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

-- 前置 Guard：用户与设备存在
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.sys_user
           WHERE user_id = 900001) = 1,
          1, EXP(710)) AS user_guard;

SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_equipment
           WHERE equipment_id IN (900001, 900005, 900010)) = 3,
          1, EXP(710)) AS equipment_guard;

-- 预约区间必须为空，防止重复执行
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id BETWEEN 900001 AND 900100) = 0,
          1, EXP(710)) AS reservation_range_guard;

-- 时间基线：单次读取
SET @now_utc = UTC_TIMESTAMP(6);
SET @shanghai_now = CONVERT_TZ(@now_utc, '+00:00', '+08:00');
SET @sh_hour = DATE_FORMAT(@shanghai_now, '%Y-%m-%d %H:00:00');

SET @sh_next_half = IF(MINUTE(@shanghai_now) < 30,
    DATE_ADD(@sh_hour, INTERVAL 30 MINUTE),
    DATE_ADD(@sh_hour, INTERVAL 60 MINUTE));

-- 900001：明天上海 :30
SET @slot_m01 = CONVERT_TZ(
  DATE_ADD(DATE_ADD(@sh_hour, INTERVAL 1 DAY), INTERVAL 30 MINUTE),
  '+08:00', '+00:00');

-- 900030：下一个上海半点 + 2 小时
SET @slot_m05 = CONVERT_TZ(
  DATE_ADD(@sh_next_half, INTERVAL 120 MINUTE),
  '+08:00', '+00:00');

-- 900060：下一个上海半点 + 3 小时
SET @slot_m11 = CONVERT_TZ(
  DATE_ADD(@sh_next_half, INTERVAL 180 MINUTE),
  '+08:00', '+00:00');

START TRANSACTION;

INSERT INTO lab_share_acceptance.lab_reservation
  (reservation_id, user_id, equipment_id, slot_start, slot_end, purpose, status,
   review_reason, reviewed_by, reviewed_at, cancelled_at)
VALUES
  (900001, 900001, 900001, @slot_m01, DATE_ADD(@slot_m01, INTERVAL 30 MINUTE),
   'DB1/DB2 active_slot 与重新预约', 'PENDING', NULL, NULL, NULL, NULL),
  (900030, 900001, 900005, @slot_m05, DATE_ADD(@slot_m05, INTERVAL 30 MINUTE),
   'DB4 InnoDB 死锁', 'PENDING', NULL, NULL, NULL, NULL),
  (900060, 900001, 900010, @slot_m11, DATE_ADD(@slot_m11, INTERVAL 30 MINUTE),
   'DB3 Connector/J UTC', 'PENDING', NULL, NULL, NULL, NULL);

-- 提交前 Guard：三条预约必须均为未来时段
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id IN (900001, 900030, 900060)
             AND slot_start <= @now_utc) = 0,
          1, EXP(710)) AS future_guard;

-- 提交前 Guard：slot_end 必须恰好为 slot_start + 30 分钟
SELECT IF((SELECT COUNT(*) FROM lab_share_acceptance.lab_reservation
           WHERE reservation_id IN (900001, 900030, 900060)
             AND slot_end <> DATE_ADD(slot_start, INTERVAL 30 MINUTE)) = 0,
          1, EXP(710)) AS interval_guard;

COMMIT;

-- =============================================================================
-- 核验（期望：3 / 3 / 0 / 0 / 0 / 0）
-- =============================================================================

-- 三个预约的 UTC 与上海时间：必须记录到验收证据
SELECT reservation_id,
       slot_start AS slot_start_utc,
       CONVERT_TZ(slot_start, '+00:00', '+08:00') AS slot_start_shanghai,
       slot_end AS slot_end_utc,
       CONVERT_TZ(slot_end, '+00:00', '+08:00') AS slot_end_shanghai
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (900001, 900030, 900060)
ORDER BY reservation_id;

SELECT COUNT(*) AS total
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (900001, 900030, 900060);

SELECT COUNT(*) AS pending
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (900001, 900030, 900060)
  AND status = 'PENDING';

SELECT COUNT(*) AS slot_end_mismatch
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (900001, 900030, 900060)
  AND slot_end <> DATE_ADD(slot_start, INTERVAL 30 MINUTE);

SELECT COUNT(*) AS not_future
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (900001, 900030, 900060)
  AND slot_start <= @now_utc;

SELECT equipment_id, slot_start, COUNT(*) AS duplicate_count
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (900001, 900030, 900060)
  AND status IN ('PENDING', 'APPROVED')
GROUP BY equipment_id, slot_start
HAVING COUNT(*) > 1;

SELECT COUNT(*) AS orphan_users
FROM lab_share_acceptance.lab_reservation r
LEFT JOIN lab_share_acceptance.sys_user u ON u.user_id = r.user_id
WHERE r.reservation_id IN (900001, 900030, 900060) AND u.user_id IS NULL;
