-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M10 US-07 创建预约与冲突控制回归
-- 参数:
--   @m10_equipment_id = 合成设备 ID
--   @m10_slot_start   = 测试时段（UTC）
--   @m10_created_id   = 创建接口返回的 data.reservationId
--                        （禁止假设 AUTO_INCREMENT）
-- 前置:
--   1. 用户 A 创建 -> 200
--   2. 同设备同用户再次创建 -> 409 SLOT_CONFLICT
--   3. 管理员创建 -> 403
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间显示与应用一致
SET SESSION time_zone = '+00:00';

SET @m10_equipment_id = <M10_EQUIPMENT_ID>;
SET @m10_slot_start   = '<M10_SLOT_START_UTC>';
SET @m10_created_id   = <API_RESPONSE_RESERVATION_ID>;

-- 1. API 返回的创建记录
SELECT reservation_id, user_id, equipment_id, status, slot_start, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m10_created_id;

-- 2. 同一设备同一时段的有效占用数（唯一索引应保证为 1）
SELECT COUNT(*) AS active_occupations
FROM lab_share_acceptance.lab_reservation
WHERE equipment_id = @m10_equipment_id
  AND slot_start = @m10_slot_start
  AND status IN ('PENDING', 'APPROVED');

-- 3. 该时段所有记录（应只有 1 条）
SELECT reservation_id, user_id, status, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE equipment_id = @m10_equipment_id
  AND slot_start = @m10_slot_start;

-- PASS:
--   创建返回 200，@m10_created_id 存在且 status='PENDING'
--   重复创建返回 409 且 bizCode=SLOT_CONFLICT
--   管理员创建返回 403
--   active_occupations = 1
-- FAIL:
--   出现两条有效占用；唯一索引未生效；管理员创建成功；状态码不符
