# A模块补充材料与全组对应关系

本目录整理A分支的交付文档及实验材料。主项目已整合四模块实现与共同规划，A的US-01～US-03及Epic 1均已完成；实验A以D的US-11／US-12为主报告，本目录保留A独立完成的补充案例。

来源为[成员A提交0648080](https://github.com/GUJI1JIUJIU1UU1/bmad-team-project/tree/06480809676d1d89873171dd15455672fb5148fe)，整理基于D提交`bb4e743`。本次只进行文档和证据整合，没有运行测试、签署人工验收或合并实验业务代码。

## 阅读入口

| 内容 | 入口与用途 |
| --- | --- |
| A需求、测试和NFR责任 | [追溯矩阵](source/docs/traceability.md)：FR-A-01～08、T01～T11及实际方法名 |
| A故事与验收 | [局部验收明细](source/docs/stories-and-acceptance.md)：细化既有US-01～03，不增加全组故事数 |
| A架构选择 | [ADR-A-01～05](source/docs/architecture-decisions.md)：方案、备选、代价及历史证据边界 |
| A原规划 | [PRD](source/_bmad-output/planning-artifacts/PRD.md)、[规则](source/_bmad-output/project-context.md)：保留回溯性质，不覆盖全组基线 |
| A历史业务验证 | [证据索引](source/docs/evidence/README.md)：11项H2测试、23项HTTP检查及构建记录 |
| 会话与人工取舍依据 | [整理会话摘要](source/docs/evidence/session-record.md)、[实验会话摘要](source/experiments/artifacts/session-records/README.md) |
| A原决策编号 | [原D-001～D-007](source/decision-log.md)；全组日志中对应[D-021～D-027](../../decision-log.md#成员a补充记录) |
| A实验补充案例 | [US-02／US-03结果报告](source/experiments/实验A-结果报告.md)、[首轮裁决](source/experiments/artifacts/review-triage.md)、[结果数据](source/experiments/results.json) |
| A评审与交叉检查 | [历史评审清单](source/docs/review-and-handoff.md)：区分当时待办与下文当前整合情况 |
| 来源与文件范围 | [导入清单](import-manifest.json)：源提交、原路径、导入路径、前后SHA-256及未导入文件定位 |

`source/`保留A原交付的目录关系。里面的“当前”“待启动”“B尚未提供实现”等描述属于原阶段；A后续实验结果以结果报告和最终日志为准，全组当前状态以仓库根README、共同规划与进度表为准。原日期、失败、方法限制和结果未改写。

## 补充案例的定位

课程实验A的主报告为[根目录复盘](../../retrospective.md)，报告D模块首次开发US-11／US-12的对照结果。本目录的A实验保留为“已有故事重新实施”的补充案例，不替代D报告，也不合并两份实验的会话数、评审通过率、规则及ADR指标。

A先移除US-02／US-03的目标业务方法、接口、页面和API函数，再从共同起点重新实施；依据见[预登记](source/experiments/artifacts/preregistration.md)、[X首次差异](source/experiments/artifacts/X-candidate.diff)和[Y首次差异](source/experiments/artifacts/Y-candidate.diff)。这区别于仅根据已完成软件补写实验结果，但既有领域及实现经验仍可能影响输入和判断。重新整理的规划成本不能倒算为最初开发的规划投入。

来源报告、首次失败、修正与验证保持原样，正文中的X/Y均指A自己的两组。主报告只提供简短说明和链接，需要核对A方法及结果时再阅读本目录。

## 局部编号与全组编号

| A局部需求 | 全组需求 | 含义 |
| --- | --- | --- |
| FR-A-01～03 | FR-01 | 注册、登录、退出与令牌失效 |
| FR-A-04～05 | FR-02 | 本人资料与输入白名单 |
| FR-A-06～07 | FR-03 | 管理员权限、用户启停与会话撤销 |
| FR-A-08 | FR-01～03及公共API约定 | 身份、菜单、响应和错误处理 |

ADR-A-01/02/04细化全组ADR-02的身份、权限及接口约定；ADR-A-03补充账号唯一键和用户行锁，不替代全组设备→预约锁顺序；ADR-A-05对应NFR-02/04的验证策略。A的PC-A-01～12保留局部前缀，全组R-01～10没有重新编号。

A原D-001～D-007按顺序映射为全组D-021～D-027。归档内部引用仍使用原编号，读取时按A范围理解；根日志保留来源说明。前两条是回溯记录，实验中的代理修正不自动算作人工否决，不能仅凭新增条目数量宣布满足“至少5次真实否决或实质修改”。

## 当前工程与A历史材料的区别

1. **主项目已有A/B/C/D。** A独立包中“只有A”“尚待B/C/D接入”等历史措辞不适用于当前主工程。主项目启动按[根README](../../README.md)，不使用归档包的旧启动配置。
2. **D为主报告，A为补充案例。** A重新实施US-02与US-03，D在首次开发US-11与US-12时开展实验。A的“2次”是代理实现／续办阶段，D的“2次”是独立聊天；规则编号和评审基线也不同，不能混合计算。
3. **实验修复未移入主程序。** A实验副本中的StrictJsonConfig、独立控制器与额外测试保留在源提交。是否将严格文本类型绑定修复用于当前主项目，应由A结合当前接口及回归另行确认；本次没有改代码或重新验收。
4. **REV-A-01须按当前代码判断。** 当前`frontend/src/api/http.ts`已使用HttpError，保留HTTP状态或业务code到`status`，所以旧文档“两处均为普通Error，只剩message”已不完全适用；但当前仍没有独立保留响应`bizCode`。这次只作静态核对，没有宣告问题全部关闭，也没有修改公共请求层。
5. **当前状态与专项证据分开查阅。** A主项目三个故事及Epic 1均已完成，状态见[冲刺进度](../../_bmad-output/implementation-artifacts/sprint-status.yaml)。实验副本验证、主项目整合测试及组员在干净环境的实际复现属于不同证据；归档中的“非编写者”属于旧标准，当前允许任一组员执行；全组NFR的实际覆盖范围见[PRD](../../_bmad-output/planning-artifacts/PRD.md#nfr证据与当前结论)。
6. **工具声明已集中整理。** A声明使用OpenAI Codex桌面端和gpt-6.1-sol，四位成员的工具、模型及会话入口见[README](../../README.md#7-ai使用声明)。归档文件保留各阶段当时掌握的信息。

## 精简范围与复现

本次纳入69份来源材料，含历史规划、追溯、关键会话、预登记、首轮裁决、初始候选diff／哈希、代表性失败及最终验证输出。没有把358份实验目录文件整套复制进来，也没有把其中的后端或前端替换为主项目实现。

日志内容逐字节保留，`.log`改为`.log.txt`，避免被仓库通用忽略规则漏掉；Markdown仅新增历史范围说明及修复相对链接。JSON中的旧路径仍为原提交的路径标识，导入位置以清单为准。未纳入的重复工程、调试日志和脚本仍能从固定源提交定位，不表示已经删除或不存在。

**这里是可核对的材料选集，不是可直接运行的完整实验副本。** 如需重跑A实验，从上述固定源提交取得完整`experiments/`，放到独立目录后按其复现说明核对环境再运行；不要直接在此精简目录执行归档说明里的复现命令。源文件是否能按说明复跑，本次没有重新执行验证。

## 本次整合文件清单

[查看完整文件清单与改动用途](integration-changes.md)。该清单区分共同文档的修改和A来源材料的新增。
