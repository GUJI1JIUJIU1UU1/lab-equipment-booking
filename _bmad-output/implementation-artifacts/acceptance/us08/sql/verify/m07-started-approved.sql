-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M7 已开始 APPROVED 保持 APPROVED，返回 STARTED_CONFLICT
-- 参数: @m7_id 来自 manifest
-- 前置: 取消请求返回 409，bizCode=STARTED_CONFLICT
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间比较与应用一致
SET SESSION time_zone = '+00:00';

SET @m7_id = <M7_RESERVATION_ID>;

SELECT reservation_id, status, slot_start, cancelled_at, active_slot,
       UTC_TIMESTAMP(6) AS now_utc
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m7_id;

-- PASS:
--   status = 'APPROVED'
--   slot_start <= now_utc
--   cancelled_at IS NULL
--   active_slot = slot_start（未被释放）
--   HTTP 409 且 bizCode=STARTED_CONFLICT
-- FAIL:
--   状态变为 CANCELLED/EXPIRED；active_slot 被清空；cancelled_at 被写入；返回 200
