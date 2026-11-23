-- =============================================================================
-- 目标数据库: lab_share_acceptance（仅允许全新建库）
-- MySQL 兼容: 8.0.16+ / 8.1.x / 8.4.x；不强制 8.1.0
-- 脚本类型: 写入（DDL + 账号授权）
-- 执行人: DBA，人工审查并明确批准后执行
-- 执行方式: mysql CLI，不带 --force；任一 SQL 错误立即停止
-- 安全边界:
--   1. 当前连接为 lab_share 时，EXP(710) 触发真实 SQL 错误并中止
--   2. 验收库已存在时中止，不复用、不 DROP、不重建
--   3. lab_acc@127.0.0.1 已存在时中止，不修改其账号或权限
--   4. 仅创建 lab_share_acceptance，不修改任何其他数据库
--   5. 创建账号与授权分为独立步骤；不执行 REVOKE、ALTER、DROP
--   6. 不授予 GRANT OPTION、ALL PRIVILEGES 或任何 *.* 管理权限
--   7. 密码在执行时本地设置，不写入仓库、不输出到证据
-- 本轮不执行本脚本。
-- =============================================================================

-- 0. 环境确认（只读输出）
SELECT VERSION() AS mysql_version, @@version_comment AS version_comment;
SELECT IFNULL(DATABASE(), '') AS current_database, USER() AS current_user;

-- MySQL 版本 Guard：
-- 项目最低要求 8.0；因 CHECK 从 8.0.16 起真正生效，实际最低支持 8.0.16
SET @v_major = CAST(SUBSTRING_INDEX(VERSION(), '.', 1) AS UNSIGNED);
SET @v_minor = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(VERSION(), '.', 2), '.', -1) AS UNSIGNED);
SET @v_patch = CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(VERSION(), '.', 3), '.', -1) AS UNSIGNED);

SELECT IF(
  @v_major > 8 OR
  (@v_major = 8 AND @v_minor > 0) OR
  (@v_major = 8 AND @v_minor = 0 AND @v_patch >= 16),
  1, EXP(710)
) AS mysql8016_guard;

-- 仅支持 Oracle MySQL；MariaDB 必须停止
SELECT IF(VERSION() NOT LIKE '%MariaDB%', 1, EXP(710)) AS mysql_only_guard;

-- 说明：hostname/IP、port、server_uuid、MySQL 具体版本由成员自行核对审计，
-- 不作为团队统一强制条件。

-- =============================================================================
-- 1. 数据库会话 Guard
--    当前连接为 lab_share 时，EXP(710) 触发错误并中止
-- =============================================================================
SELECT IF(IFNULL(DATABASE(), '') <> 'lab_share',
          1, EXP(710)) AS lab_share_session_guard;

-- =============================================================================
-- 2. 人工批准 Guard
--    执行人必须把占位符替换为明确批准令牌，否则 EXP(710) 中止
-- =============================================================================
SET @human_approval = '<HUMAN_APPROVAL_TOKEN>';
SELECT IF(@human_approval = 'I_APPROVE_CREATING_FRESH_ACCEPTANCE_DB',
          1, EXP(710)) AS human_approval_guard;

-- =============================================================================
-- 3. 验收库存在性只读检查
--    已存在则中止，不允许自动复用
-- =============================================================================
SELECT COUNT(*) INTO @acceptance_db_exists
FROM information_schema.SCHEMATA
WHERE SCHEMA_NAME = 'lab_share_acceptance';

SELECT @acceptance_db_exists AS acceptance_db_exists;

-- 已存在时 EXP(710) 触发错误并中止；不会执行 DROP DATABASE
SELECT IF(@acceptance_db_exists = 0,
          1, EXP(710)) AS acceptance_db_absence_guard;

-- =============================================================================
-- 4. 验收账号存在性只读检查
--    已存在则中止，不修改已有账号及其权限
-- =============================================================================
SELECT COUNT(*) INTO @lab_acc_exists
FROM mysql.user
WHERE user = 'lab_acc' AND host = '127.0.0.1';

SELECT @lab_acc_exists AS lab_acc_exists;

-- 已存在时 EXP(710) 触发错误并中止；不执行 REVOKE/ALTER/GRANT
SELECT IF(@lab_acc_exists = 0,
          1, EXP(710)) AS lab_acc_absence_guard;

-- =============================================================================
-- 5. 创建全新验收库
--    不使用 IF NOT EXISTS；若库已存在会再次因错误中止
-- =============================================================================
CREATE DATABASE lab_share_acceptance
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

-- =============================================================================
-- 6. 创建验收账号（独立步骤，仅在账号不存在时到达）
--    密码占位符由执行人在本地替换，禁止提交真实密码
-- =============================================================================
CREATE USER 'lab_acc'@'127.0.0.1'
  IDENTIFIED BY '<EXECUTION_TIME_SECRET>';

-- =============================================================================
-- 7. 授权（独立步骤）
--    仅授予验收库业务权限；不执行 REVOKE，不覆盖任何既有权限
-- =============================================================================
GRANT SELECT, INSERT, UPDATE, DELETE
  ON lab_share_acceptance.*
  TO 'lab_acc'@'127.0.0.1';
FLUSH PRIVILEGES;

-- =============================================================================
-- 8. 授权核验
-- 期望仅有两行：USAGE ON *.*；SELECT,INSERT,UPDATE,DELETE ON lab_share_acceptance.*
-- =============================================================================
SHOW GRANTS FOR 'lab_acc'@'127.0.0.1';

-- =============================================================================
-- 9. Host 匹配提示
--    验收应用 JDBC URL 必须使用 127.0.0.1，与账号 Host 保持一致。
--    不创建 localhost 变体账号，避免与既有账号或 Host 解析产生歧义。
-- =============================================================================
SELECT @@skip_name_resolve AS skip_name_resolve;
