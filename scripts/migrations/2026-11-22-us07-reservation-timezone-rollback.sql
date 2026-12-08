-- =============================================================================
-- US-07 历史预约时间回滚脚本
--
-- 用途：
--   仅用于撤销 2026-11-22-us07-reservation-timezone-fix.sql 对
--   reservation_id 81、82、107、108 四行执行的 +8 小时修正。
--   79、80 永远不出现在本文件的 UPDATE WHERE 中。
--
-- 前置条件（缺一不可）：
--   1) 后端已停止；
--   2) 已完成备份：D:\BMAD_DB_Backup\2026-11-22\lab_reservation_6rows.sql
--      以及全库备份 D:\BMAD_DB_Backup\2026-11-22\lab_share_full.sql；
--   3) 仅当主迁移已经 COMMIT 且确需撤销时执行。
--
-- 执行方式（禁止 --force；任一 guard 失败脚本立即中止）：
--   mysql --batch --raw -h <host> -P <port> -u <user> <db> \
--         < scripts/migrations/2026-11-22-us07-reservation-timezone-rollback.sql
--
-- 中止机制：
--   所有 guard 使用 IF(<条件>, 1, EXP(710))，不带 FROM 子句，不依赖业务表
--   是否返回行。条件不成立时触发 ERROR 1690 (DOUBLE value is out of range)，
--   mysql 客户端以非 0 退出并停止执行后续语句，未 COMMIT 的事务随连接关闭
--   自动回滚。已在 MySQL 8.1.0 实测：条件成立返回 1；条件不成立抛 1690、
--   退出码 1；其后的 marker 语句不会被执行。
--   禁止在 mysql 客户端加 --force，否则会跳过错误继续执行。
-- =============================================================================

-- 回滚连接显式使用 UTC 会话
SET SESSION time_zone = '+00:00';

-- 会话时区校验：必须为 +00:00，否则中止
SELECT IF(@@session.time_zone = '+00:00', 1, EXP(710)) AS guard_session_tz;

START TRANSACTION;

-- 仅匹配 81、82、107、108 的迁移后值，同时回退 slot_start 与 slot_end
-- active_slot 为 GENERATED ALWAYS 生成列，随 slot_start 自动重算
UPDATE lab_reservation
SET slot_start = DATE_SUB(slot_start, INTERVAL 8 HOUR),
    slot_end   = DATE_SUB(slot_end,   INTERVAL 8 HOUR)
WHERE (reservation_id = 81  AND slot_start = '2026-11-22 03:30:00' AND slot_end = '2026-11-22 04:00:00' AND equipment_id = 1 AND status = 'PENDING')
   OR (reservation_id = 82  AND slot_start = '2026-11-22 02:00:00' AND slot_end = '2026-11-22 02:30:00' AND equipment_id = 1 AND status = 'PENDING')
   OR (reservation_id = 107 AND slot_start = '2026-11-22 06:00:00' AND slot_end = '2026-11-22 06:30:00' AND equipment_id = 1 AND status = 'PENDING')
   OR (reservation_id = 108 AND slot_start = '2026-11-22 09:00:00' AND slot_end = '2026-11-22 09:30:00' AND equipment_id = 1 AND status = 'PENDING');

SET @rollback_rows = ROW_COUNT();

-- 影响行数必须恰为 4，否则中止
SELECT IF(@rollback_rows = 4, 1, EXP(710)) AS guard_rollback_rows;

-- 回滚后精确校验：
--   4 行恢复原值，active_slot 自动重算为原 slot_start，
--   UNIX_TIMESTAMP 恢复原 epoch，79/80 必须不受影响
SELECT IF(
         (SELECT COUNT(*) FROM lab_reservation
          WHERE (reservation_id = 81  AND slot_start = '2026-11-21 19:30:00' AND slot_end = '2026-11-21 20:00:00'
                                        AND active_slot = '2026-11-21 19:30:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795289400)
             OR (reservation_id = 82  AND slot_start = '2026-11-21 18:00:00' AND slot_end = '2026-11-21 18:30:00'
                                        AND active_slot = '2026-11-21 18:00:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795284000)
             OR (reservation_id = 107 AND slot_start = '2026-11-21 22:00:00' AND slot_end = '2026-11-21 22:30:00'
                                        AND active_slot = '2026-11-21 22:00:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795298400)
             OR (reservation_id = 108 AND slot_start = '2026-11-22 01:00:00' AND slot_end = '2026-11-22 01:30:00'
                                        AND active_slot = '2026-11-22 01:00:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795309200)) = 4
         AND
         (SELECT COUNT(*) FROM lab_reservation
          WHERE (reservation_id = 79 AND slot_start = '2026-11-21 08:00:00' AND slot_end = '2026-11-21 08:30:00')
             OR (reservation_id = 80 AND slot_start = '2026-11-21 09:00:00' AND slot_end = '2026-11-21 09:30:00')) = 2,
         1,
         EXP(710)
       ) AS guard_rollback_state;

COMMIT;

SELECT 'US-07 timezone data migration ROLLED BACK' AS result;
