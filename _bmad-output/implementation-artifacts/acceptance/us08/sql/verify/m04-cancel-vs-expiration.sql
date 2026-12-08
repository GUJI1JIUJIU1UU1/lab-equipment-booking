-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M4 取消与过期任务竞争
-- 参数:
--   @m4_race_id    = 边界时刻的 PENDING 预约
--   @m4_started_id = 已开始的 PENDING 预约
-- 前置:
--   1. 在边界附近同时发起取消与 GET /lab/reservations/mine
--   2. 已开始的 PENDING 直接发起取消，应返回 409
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间比较与应用一致
SET SESSION time_zone = '+00:00';

SET @m4_race_id    = <M4_RACE_RESERVATION_ID>;
SET @m4_started_id = <M4_STARTED_RESERVATION_ID>;

SELECT reservation_id, status, slot_start, cancelled_at, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (@m4_race_id, @m4_started_id)
ORDER BY reservation_id;

-- 合法性检查
SELECT reservation_id,
       status IN ('CANCELLED', 'EXPIRED') AS legal_final_status,
       (status = 'CANCELLED' AND cancelled_at IS NOT NULL) AS cancelled_at_consistent,
       (status <> 'CANCELLED' AND cancelled_at IS NULL) AS no_extra_cancelled_at,
       (active_slot IS NULL) AS slot_released
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (@m4_race_id, @m4_started_id);

-- PASS:
--   两条最终状态均属于 {CANCELLED, EXPIRED}
--   已开始 PENDING 必须为 EXPIRED
--   仅 CANCELLED 记录有 cancelled_at
--   两条 active_slot 均为 NULL
-- FAIL:
--   出现 APPROVED 或其他状态；active_slot 残留；cancelled_at 与状态不一致
