-- =============================================================================
-- 目标数据库: 不写入任何数据库（只读）
-- 脚本类型: 只读权限核验
-- 执行人: DBA 或具有查看授权能力的只读会话
-- 目的: 证明 lab_acc 没有开发库权限、全局管理权限或其他数据库权限
-- 执行方式: mysql CLI，不带 --force
-- 本轮不执行本脚本。
-- =============================================================================

-- 数据库 Guard：禁止连接到开发库执行
-- 条件不满足时 EXP(710) 触发错误并中止
SELECT IF(IFNULL(DATABASE(), '') <> 'lab_share', 1, EXP(710)) AS database_guard;

-- 1. 账号自身看到的授权（应只有两行）
SHOW GRANTS FOR 'lab_acc'@'127.0.0.1';

-- 2. 账号全局标记（超级权限、授予权限、建库建用户等必须为 N）
SELECT user, host, Super_priv, Grant_priv, Create_priv, Create_user_priv, Shutdown_priv
FROM mysql.user
WHERE user = 'lab_acc';

-- 3. 数据库级授权（应只出现 lab_share_acceptance）
SELECT GRANTEE, TABLE_SCHEMA, PRIVILEGE_TYPE, IS_GRANTABLE
FROM information_schema.SCHEMA_PRIVILEGES
WHERE GRANTEE = "'lab_acc'@'127.0.0.1'"
ORDER BY TABLE_SCHEMA, PRIVILEGE_TYPE;

-- 4. 全局授权（不得出现 SELECT/INSERT/UPDATE/DELETE/SUPER/GRANT OPTION 等）
SELECT GRANTEE, PRIVILEGE_TYPE, IS_GRANTABLE
FROM information_schema.USER_PRIVILEGES
WHERE GRANTEE = "'lab_acc'@'127.0.0.1'"
ORDER BY PRIVILEGE_TYPE;

-- 5. 表级授权（不得出现 lab_share 或其他库）
SELECT GRANTEE, TABLE_SCHEMA, TABLE_NAME, PRIVILEGE_TYPE, IS_GRANTABLE
FROM information_schema.TABLE_PRIVILEGES
WHERE GRANTEE = "'lab_acc'@'127.0.0.1'";

-- 6. 结论判定
-- PASS 条件:
--   a) SHOW GRANTS 仅包含 USAGE ON *.* 与 lab_share_acceptance.* 的四个业务权限
--   b) mysql.user 中 Super_priv/Grant_priv/Create_user_priv 等均为 N
--   c) SCHEMA_PRIVILEGES 仅出现 lab_share_acceptance
--   d) USER_PRIVILEGES 无业务权限、无 GRANT OPTION
--   e) TABLE_PRIVILEGES 为空，或只出现 lab_share_acceptance
-- FAIL: 出现 lab_share、*.* 业务权限、ALL PRIVILEGES 或 GRANT OPTION
