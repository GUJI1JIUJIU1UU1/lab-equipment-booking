-- =============================================================================
-- US-07 历史预约时间校正（JDBC 方案 C 切换前的数据迁移）
--
-- 背景：
--   切换前 MySQL 会话时区为 SYSTEM(+08:00)，C 模块用 Timestamp.from(Instant)
--   + UTC Calendar 写入 UTC 墙上字面量，导致以下 4 行的 slot_start/slot_end
--   比真实 Instant 早 8 小时（UNIX_TIMESTAMP 少 28800 秒）：
--     81、82、107、108
--   79、80 属于旧写入路径，epoch 本身正确，本次保持不变。
--
-- 前置条件（缺一不可）：
--   1) 后端已停止，避免与 MIGRATION 竞争写入；
--   2) 已按备份方案导出 lab_reservation（至少这 6 行）与全库；
--   3) .env / application.yml 可已切换为方案 C，但后端必须保持停机；
--   4) 本脚本只做数据校正，不改表结构、不执行 Flyway。
--
-- 执行方式（禁止 --force；任一 guard 失败脚本立即中止）：
--   mysql --batch --raw -h <host> -P <port> -u <user> <db> \
--         < scripts/migrations/2026-11-22-us07-reservation-timezone-fix.sql
--
-- 中止机制说明：
--   所有 guard 使用 IF(<条件>, 1, EXP(710))，不带 FROM 子句，不依赖业务表
--   是否返回行（表为空时仍能可靠失败）。条件不成立时触发
--   ERROR 1690 (DOUBLE value is out of range)，mysql 客户端以非 0 退出并停止
--   执行后续语句，未 COMMIT 的事务随连接关闭自动回滚。
--   已在 MySQL 8.1.0 实测：条件成立返回 1；条件不成立抛 1690、退出码 1；
--   其后的 marker 语句不会被执行。
--   禁止在 mysql 客户端加 --force，否则会跳过错误继续执行。
-- =============================================================================

-- 迁移连接显式使用 UTC 会话，避免依赖服务器默认时区
SET SESSION time_zone = '+00:00';

-- 0.1) 会话时区校验：必须为 +00:00，否则中止（不依赖业务表返回行）
SELECT IF(@@session.time_zone = '+00:00', 1, EXP(710)) AS guard_session_tz;

-- 0) 迁移前快照（人工核对）
SELECT reservation_id, equipment_id, user_id,
       slot_start, slot_end,
       UNIX_TIMESTAMP(slot_start) AS unix_start,
       UNIX_TIMESTAMP(slot_end)   AS unix_end,
       status, active_slot
FROM lab_reservation
WHERE reservation_id IN (79, 80, 81, 82, 107, 108)
ORDER BY reservation_id;

START TRANSACTION;

-- 1) 记录数 / 归属 / 状态校验：必须恰好 6 行、equipment_id=1、状态 PENDING
--    表为空时 COUNT(*) = 0 ≠ 6，guard 同样触发错误并中止
SELECT IF(
         (SELECT COUNT(*) FROM lab_reservation
          WHERE reservation_id IN (79, 80, 81, 82, 107, 108)
            AND equipment_id = 1
            AND status = 'PENDING') = 6,
         1,
         EXP(710)
       ) AS guard_row_count;

-- 2) 迁移前精确值校验（UTC 会话下的墙上时间）
SELECT IF(
         (SELECT COUNT(*) FROM lab_reservation
          WHERE (reservation_id = 79  AND slot_start = '2026-11-21 08:00:00' AND slot_end = '2026-11-21 08:30:00')
             OR (reservation_id = 80  AND slot_start = '2026-11-21 09:00:00' AND slot_end = '2026-11-21 09:30:00')
             OR (reservation_id = 81  AND slot_start = '2026-11-21 19:30:00' AND slot_end = '2026-11-21 20:00:00')
             OR (reservation_id = 82  AND slot_start = '2026-11-21 18:00:00' AND slot_end = '2026-11-21 18:30:00')
             OR (reservation_id = 107 AND slot_start = '2026-11-21 22:00:00' AND slot_end = '2026-11-21 22:30:00')
             OR (reservation_id = 108 AND slot_start = '2026-11-22 01:00:00' AND slot_end = '2026-11-22 01:30:00')) = 6,
         1,
         EXP(710)
       ) AS guard_expected_values;

-- 3) active_slot 唯一键冲突预检：
--    目标 4 个新槽位不得被其他有效预约占用（active_slot 唯一键为
--    (equipment_id, active_slot)，因此只需检查同设备）。
SELECT IF(
         (SELECT COUNT(*) FROM lab_reservation
          WHERE equipment_id = 1
            AND status IN ('PENDING', 'APPROVED')
            AND slot_start IN ('2026-11-22 02:00:00',
                               '2026-11-22 03:30:00',
                               '2026-11-22 06:00:00',
                               '2026-11-22 09:00:00')
            AND reservation_id NOT IN (81, 82, 107, 108)) = 0,
         1,
         EXP(710)
       ) AS guard_active_slot_conflict;

-- 4) 执行校正：仅对精确匹配的 4 行 +8 小时
--    active_slot 是 GENERATED ALWAYS 虚拟生成列，随 slot_start 自动重算，
--    不得也不需要在 SET 中出现。
UPDATE lab_reservation
SET slot_start = DATE_ADD(slot_start, INTERVAL 8 HOUR),
    slot_end   = DATE_ADD(slot_end,   INTERVAL 8 HOUR)
WHERE (reservation_id = 81  AND slot_start = '2026-11-21 19:30:00' AND slot_end = '2026-11-21 20:00:00' AND equipment_id = 1 AND status = 'PENDING')
   OR (reservation_id = 82  AND slot_start = '2026-11-21 18:00:00' AND slot_end = '2026-11-21 18:30:00' AND equipment_id = 1 AND status = 'PENDING')
   OR (reservation_id = 107 AND slot_start = '2026-11-21 22:00:00' AND slot_end = '2026-11-21 22:30:00' AND equipment_id = 1 AND status = 'PENDING')
   OR (reservation_id = 108 AND slot_start = '2026-11-22 01:00:00' AND slot_end = '2026-11-22 01:30:00' AND equipment_id = 1 AND status = 'PENDING');

SET @affected = ROW_COUNT();

-- 5) 影响行数必须恰为 4
SELECT IF(@affected = 4, 1, EXP(710)) AS guard_affected_rows;

-- 6) 迁移后核对：slot_start / slot_end / UNIX_TIMESTAMP / active_slot
SELECT reservation_id,
       slot_start, slot_end,
       UNIX_TIMESTAMP(slot_start) AS unix_start,
       UNIX_TIMESTAMP(slot_end)   AS unix_end,
       active_slot,
       status
FROM lab_reservation
WHERE reservation_id IN (79, 80, 81, 82, 107, 108)
ORDER BY reservation_id;

-- 7) 迁移后精确值校验：
--    81  -> 2026-11-22 03:30 / 04:00 (unix 1795318200 / 1795318200+1800)
--    82  -> 2026-11-22 02:00 / 02:30 (unix 1795312800)
--    107 -> 2026-11-22 06:00 / 06:30 (unix 1795327200)
--    108 -> 2026-11-22 09:00 / 09:30 (unix 1795338000)
--    79/80 必须保持原值不变；active_slot 必须等于 slot_start
SELECT IF(
         (SELECT COUNT(*) FROM lab_reservation
          WHERE (reservation_id = 81  AND slot_start = '2026-11-22 03:30:00' AND slot_end = '2026-11-22 04:00:00'
                                        AND active_slot = '2026-11-22 03:30:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795318200)
             OR (reservation_id = 82  AND slot_start = '2026-11-22 02:00:00' AND slot_end = '2026-11-22 02:30:00'
                                        AND active_slot = '2026-11-22 02:00:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795312800)
             OR (reservation_id = 107 AND slot_start = '2026-11-22 06:00:00' AND slot_end = '2026-11-22 06:30:00'
                                        AND active_slot = '2026-11-22 06:00:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795327200)
             OR (reservation_id = 108 AND slot_start = '2026-11-22 09:00:00' AND slot_end = '2026-11-22 09:30:00'
                                        AND active_slot = '2026-11-22 09:00:00'
                                        AND UNIX_TIMESTAMP(slot_start) = 1795338000)) = 4
         AND
         (SELECT COUNT(*) FROM lab_reservation
          WHERE (reservation_id = 79 AND slot_start = '2026-11-21 08:00:00' AND slot_end = '2026-11-21 08:30:00')
             OR (reservation_id = 80 AND slot_start = '2026-11-21 09:00:00' AND slot_end = '2026-11-21 09:30:00')) = 2,
         1,
         EXP(710)
       ) AS guard_post_state;

COMMIT;

SELECT 'US-07 timezone data migration COMMITTED' AS result;

-- =============================================================================
-- 回滚方案
-- =============================================================================
-- 完整回滚脚本已独立提取为：
--   scripts/migrations/2026-11-22-us07-reservation-timezone-rollback.sql
-- 该文件包含：UTC 会话校验、事务、仅针对 81/82/107/108 的精确 UPDATE、
-- ROW_COUNT=4 校验、回滚后状态校验与 COMMIT；79/80 不出现在其 WHERE 中。
--
-- A. 尚未 COMMIT（guard 失败、断电、Ctrl+C）：
--    连接关闭时 InnoDB 自动回滚，无需操作；如连接仍在，执行 ROLLBACK;
--
-- B. 已 COMMIT，需要撤销（-8 小时）：
--    执行上述 rollback.sql（禁止 --force）。
--
-- C. 从备份恢复（最可靠）：
--    mysql ... <db> < D:\BMAD_DB_Backup\2026-11-22\lab_reservation_6rows.sql
--    全库备份：D:\BMAD_DB_Backup\2026-11-22\lab_share_full.sql
-- =============================================================================
