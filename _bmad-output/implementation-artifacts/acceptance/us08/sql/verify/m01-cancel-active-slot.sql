-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M1 取消后 active_slot 释放
-- 参数: @m1_id 来自 manifest
-- 前置: 用户 A 已通过 API 取消未来的 PENDING 或 APPROVED 预约，HTTP 200
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间显示与应用一致
SET SESSION time_zone = '+00:00';

SET @m1_id = <M1_RESERVATION_ID>;

SELECT reservation_id, user_id, equipment_id, status, slot_start, slot_end,
       cancelled_at, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m1_id;

-- PASS:
--   status = 'CANCELLED'
--   cancelled_at IS NOT NULL
--   active_slot IS NULL
-- FAIL:
--   任一条不满足；或查不到记录
