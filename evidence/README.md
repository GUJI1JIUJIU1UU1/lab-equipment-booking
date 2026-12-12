# 会话与验证证据索引

[非功能需求专项报告](nfr/README.md)：2026-12-12补充真实MySQL并发与状态竞争、100设备／1000预约性能、干净副本README启动及HTTP完整链路；保留方法、采样、逐轮断言、回归输出和适用范围。NFR-04当前允许任一组员在干净目录和独立空库中实际复现，标准见[PRD](../_bmad-output/planning-artifacts/PRD.md#nfr-04可复现交付)；历史评审和归档中的执行人条件保留原文。[徐思颖人工检查](nfr/human-reproduction.md)已确认登录和D使用链路，保留合成数据时区修正及实际确认范围。

| 会话编号与日期 | 成员 | 工具与模型 | 工作流 | 提示词、追问与原始答复 | 关联决策与产物 |
| --- | --- | --- | --- | --- | --- |
| 01a1de45-e3bf-76c2-b6d3-1ceb42610e52 · 2026-11-15 | B | Codex CLI 0.169.0 · gpt-6.1-sol | 设备模块实施与校验 | [原始任务提示词和最终答复](B-US04-US06-codex-cli.md) | B模块决定集中于[决策日志](../decision-log.md) D-001～D-007；各条触发阶段分别核对，不视为均来自这一会话 · [B模块交接与独立复验结果](../docs/B-module-handoff.md) |


## D 模块：已接受的US-10～12

整合后联合人工接受已完成，三个故事及Epic4均为done；详细职责、测试名称与NFR边界见[D交接](../docs/D-module-handoff.md)。2026-12-01仅整理文档入口，不产生新测试结果。

| 阶段 | 证据入口 | 执行与边界 |
| --- | --- | --- |
| US-10实施／修正／接受 | [US-10索引](us10/README.md)、[技能记录](us10/bmad-execution.md) | bmad-build及内置检查；历史失败和专项结果保留 |
| 实验X：US-11 | [会话](experiment-a/x/conversation-record.md)、[首次评审](experiment-a/x/first-review.md)、[外部复审](experiment-a/x/external-review.md)、[接受](experiment-a/x/acceptance.json) | X调用bmad-build，内置评审不另算bmad-code-review；外部复审另有bmad-code-review执行记录 |
| 实验Y：US-12 | [会话](experiment-a/y/conversation-record.md)、[首次评审](experiment-a/y/first-review.md)、[反馈核验](experiment-a/y/correction-verification.json)、[接受](experiment-a/y/acceptance.json) | Y未调用BMAD；精确契约反馈为首次交付后输入，原成绩不改 |
| 原项目整合 | [验证与构建](experiment-a/integration/README.md)、[联合接受原话／源码哈希](experiment-a/integration/acceptance.json) | bmad-build整合；实验副本接受、整合验证、联合人工接受分阶段 |
| 实验结论与决策 | [实验总索引](experiment-a/README.md)、[复盘](../retrospective.md)、[正式日志](../decision-log.md) | D-017～020已选定；未选候选及全部源材料仍保留，实验B取消 |

以上会话为原文节选、摘要与补记的整理留存，不是平台完整导出。实际AI工具／模型版本统一见[README声明](../README.md)，未确认项保留未留存，不借用B或当前配置。会话统计见[实验方法](../docs/experiment-a-plan.md)。平台ID、精确消息时间、哈希和推理设置是补充追溯信息，不统称课程必填项；原材料保留。


提交精简：US-10环境排错与重复阶段输出、Y验收准备的重复构建输出集中见[历史运行节选](historical-runs.md)。原时间和失败信息保留，完整原件仅作本地备份；最终验证、实验首评、修正及人工接受证据继续提交。


## A模块新增来源

[A材料总入口](../docs/member-a/README.md)提供独立命名空间内的回溯规划、会话摘要、11项历史测试／23项HTTP检查、US-02／US-03重新实施补充案例的首次与修正证据。来源固定为A提交`06480809676d1d89873171dd15455672fb5148fe`；[导入清单](../docs/member-a/import-manifest.json)记录原路径及导入前后哈希。

日志只调整文件扩展名以便正常纳入Git，内容逐字节保留；Markdown仅增加历史范围说明并修复链接。未复制整套重复工程；完整版本与未导入文件有源提交定位，不把精简材料称为完整实验备份。D现有证据清单与实际输出保持不变。

实验A的主报告与主证据仍为D的[复盘](../retrospective.md)和[实验索引](experiment-a/README.md)。A材料独立作为[补充案例](../docs/member-a/README.md#补充案例的定位)，不用于替换D首次成绩或填补其未知指标。


## C 模块：预约与审批（US-07～US-09）

C 模块开发过程中的 AI 会话按工具及工作阶段整理，主要记录需求与架构规划、技术方案讨论、开发问题分析及人工评审等代表性交互。

| 工具与模型 | 主要工作阶段 |
|---|---|
| GitHub Copilot · MAI Code 2 Flash | BMAD 需求与架构规划、US-07 早期开发及时间异常诊断 |
| TRAE · DeepSeek-V4.1-Flash | US-07 后续修复、历史数据保护、US-08/US-09 开发与验收 |

**会话记录：** [C 模块 AI 会话关键摘录](C-module-ai-session-record.md)

**关联决策与交付成果：** [决策日志](../decision-log.md) D-008～D-015；[C 模块交接文件](../docs/C-module-handoff.md)。

本记录为关键对话节选与必要摘要，不是平台完整会话导出。