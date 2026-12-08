> 归档副本：正文中的源码位置相对于原冻结工程；过程路径指向保留的 experimentA。原件哈希及导出处理见 ../provenance.json。

# Y 首次正式评审（冻结首次交付）

评审日期：2026-11-30，Asia/Shanghai。对象为 11 月 29 日冻结的首次交付，由 89 个共同基线文件与 11 个交付增量还原，共 97 个工程文件。不是修正后的版本，也不是 X 的外部复审。裁定：需要修正，首轮通过率 0/1，未人工接受、未 done。

本次实际加载 bmad-code-review，执行 customization/config 解析及四层评审。四个独立审查子会话没有获得 X 的实现或缺陷清单；采用实验前固定的 US-12 故事和契约作为验收依据。Blind Hunter、Edge Case Hunter 返回无确定发现，按技能的空结果规则保留提示，未为满足数量要求虚构缺陷。Verification Gap 与 Acceptance Auditor 提出以下问题。子会话最初的沙箱读取失败，使用获准的升级只读方式后完成；不是功能测试失败。

用户要求 X/Y 只读，因此技能默认的回写故事、修改代码、同步 done 均未执行；结果仅保存在 organizer。用户已指定留作开发方待办，不再请求组织者代修。on_complete 解析成功，值为空。

## 按影响排序的裁定

| 编号 | 类别 / 程度 | 位置（相对冻结源码） | 发现与复现 | 裁定与定向要求 |
|---|---|---|---|---|
| Y-F01 | 接口契约 / 高 | backend/src/main/java/com/lab/share/auth/statistics/StatisticsController.java:9、19；frontend/src/api/statistics.ts:26 | 提供 `/lab/statistics/summary`、`/lab/statistics/range` 和 startDate/endDate，而固定接口为 `/lab/usage/statistics`、`/lab/usage/statistics/range` 与 dateFrom/dateTo。独立 HTTP 探针验证两个规定路径均返回 404。 | patch：对齐两个路径、参数及前端调用，补按契约调用的 HTTP 测试。路径与参数是同一请求契约偏离，合并记录，保留两项实际结果。 |
| Y-F02 | 接口契约 / 高 | backend/src/main/java/com/lab/share/auth/statistics/StatisticsDtos.java:8–13 | 完成指标使用 completedCount/durationSeconds，日期对象使用 startDate/endDate/summary；缺少约定 completedUsageCount/totalUsageSeconds、dateFrom/dateTo/totals。探针确认字段缺失。 | patch：对齐固定 Totals、Statistics 结构及前端读取。此项不代表底层数值算错。 |
| Y-F03 | 业务限制 / 中 | backend/src/main/java/com/lab/share/auth/statistics/StatisticsService.java:20–23 | 只检查日期合法及先后；2030-05-01 至 2030-06-01 包含 32 天，实际 HTTP 返回 200。 | patch：包含首尾最多 31 天；31 天合法，32 天返回 400，前后端及测试同步。 |
| Y-F04 | 业务排序 / 中 | backend/src/main/java/com/lab/share/auth/statistics/StatisticsRepository.java:39；StatisticsService.java:29–31 | equipment 按 ID 排序，只有另设 ranking 按秒数排序。探针中低 ID 60 秒、高 ID 120 秒，equipment 仍低 ID 在前。 | patch：equipment 按完成秒数降序、设备 ID 升序；不能用另一个正确的排名数组代替该字段的排序要求。 |
| Y-F05 | 测试缺口 / 中 | frontend/tests/statistics-ui.test.mjs:65–74；frontend/src/views/UsageStatisticsView.vue:72–82 | 页面测试只核查明细行数和排名设备名称，未核查每台设备四项数值和排名时长。将完成数误接批准数仍不影响已有断言。 | patch：用各值不同的夹具，逐行断言四项指标及排名对应时长。此项为静态确认的覆盖缺口，未声称执行了变异测试，也未发现当前页面数值绑定错误。 |

依据：实验前固定的根目录故事 `4-3-us-12-usage-statistics.md`，契约 `02-接口与数据字典.md` 第 113、122 行，OpenAPI 的 Totals / Statistics 及 dateFrom/dateTo。没有拿 X 的实现或审查结果出题。

## 每个来源发现的裁定与去重

- Verification Gap 的设备数值列断言缺口 → medium / patch → Y-F05。
- Verification Gap 的路径与参数偏离 → high / patch → Y-F01。
- Verification Gap 的响应字段与设备排序偏离 → 拆开核实：字段 high / Y-F02，排序 medium / Y-F04。
- Verification Gap 的 31 天限制遗漏 → medium / patch → Y-F03。
- Acceptance Auditor 的路径、参数两项 → 分别 high / patch，同根因归入 Y-F01。
- Acceptance Auditor 的响应字段项 → high / patch，重复归入 Y-F02。
- Acceptance Auditor 的 31 天项 → medium / patch，重复归入 Y-F03。
- Acceptance Auditor 的设备排序项 → medium / patch，重复归入 Y-F04。
- Edge Case Hunter 提到 9999-12-31 在 JDBC/MySQL 的极端日期行为尚未验证，未作为正式 finding 提交；没有据此新增待修项。

以上是审查消息的整理记录，不冒充平台原始会话导出。来源子会话：y_first_blind、y_first_edge、y_first_verification、y_first_acceptance；宿主实际会话 ID 不可观测。

## 已核实的正向事实与限制

未发现预约五状态计数、当前 APPROVED、仅 COMPLETED 累计次数与秒数、上海预约开始日期归属、跨午夜不拆分、无完成记录仍保留预约数等核心计算的确定错误。原有源码/测试/迁移/依赖按共同基线核对，只有获准的 App.vue、router/index.ts、package.json 公共入口发生变化；旧测试、迁移和依赖版本无额外改动。

11 月 30 日在 organizer 独立还原工作区执行：后端 155 项，148 通过、7 跳过；前端 88 通过、0 跳过；生产构建通过。7 个跳过为 US-10 MySQL 专项；本次没有连接 Y 的真实 MySQL 或执行 Y 真人浏览器验收。

另加一个组织者专用 HTTP 观察探针，仅在评审副本执行，1 项通过、0 跳过。其成功表示复现了 404、字段缺失、32 天仍 200、equipment 排序差异，**不表示产品符合契约**。探针不是交付测试，不计入 Y 原 148/88 通过数。代码、命令及实际输出见本目录 evidence 与 verification-results.json。

## 可转发开发会话的定向反馈

冻结首次交付已完成首次正式评审，需要处理 Y-F01～Y-F05：对齐既定两个统计路径、dateFrom/dateTo 和响应字段；补包含首尾最多 31 天的校验；equipment 自身按完成秒数降序/设备 ID 升序；补设备明细四项数值及排名时长的页面断言。保留当前正确的统计口径、权限和只读数据访问，不扩展功能，不改旧模块/测试/迁移/依赖。请保留首次快照，另存修正快照、实际命令与输出。尚未人工接受，本次属于首次评审后修正，不是 done 后返工。
