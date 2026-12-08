-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M2 取消后重新预约同一时段
-- 参数:
--   @m2_new_id  = API 创建响应中的 data.reservationId
--                 （禁止假设 AUTO_INCREMENT，例如不得写死 900002）
--   @m2_source_id = M1 中已取消的原预约 ID
--   @m2_slot_start = 原预约的 slot_start（UTC）
-- 前置: 创建接口 HTTP 200
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间显示与应用一致
SET SESSION time_zone = '+00:00';

SET @m2_new_id     = <API_RESPONSE_RESERVATION_ID>;
SET @m2_source_id  = <M1_RESERVATION_ID>;
SET @m2_slot_start = '<M1_SLOT_START_UTC>';

-- 1. 按 API 返回的 ID 核验新记录
SELECT reservation_id, user_id, equipment_id, status, slot_start, slot_end,
       cancelled_at, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m2_new_id;

-- 2. 核验原记录仍为 CANCELLED
SELECT reservation_id, status, cancelled_at, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m2_source_id;

-- 3. 同一设备同一时段的有效占用应恰好 1 条
SELECT COUNT(*) AS active_occupations
FROM lab_share_acceptance.lab_reservation
WHERE status IN ('PENDING', 'APPROVED')
  AND equipment_id = (
    SELECT equipment_id FROM lab_share_acceptance.lab_reservation
    WHERE reservation_id = @m2_new_id
  )
  AND slot_start = @m2_slot_start;

-- PASS:
--   @m2_new_id 存在且 status='PENDING'
--   @m2_new_id 的 slot_start = @m2_slot_start，active_slot = slot_start
--   原记录仍为 CANCELLED
--   active_occupations = 1
-- FAIL:
--   使用猜测 ID 查不到记录；新记录未创建；出现两条有效占用
