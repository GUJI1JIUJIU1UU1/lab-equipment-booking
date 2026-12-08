-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读核验（DB4 死锁与回滚）
-- 前置: 按 results/m5-deadlock-procedure.md 执行完成
-- 不执行任何写入；本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

SET @m5_id = <M5_RESERVATION_ID>;

-- 死锁日志：确认被回滚的线程是否为应用线程
SHOW ENGINE INNODB STATUS;

-- 当前事务：确认 T1 已消失、T2 为新事务
SELECT trx_id, trx_mysql_thread_id, trx_state, trx_started,
       trx_rows_locked, trx_rows_modified
FROM information_schema.INNODB_TRX
ORDER BY trx_started;

-- 最终状态与部分写入检查
SELECT reservation_id, status, cancelled_at, active_slot, purpose,
       purpose LIKE '%#%' AS has_partial_marker
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m5_id;

-- PASS:
--   1. 死锁日志中被回滚的 thread id = 应用线程
--   2. T1 已从 INNODB_TRX 消失，应用使用新的 T2
--   3. HTTP 200
--   4. status = CANCELLED
--   5. cancelled_at 非空且只有一个值
--   6. active_slot IS NULL
--   7. has_partial_marker = 0
-- INCONCLUSIVE: 被回滚的是手工会话；不得记 PASS，需重试。
