-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M3 10 个连接并发取消同一预约
-- 参数: @m3_id 来自 manifest
-- 前置: 10 个独立连接同时发起取消，全部应返回 200
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间显示与应用一致
SET SESSION time_zone = '+00:00';

SET @m3_id = <M3_RESERVATION_ID>;

-- 1. 最终状态
SELECT reservation_id, status, cancelled_at, active_slot, slot_start
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m3_id;

-- 2. cancelled_at 唯一值数量（应为 1）
SELECT COUNT(DISTINCT cancelled_at) AS distinct_cancelled_at,
       COUNT(*) AS row_count
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m3_id;

-- 3. 可选：由 DBA 只读监控会话统计实际 UPDATE 次数
-- SHOW GLOBAL STATUS LIKE 'Com_update';
-- 或在验收窗口开启 general_log 后统计：
-- SELECT COUNT(*) FROM mysql.general_log
--  WHERE argument LIKE 'UPDATE lab_reservation%status=''CANCELLED''%';
-- 注意：general_log 需 DBA 权限，lab_acc 不得开启。

-- PASS:
--   status='CANCELLED'；active_slot IS NULL；distinct_cancelled_at=1
--   10 条 HTTP 均为 200（1 次真实转换，其余幂等）
-- FAIL:
--   出现 5xx；cancelled_at 被多次改写；状态非 CANCELLED；active_slot 残留
