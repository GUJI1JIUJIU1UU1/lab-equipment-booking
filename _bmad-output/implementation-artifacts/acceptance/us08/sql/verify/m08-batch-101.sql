-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M8 101 条过期预约，验证 100 + 1 分批
-- 前置:
--   1. 预约 ID 900100-900200 共 101 条，均为已开始的 PENDING
--   2. 验收库内无其他到期 PENDING
--   3. 只运行一个验收应用实例，定时任务 fixedDelay=60s
-- 执行方式: 每 0.5-1 秒重复执行第 1 段，直到 101 条全部 EXPIRED 或超时
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间比较与应用一致
SET SESSION time_zone = '+00:00';

-- 1. 轮询快照（写入 results/m8-batch-polling-template.csv）
SELECT UTC_TIMESTAMP(6) AS sampled_at_utc,
       SUM(status = 'EXPIRED') AS expired_count,
       SUM(status = 'PENDING') AS pending_count,
       COUNT(*) AS total_count
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200;

-- 2. 最终汇总
SELECT status, COUNT(*) AS row_count
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200
GROUP BY status;

-- 3. active_slot 应全部释放
SELECT COUNT(*) AS remaining_active_slots
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id BETWEEN 900100 AND 900200
  AND active_slot IS NOT NULL;

-- PASS:
--   第一轮后 expired_count = 100，pending_count = 1
--   下一轮（约 60 秒后）expired_count = 101，pending_count = 0
--   remaining_active_slots = 0
-- FAIL:
--   首轮一次处理 101 条（突破批上限）
--   长期停留在 100 条
--   已 EXPIRED 记录被重复改写
