-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 只读验证
-- 测试: M9 普通用户、管理员、匿名用户权限
-- 参数:
--   @m9_a_id = 用户 A 的预约
--   @m9_b_id = 用户 B 的预约
-- 前置:
--   1. B 取消 A 的预约 -> 404
--   2. 管理员取消 A 的预约 -> 403
--   3. 匿名取消 -> 401
--   4. 取消不存在预约 -> 404
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 统一 UTC 会话，保证时间显示与应用一致
SET SESSION time_zone = '+00:00';

SET @m9_a_id = <M9_USER_A_RESERVATION_ID>;
SET @m9_b_id = <M9_USER_B_RESERVATION_ID>;

SELECT reservation_id, user_id, status, cancelled_at, active_slot
FROM lab_share_acceptance.lab_reservation
WHERE reservation_id IN (@m9_a_id, @m9_b_id)
ORDER BY reservation_id;

-- PASS:
--   两次越权/管理员/匿名尝试后，Apreservation 仍为 PENDING
--   B 的预约保持原状态
--   无 cancelled_at 写入
--   HTTP: 404、403、401、404
-- FAIL:
--   越权成功；管理员成功；匿名成功；不存在返回 200
