> 归档副本：正文中的源码位置相对于原冻结工程；过程路径指向保留的 experimentA。原件哈希及导出处理见 ../provenance.json。

# 首次正式评审：原始发现与裁定

首次快照：2026-11-29 22:44:44.9996233+08:00；三层评审随后启动，22:48前全部返回。原消息精确时间不可取得；本记录于22:49整理。没有跳过评审层。

## 评审原文：Blind Hunter

- 计算：35805 字节 ÷ 1024 ≈ 34.97 kB；N = min(⌊√34.97 + 1⌋, 10) = 6，以下列出 6 项。
- `UsageQueryService.java:47–49`、`UsageQueryRepository.java:36–41`：列表接口默认不限日期且调用 `rows(..., false)`，会一次性读取并序列化全部历史记录；管理员请求尤其容易产生大量内存占用和超时。需要明确全量接口的数据规模约束，加入与接口契约兼容的查询保护，并验证大量记录下的行为。
- `UsageQueryRepository.java:39–41`：新增查询始终按 `actual_start, usage_id` 排序，但现有 `lab_usage` 建表仅有主键及预约唯一索引，没有支持该排序的索引。即使第一页只取 20 条，历史记录增加后仍可能需要大范围扫描和排序。应补充适合主要查询路径的索引，并用执行计划验证。
- `frontend/src/api/usageQuery.ts:22–25`：响应校验只检查 `rows` 是数组，未校验元素。`rows: [null]` 会在模板访问 `usageId` 时抛错，无效 `actualStart` 会让 `Intl.DateTimeFormat.format()` 抛错；这些错误发生在渲染阶段，无法进入已有加载失败与重试界面。应校验行结构、状态及时间字段，并添加畸形行的测试。
- `UsageRecordsView.vue:62–64`：七列表格使用的 `.table-wrap` 没有横向滚动样式，当前全局样式也没有该类定义。设备名称、用户名和两个完整时间字段在窄屏容易挤压或撑出内容区。应给表格容器添加横向滚动及必要的宽度约束，并验证窄屏与长名称场景。
- `UsageRecordsView.vue:58–65`：分页区位于加载状态的 `v-else` 内，点击翻页或修改每页数量后，`loading=true` 会立即销毁当前获得焦点的控件；请求完成重建后也没有恢复焦点。键盘用户连续翻页时会丢失操作位置。应保留分页控件并在加载时禁用，或明确恢复焦点，并补充键盘交互验证。
- `UsageQueryIntegrationTest.java:94–101`：参数非法、普通用户携带 `userId` 和重复参数的测试只覆盖 `/search`，没有覆盖同时新增的 `/lab/usage` 列表接口。虽然当前共享解析函数，但列表端点的授权及参数契约缺乏独立回归保护。应让相关用例同时运行两个端点，至少覆盖跨用户筛选拒绝、非法日期和重复参数。

## 评审原文：Edge Case Hunter

```json
[
  {
    "location": "frontend/src/api/usageQuery.ts:23-25",
    "trigger_condition": "响应包含空行、缺失字段或非法时间字符串",
    "guard_snippet": "if (!data.rows.every(isValidUsageRecord)) throw new Error(\"使用记录响应格式错误\");",
    "potential_consequence": "渲染访问空行或格式化时间时抛错，无法进入错误重试状态"
  },
  {
    "location": "frontend/src/api/usageQuery.ts:4",
    "trigger_condition": "后端返回大于 Number.MAX_SAFE_INTEGER 的 usageId",
    "guard_snippet": "后端以十进制字符串序列化 usageId，前端使用 usageId: string。",
    "potential_consequence": "记录编号被舍入，相邻编号可能成为重复的 Vue 列表键"
  }
]
```

## 评审原文：Verification Gap Reviewer

### 使用记录表格的完成状态、结束时间及秒数缺少有效验证

- **Changed surface:** `frontend/src/views/UsageRecordsView.vue:63` 新增实际结束时间、时长及状态的条件渲染。
- **Impacted consumer or site:** `/usage-records` 页面的记录表格，`frontend/src/views/UsageRecordsView.vue:62`。
- **Existing test evidence:** `Broken-verification gap`：已在 X 全目录按 `UsageQuery`、`searchUsage`、`UsageRecordsView`、`usage-records` 和查询接口路径检索，并完整阅读当前前后端相关测试。`frontend/tests/usage-query-ui.test.mjs:7` 的记录始终为 `IN_USE`，结束时间和时长均为空；第 44 行选择 `COMPLETED` 只改变请求参数，没有返回已完成记录。第 41 行对整个页面断言“使用中”，而筛选下拉框本身始终包含该文字，因此不能保护表格状态展示。
- **Missing verification:** 针对具体表格行，断言已完成记录的上海结束时间、实际秒数和“已完成”；同时断言使用中记录的空值占位及状态。
- **Demonstration:** 将第 63 行结束时间和时长固定显示为 `—`，或将状态单元格固定显示为“已完成”，当前所读测试仍会通过：没有完成记录的展示断言，而“使用中”仍由筛选选项提供。后端集成测试检查接口数据，无法捕获这些前端渲染退化。
- **Consequence:** 已完成记录可能丢失结束时间、时长，或者使用中记录显示错误状态，而常规前端测试仍然通过。
- **Disposition:** `patch` — 在现有 `usage-query-ui.test.mjs` 中增加同时包含两种状态的响应，定位 `tbody tr` 的具体单元格断言；避免以整个页面文字代替记录内容验证。

## AI裁定（逐条、未合并原始发现）

| ID | 裁定 | 依据与路由 |
|---|---|---|
| B1 | maybe-false | 全量读取是已确认基础接口语义；当前无规模或超时证据。潜在medium性能风险，defer待隔离规模压测；不能自行截断结果。 |
| B2 | maybe-false | V3确无排序索引；MySQL是否产生不可接受耗时需EXPLAIN/规模数据。潜在medium，defer；用户明确禁止本轮改迁移。 |
| B3 | false | 当前真实提供方由非null Row DTO、受约束时间/status及内连接生成每行，不能产生所举null/非法时间。此为破坏契约的假想提供方，不是已证明本故事可达错误；不增加防御分支。 |
| B4 | medium | 当前全局仅.equipment-table有滚动，新.table-wrap无滚动；七列长名称可撑宽。patch增加局部滚动/表宽。布局真人浏览器未验证如实保留。 |
| B5 | medium | v-else销毁当前分页DOM可直接由加载路径证明；patch保持分页挂载并禁用，测试焦点保留。 |
| B6 | medium | 共享解析并不能替代入口级权限回归；patch补基础/高级接口本人和他人userId拒绝。基础端点未声明日期/重复参数，不扩展其契约测试。 |
| E1 | false | 与B3独立裁定：真实Row投影及数据库约束不产生示例畸形值；未发现可达渲染错误。 |
| E2 | low | 共享numeric int64契约与JS number确有超安全整数限制，现有自增ID正常规模不易达到；修复须全局契约改字符串，超出用户已确认数字契约且非简单修正。按低影响高复杂度规则拒绝本轮修改，明确保留极值限制。 |
| G1 | medium | 评审已提供有效反例，当前测试确无tbody完成行断言。patch加入两状态、结束上海时间、0及非零秒数和空占位验证。 |

四项patch交回同一实现代理；无用户否决或新业务选择，无规格意图变更。原快照不覆盖。

## 修正与复验结果
修正22:51～22:53，原快照未覆盖。B4/B5/B6/G1已修复；定向新增前端12通过；最终后端147项（140通过7跳过），前端90通过，双端构建通过，证据见verification.md。未运行第二轮正式评审；主代理读码和完整回归为首轮复验。

