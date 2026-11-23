-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M11 Connector/J UTC 写入和读取（含 cancelled_at）
-- 参数: @m11_id = 已取消的合成预约
-- 前置: 通过验收应用创建并取消，API 返回 UTC 时间
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- UTC 往返测试必须固定 UTC 会话
SET SESSION time_zone = '+00:00';

SET @m11_id = <M11_RESERVATION_ID>;

-- 1. 会话与全局时区（应用连接应为 +00:00）
SELECT @@session.time_zone AS session_time_zone,
       @@global.time_zone AS global_time_zone;

-- 2. 时间往返
SELECT reservation_id,
       slot_start,
       slot_end,
       cancelled_at,
       UNIX_TIMESTAMP(slot_start) AS slot_start_epoch,
       UNIX_TIMESTAMP(cancelled_at) AS cancelled_at_epoch,
       UTC_TIMESTAMP(6) AS now_utc
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id = @m11_id;

-- 3. 与 API 响应逐项比对（人工填写 results 记录）
-- PASS:
--   应用连接 session_time_zone = '+00:00'
--   API 的 slotStart 与 slot_start_epoch 表示的 UTC 时刻一致
--   API 的取消时间与 cancelled_at_epoch 一致（允许秒级误差）
--   无 8 小时偏移，毫秒精度保留
-- FAIL:
--   出现 +08:00 偏移；时间相差 8 小时；cancelled_at 为空或精度异常
