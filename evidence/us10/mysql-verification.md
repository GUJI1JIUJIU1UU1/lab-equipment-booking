# US-10 真实 MySQL 专项（2026-11-25）

提交说明：历史环境及重复阶段输出集中见[历史运行节选](../historical-runs.md)，按原文件名可定位；下文和历史JSON中的旧日志名称仍指当时运行。完整原件保留于本地忽略目录，首次功能失败、最终回归和MySQL核心证据继续单独提交。

最终7/7通过，未复制或读取既有业务数据，未读取既有mysql-client.cnf，未更改业务实现或依赖以绕过测试。首次7项中6通过、1失败，原因是测试对Spring异常映射的假设不准确：MySQL CHECK拒绝值的真实3819被映射为UncategorizedSQLException。改为断言底层MySQL错误码（唯一1062、外键1452、CHECK3819）后，在全新空库重跑7/7。

## 证据与实际环境

- MySQL 8.4.13，独立新目录 `D:/BMAD-Team-Project/.idea/local-runtime/us10_mysql_20261125_150310/data`，TCP仅127.0.0.1:61381，mysqlx关闭，utf8mb4，服务器UTC。
- 初次库 `us10_isolated_20261125_150310`；重跑库 `us10_isolated_20261125_150310_r2`。两库及数据目录均保留，未清理。
- 仅本次初始化的root空密码账号，TCP限制回环；未使用真实凭据。该临时实例已关闭，不作为可部署配置。
- 初始化 `mysql-initialize.txt`，服务生命周期 `mysql-server.txt`，首轮 `mysql-first.txt`，最终 `mysql-final.txt`，7项清单 `mysql-test-cases.json`，关闭证明 `mysql-shutdown.txt`。
- 默认未设置US10_MYSQL_ENABLED时，7项全部跳过，`mysql-default-disabled.txt`；这不是7项通过，而是默认禁用保护的实测。
- Flyway报告现有版本仅验证至MySQL8.1，对8.4提示兼容警告；本次V1/V2/V3实际成功，未升级Flyway。兼容警告不能当无风险承诺。

## 覆盖

1. 新空库执行V1/V2，插入合成账号、设备、APPROVED预约，再执行V3，验证旧ID、字段和状态保留。
2. 预约唯一FK与状态、完成完整性、非负、结束不早于开始约束，共7个非法SQL被拒绝。
3. JVM Asia/Shanghai、会话UTC，真实Connector/J写读微秒；输入纳秒截断到微秒，数据库TIMESTAMPDIFF与服务整数秒一致。
4. 生产VARCHAR(1000)保存1000个emoji，CHAR_LENGTH=1000、LENGTH=4000，列未扩容。
5. 4并发开始只一记录；4并发结束全部返回同一首次结束与备注；超时和维护后再次开始/结束仍返回完成记录。
6. 持有设备锁，开始请求等待期间服务器时钟跨越预约结束；释放锁后409且无使用记录。
7. 持有设备锁提交MAINTENANCE，等待的首次开始锁后409且无使用记录。

本专项通过TransactionTemplate调用真实UsageService/Repository，不重复H2的HTTP全业务套件。仅此专项新增测试代码，无A/B/C修改。

## 实际命令与安全重跑

工具目录：
`C:/Users/xsy/Documents/Codex/2026-11-03/github-c-users-xsy-desktop-bmad/outputs/BMAD-Lab-Booking/.local/tools`。

初始化在全新时间戳目录执行（`$mysqlRoot`为该工具目录下`mysql/mysql-8.4.13-winx64`）：

```powershell
& "$mysqlRoot/bin/mysqld.exe" --no-defaults --initialize-insecure --console "--basedir=$mysqlRoot" "--datadir=$isolatedRoot/data"
# $isolatedPort由只监听Loopback的临时TcpListener分配空闲端口后释放。
$serverArgs=@('--no-defaults','--console',('--basedir="'+$mysqlRoot+'"'),('--datadir="'+$isolatedRoot+'\data"'),('--port='+$isolatedPort),'--bind-address=127.0.0.1','--mysqlx=OFF','--character-set-server=utf8mb4','--collation-server=utf8mb4_0900_ai_ci','--default-time-zone=+00:00')
$own=Start-Process "$mysqlRoot/bin/mysqld.exe" -ArgumentList $serverArgs -WindowStyle Hidden -PassThru -RedirectStandardOutput "$isolatedRoot/server-out.txt" -RedirectStandardError "$isolatedRoot/server-error.txt"
& "$mysqlRoot/bin/mysql.exe" --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$isolatedPort" --user=root "--execute=CREATE DATABASE $freshDatabase CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
```

每次必须使用新目录/新库，库名匹配`us10_isolated_[a-z0-9_]+`；不要重复初始化已有目录，也不要DROP/clean既有库。测试BeforeAll先验证URL主机、端口、无userinfo、完整参数白名单及空库，然后才迁移与合成数据。已有表即失败。重跑可新建空的同实例前缀库，但绝不复用前次已有表的库。

最终执行（backend工作目录）：

```powershell
$env:US10_MYSQL_ENABLED='true'
$env:US10_MYSQL_URL='jdbc:mysql://127.0.0.1:61381/us10_isolated_20261125_150310_r2?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&preserveInstants=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true'
$env:JAVA_HOME='C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\jdk\jdk17.0.21_0'
& 'C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\maven\apache-maven-3.9.11\bin\mvn.cmd' -o -s ../.idea/local-runtime/maven-settings.xml '-Dmaven.repo.local=D:\BMAD-Team-Project\.idea\local-runtime\m2' '-Dtest=UsageMySqlTest' test
```

上述端口/库是已执行记录，实例已关闭且库不为空；重跑须替换为新实例/新库。测试结束先用Get-CimInstance确认保存的PID为mysqld.exe、CommandLine包含本次绝对datadir，才执行：

```powershell
& "$mysqlRoot/bin/mysqladmin.exe" --no-defaults --protocol=TCP --host=127.0.0.1 "--port=$isolatedPort" --user=root shutdown
```

本轮验证PID10420及本次datadir后关闭，确认进程退出；保留目录。不调用系统服务停止命令、不停止任何旧PID、不删除文件。
