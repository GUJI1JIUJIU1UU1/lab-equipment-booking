-- =============================================================================
-- 目标数据库: lab_share_acceptance
-- 脚本类型: 写入（合成用户）
-- 前置: 02-schema-check.sql 已通过
-- 安全边界:
--   1. 仅写入 lab_share_acceptance.sys_user
--   2. 使用固定保留 ID 900001-900003
--   3. 密码为本地生成的 BCrypt 哈希，用占位符注入，不提交仓库
--   4. 不引用真实用户
-- 本轮不执行本脚本。
-- =============================================================================

USE lab_share_acceptance;

-- 数据库 Guard：数据库不匹配时 EXP(710) 触发错误并中止（必须使用 mysql CLI 且不带 --force）
SELECT IF(DATABASE() = 'lab_share_acceptance', 1, EXP(710)) AS database_guard;

-- 1. 由执行人从本地未跟踪文件注入 BCrypt 哈希（$2a/$2b/$2y 开头）
SET @hash_a     = '<BCRYPT_HASH_FOR_ACC_USER_A>';
SET @hash_b     = '<BCRYPT_HASH_FOR_ACC_USER_B>';
SET @hash_admin = '<BCRYPT_HASH_FOR_ACC_ADMIN>';

-- 哈希 Guard：占位符未替换时 EXP(710) 触发错误并中止
SELECT IF(@hash_a LIKE '$2%' AND @hash_b LIKE '$2%' AND @hash_admin LIKE '$2%',
          1, EXP(710)) AS hash_guard;

START TRANSACTION;

INSERT INTO lab_share_acceptance.sys_user
  (user_id, user_name, password, nick_name, email, phonenumber, sex, role, status,
   created_at, updated_at)
VALUES
  (900001, 'acc_user_a', @hash_a, '验收用户A', NULL, NULL, '2', 'user', '0',
   UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
  (900002, 'acc_user_b', @hash_b, '验收用户B', NULL, NULL, '2', 'user', '0',
   UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)),
  (900003, 'acc_admin', @hash_admin, '验收管理员', NULL, NULL, '2', 'admin', '0',
   UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));

COMMIT;

-- 2. 核验：应为 3 行；password 不显示
SELECT user_id, user_name, nick_name, role, status
FROM lab_share_acceptance.sys_user
WHERE user_id IN (900001, 900002, 900003)
ORDER BY user_id;

-- 3. 记录基线
SELECT COUNT(*) AS synthetic_user_count
FROM lab_share_acceptance.sys_user
WHERE user_id IN (900001, 900002, 900003);
