> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../../README.md)。相对链接已按归档位置调整。

# 证据目录与真实性说明

整理日期：2026-11-24。来源目录为用户原始交付工作区的 work/ 与 outputs/lab-a-module/backend/target/surefire-reports。详细源路径和 SHA-256 见 [origins.json](origins.json)。

## 已归档的历史证据

| 文件 | 可以支持 | 不能支持 |
| --- | --- | --- |
| [backend-test.log](backend-test.log.txt) | 2026-11-14 16:13:18+08:00 的 Surefire 输出：11/0/0/0，BUILD SUCCESS，H2 与 V1 信息 | 标准 mvn clean package、MySQL、性能或全系统验收 |
| [surefire-summary.txt](surefire-summary.txt) | 现存 Surefire 报告：11/0/0/0，耗时 12.48s | 与控制台那次 25.45s 同一次运行 |
| [junit-cases.json](junit-cases.json) | 从现存 XML 提取 11 个方法、用时及失败/错误/跳过数；源 XML 哈希 | 新执行记录或完整 XML 内容 |
| [frontend-build.log](frontend-build.log.txt) | vue-tsc 与 Vite 生产构建输出成功 | 人工浏览器操作通过、前端所有业务边界已测 |
| [http-smoke.log](http-smoke.log.txt) | 原文为 23 次 HTTP 检查通过，保留合成账号 | 每个请求的完整报文；脚本完整覆盖所有验收；生产数据库成功 |
| [source-snapshot-2026-11-24.json](source-snapshot-2026-11-24.json) | 补文档前指定目录的 50 个文件哈希及与原工作副本对照 | 将当前源码密码学绑定到历史测试执行时刻 |
| [session-record.md](session-record.md) | 本次用户指令、AI 检查与整理的摘要 | 2026-11-14 原始开发会话、当时人工否决或 BMAD 执行记录 |

控制台和现存 Surefire 文本的时长不同，保留为不同历史产物，不平均、不拼成一轮。原 XML 没有 suite timestamp；不猜测它的执行时刻。XML 的环境 properties/system-out 未复制，只提取列出的字段，避免无关环境信息进入提交。

原控制台首行有 Access is denied，随后确实运行 Surefire 并报告成功；这与旧验证文档的沙箱限制说明并存，不能删除首行使环境看起来无异常。测试中的唯一约束错误日志对应同名并发失败分支，不直接等于测试失败；最终结果由 Surefire 计数确定。

## 源码一致性

本次比较发现指定交付目录和旁边原 outputs/lab-a-module 的 50 个对应文件中，49 个内容相同，只有 .env.example 不同；前后端源码和测试源码一致。此结果增加历史证据的相关性，但没有当时的版本哈希/commit，仍不能证明源码在测试后从未变化。
原始日志按字节复制，不修改日期、结果或测试账号。所有运行结果都是历史结果；本次只做静态阅读、文件比对、文档链接与证据一致性检查。

## 缺失证据与后续归档

尚缺：原始人机开发会话、真实技术否决原话、D 对 A 的交叉验收、A 对 B 的检查、MySQL/标准 Maven/浏览器复验、团队 Git 贡献与真实迭代记录、实验 A 的 X/Y 原始会话和评审。
按“成员—故事—阶段”保存原始提示词、追问、答复、命令输出和检查意见；共享前去除真实密码、令牌及个人信息。不要用本摘要回填成原会话。
