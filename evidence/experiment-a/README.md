# 实验A提交证据入口

X/US-11和Y/US-12均已接受，原项目已整合并获联合人工接受。两组首轮均0/1。提交材料已整理，并依据事后人工确认补齐工具声明与会话计数，不重测或改写首次评审成绩。

## 1. 方法与复盘

[实验方法](../../docs/experiment-a-plan.md)说明共同起点、两组输入、难度、隔离、澄清、同等评审与五项指标；[复盘](../../retrospective.md)给出结果、未知项、投入及局限。实际工具／模型声明见[README](../../README.md)，未留存信息不推断。

## 2. X：完整规划组

[关键会话摘录](x/conversation-record.md)保留实际首次提示词、规格批准、反馈修正和技能依据；X使用bmad-build，内置审查计首次正式评审。[首轮报告](x/first-review.md)、[外部复审](x/external-review.md)、[两项修正核验](x/external-fix-verification.json)分别保留。

[接受](x/acceptance.json)与[接受清单](x/accepted-source-manifest.json)对应交付版本；清单99项含97工程文件和2缓存，不当作99工程文件。测试与构建输出保留在[x/tests](x/tests)。

## 3. Y：口述需求组

[关键会话摘录](y/conversation-record.md)含首次提示词事后补记、日期/时区选择及首评反馈原文；Y未调用BMAD。[首次收集](y/first-delivery-collection.json)、[首次清单](y/first-delivery-manifest.json)、[正式首评](y/first-review.md)保留首次自测失败与正式评审的区别。

[修正清单](y/correction-source-manifest.json)是11文件增量，需结合共同基线还原；[修正时间](y/correction-snapshot-time.json)、[五项核验](y/correction-verification.json)、[MySQL观察](y/mysql-http-observations.json)、[实际输出](y/tests)不替换首次成绩。[接受](y/acceptance.json)及[接受清单](y/accepted-source-manifest.json)保留，合成[验收前置数据](y/acceptance-fixtures.json)不当作人工通过。

## 4. 基线、指标与来源

- [baseline-manifest.json](baseline-manifest.json)：共同89工程文件及环境辅助文件的原清单，哈希和日期不改。
- [ledger.json](ledger.json)：开发、评审、修正、接受、整合的阶段台账；内部来源路径仅定位历史原件，公开关键结果由本索引链接。
- [conversation-metrics.json](conversation-metrics.json)：事后人工补证后，X/Y各1个开发聊天加同一个评审聊天，各2次／故事，并集3个聊天；原未知状态、消息轮次及代理记录保留。另存软件／模型确认及当前扩展版本查询，历史扩展版本未留存。
- [rule-adr-audit.json](rule-adr-audit.json)：当时规则与留存问题的事后映射，部分覆盖不等于完整违规总数为0。
- [provenance.json](provenance.json)：原件、旧归档与新摘录分别记录哈希和处理范围；[manifest.json](manifest.json)仅是当前公开目录清单，不覆盖历史快照。

## 5. 整合与人工接受

[整合验证索引](integration/README.md)集中链接后端160通过/7跳过、前端120通过、双构建和MySQL链路。完整backend-test.txt保持原样；[联合接受](integration/acceptance.json)与[106工程文件清单](integration/source-manifest.json)保留，不推断浏览器操作起止。需求及NFR覆盖见[D交接](../../docs/D-module-handoff.md)。

## 决策与材料边界

正式决定以[decision-log.md](../../decision-log.md)为准：D-017统计空态、D-018规格批准、D-019日期归属、D-020外部反馈。依据分别见[前期确认P-02](preparation-user-excerpts.md#p02)、X的S05/S10、Y的001/002及实验方法中的correct-course执行记录。P-01独立登记页和P-03风格/材料确认仍在[前期节选](preparation-user-excerpts.md)；未入正式日志不代表删除实现或修正证据。

旧候选映射为C-14→D-017、C-01→D-018、C-06→D-019、C-02～04→D-020；C-15及C-08～11/C-12修正边界曾进入旧D-017/旧D-022后退出，不能用旧号指向现条目。候选分析和临时预约时间窗已完整备份后移出提交区；关键原话、反馈及真正接受证据仍公开。摘录是有来源选编，不是完整平台导出；本地备份仅供恢复，不是理解结论的前提。原始冻结版本、失败记录和未知指标保留。


提交精简：Y验收准备时的额外后端打包输出已并入[历史运行节选](../historical-runs.md#experiment-a-y-tests-organizer-backend-package)；开发、首评、修正、接受及整合证据保持原样。
