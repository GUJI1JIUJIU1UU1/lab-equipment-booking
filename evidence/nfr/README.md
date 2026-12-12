# 非功能需求专项验证

2026-12-12对当前四模块整合工程补充验证。**NFR-01规定的并发场景、NFR-03设备查询性能通过；NFR-04已有自动化初始化、完整HTTP链路及徐思颖确认的五项页面检查；人工确认范围见[复现记录](human-reproduction.md)。** 本次不是实验A重跑，不改实验成绩、历史验收或已完成故事状态。

课件第33页要求每条NFR有测试证据；以下规模、阈值及干净环境复现条件来自[PRD第7节](../../_bmad-output/planning-artifacts/PRD.md#7-非功能需求)。只新增测试、隔离执行脚本和报告，未改业务源码、迁移、依赖或原数据库。

## 1. 环境与数据

- Windows，Intel Core Ultra X7 358H，16逻辑处理器，约31.55GiB内存；见[机器配置](machine.json)。
- Java17.0.21、Maven3.9.11、MySQL8.4.13/InnoDB、Node24.18.0、npm11.16.0；版本输出见本目录各`*-version.txt`。
- 从当前工作树复制声明的工程文件，不复制`.env`、数据库、依赖目录或构建产物；使用本机工具链及依赖缓存重新安装、测试和构建，并非从空操作系统重新安装工具。
- 新建独立MySQL实例、空数据库，Flyway执行V1～V3；仅绑定127.0.0.1。验证后停止本次进程，原服务和业务库未操作。
- [输入清单](source-manifest.json)是执行前复制的文件哈希，包括当时README；后续报告链接及验证说明的文档修改不倒写该清单。
- JUnit边界与业务链路使用测试专用可控Clock，合成业务日期为2030-05-01及之后；[环境记录](environment.json)及观测中的`recordedAt`为真实执行时间。README正常启动检查使用系统时间。

## 2. NFR-01：预约并发一致性

实现及断言见[NonFunctionalMySqlTest.java](../../backend/src/test/java/com/lab/share/auth/reservation/NonFunctionalMySqlTest.java)。每轮结果见[observations.jsonl](observations.jsonl)，并非只有汇总结论。

| 场景 | 方法与结果 |
| --- | --- |
| 10个HTTP客户端×20轮抢占 | 同设备、同未来槽位同时请求真实Controller；每轮1次成功、9次409/SLOT_CONFLICT，数据库只有1条有效占用 |
| 10个独立MySQL连接×20轮抢占 | 事务内取得`CONNECTION_ID()`，等待10条连接全部就绪后调用生产预约服务；每轮连接ID互不相同、1次成功、9次冲突、1条有效占用 |
| 审批／取消／过期竞争 | 在开始前1秒、等于开始、开始后1秒各20轮，共60轮；前者最终APPROVED或CANCELLED，后两者EXPIRED；验证active_slot及审批拒绝。审批、取消走HTTP，过期调用生产调度使用的服务入口，不等待真实定时器触发 |
| 终态及重复审批 | APPROVED、CANCELLED、REJECTED、EXPIRED逐一验证；竞争后状态与审计字段保持一致；已开始的APPROVED不能取消，释放／保留占用符合要求 |
| 锁等待跨开始边界 | 真实设备行锁及performance_schema确认至少3个等待事务；等待期间Clock跨至开始时刻，放锁后审批、取消均409，最终EXPIRED并释放占用 |

上述场景通过。没有声称穷举所有线程调度，也没有注入真实InnoDB死锁来验证重试策略；D的其他专项仍以原证据为准。

## 3. NFR-03：设备查询性能

使用100台设备、1000条APPROVED预约。两个端点分别预热10次、正式采样100次；单客户端顺序发送带认证的本机HTTP请求，计时包含响应体读取，p95采用nearest-rank第95个排序样本。不是公网延迟或高并发吞吐测试。

| 端点 | p95 | PRD阈值 | 结果 |
| --- | --- | --- | --- |
| `GET /lab/equipment` | 7.4759ms | ≤500ms | 通过 |
| `GET /lab/equipment/1/availability?date=2030-05-02` | 6.7174ms | ≤500ms | 通过 |

测试同时断言列表返回100台设备、可用性返回24个时段且10个被占用，避免将错误响应当成快响应。[全部正式采样和计算结果](performance.json)，预热及正式请求共220条观测见[原始记录](observations.jsonl)。结果仅适用于本次机器、数据规模及请求模式。

## 4. NFR-04：自动化复现及真人确认

已执行两类互补检查：

1. **按README正常启动：** 干净源码副本完成`npm ci`；创建新的空库和私有`.env`，执行README中的`powershell.exe -NoProfile -ExecutionPolicy Bypass -File ./scripts/start-backend.ps1`及前端`npm run dev`。验证V1～V3迁移、前端HTML和Vite入口、`/api`代理、管理员登录、普通用户注册登录、设备写入读取及空统计。结果见[readme-startup.json](readme-startup.json)、[后端启动输出](readme-backend-startup.txt)、[前端启动输出](readme-frontend-startup.txt)。数据库13320、后端8080、前端5173均先确认空闲；检查后仅停止本次进程。
2. **完整HTTP业务链路：** 真实MySQL和生产Controller完成注册→登录→建设备→预约→审批→开始→结束→本人记录→管理员统计，并检查权限及他人记录隔离。测试Clock推进600秒，最终完成1次、时长600秒；对应`complete-http-flow`观测。此项使用测试Clock，不能说成真人等待并操作了10分钟。

以上两类为自动化证据。随后，徐思颖在本机运行辅助启动和时区修正脚本，确认两种角色登录、开始／结束使用、记录刷新、管理员统计及普通用户访问限制通过，见[人工复现记录](human-reproduction.md)。该轮使用预先准备的合成预约，注册、设备创建、预约提交与审批仍仅有自动化证据，不标为完整流程全部人工通过。

按当前PRD，任一组员均可按以下步骤复现。已经确认的操作无需重复；若需补全整条流程的人工记录，应另外实际执行第2项并关联后续使用记录：

1. 使用干净工作目录和独立空库，按[README](../../README.md)准备环境、初始化并启动；不要复用已有业务数据库，也不依赖README未说明的配置。
2. 管理员创建设备；普通用户注册、预约下一可用时段；管理员在时段开始前批准。
3. 到开始时刻由普通用户登记开始、结束，确认本人使用记录；管理员核对统计，普通用户不能进入统计。
4. 写明姓名、实际执行日期、工程提交号或文件版本、环境、执行命令、实际结果及遇到的问题，可附脱敏截图。未执行步骤如实注明，不预填“通过”；密码和令牌不入库。

## 5. 本次回归与输出

| 检查 | 实际结果 | 输出 |
| --- | --- | --- |
| 新增真实MySQL专项 | 7通过，0失败，0跳过 | [专项输出](nfr-mysql-tests.txt) |
| 后端普通回归 | 175项中161通过、14跳过，0失败／错误 | [后端回归](backend-regression.txt) |
| 前端普通回归 | 六个测试进程合计128通过、0失败／跳过 | [前端回归](frontend-regression.txt) |
| 后端打包 | 成功；此前已跑测试，本阶段跳过重复测试 | [后端构建](backend-build.txt) |
| 前端安装、类型检查与构建 | 成功 | [依赖安装](frontend-install.txt)、[前端构建](frontend-build.txt) |

普通回归中的14项跳过为既有`UsageMySqlTest`7项及新增`NonFunctionalMySqlTest`7项，需显式启用；新增7项已在前面的真实MySQL专用运行通过，既有7项本轮未重跑，不混成175项全部通过。[阶段时间及退出码](execution.jsonl)。

环境准备曾出现两次未成功运行：第一次清理环境变量时留下空`SPRING_CONFIG_LOCATION`，配置加载失败；改用删除变量。第二次Spring已启动但测试未继续，随后中断；未获得足够线程证据确定原因。最终显式预加载Byte Buddy agent后完成，不能将前两次记为通过。完整本地排错日志保留在忽略目录，本报告保留事实及[摘要与原件哈希](preparation-attempts.json)。

## 6. 重跑专项

在仓库根目录使用[隔离脚本](../../scripts/verify-nfr.ps1)。以下工具路径替换成本机真实目录，MySQL目录应含`bin/mysqld.exe`及`bin/mysql.exe`：

```powershell
./scripts/verify-nfr.ps1 -JavaHome 'C:/tools/jdk-17' -MavenHome 'C:/tools/apache-maven-3.9.11' -MySqlHome 'C:/tools/mysql-8.4' -NodeHome 'C:/Program Files/nodejs' -MySqlPort 13319
```

脚本创建全新`.idea/nfr-verification-时间戳/`和数据库，跑专项、回归及构建并保存输出，结束后关闭自己的MySQL；不会读取项目`.env`。须从Git工作区运行，需要工具已安装、指定端口空闲、依赖可获取。可用`-MavenRepository`和`-NpmCache`指定已备齐的缓存，并加`-Offline`。受限环境如不支持测试动态附加agent，可用`-JavaAgent`指定与当前依赖一致的`byte-buddy-agent-1.14.19.jar`。实际本次参数及脚本输入见[执行配置](run-configuration.json)。

本目录仅提交报告、脱敏输出、采样和哈希；私有配置、数据库、缓存、完整副本均不提交。文件完整性见[manifest.json](manifest.json)。
