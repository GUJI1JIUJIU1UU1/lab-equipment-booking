---
title: '已接受US-11/12增量整合及联合验证'
type: chore
created: '2026-11-30'
status: done
route: dispatch
review_loop_iteration: 0
baseline_commit: 'f529be64d714e8724f98fb55e95ba7e5024535dc'
context: ['{project-root}/_bmad-output/project-context.md']
---

<frozen-after-approval reason="本次用户已明确授权本地整合与必要验证，无新增业务取舍；不重复请求批准">

## Intent

把已接受的X/US-11和Y/US-12增量并入原项目，使登记、记录查询和统计可在同一应用使用。只整合既有业务，不重新开发故事。实验成绩与整合阶段分别记录，最终停在待联合人工验收。

## Boundaries & Constraints

保护A/B/C、US-10、旧测试、迁移、依赖版本、原运行配置和现有服务；禁止提交、推送、重置、改decision-log、整目录覆盖。新服务仅连接独立MySQL，合成数据不代表人工通过。先备份，再写入前核对哈希，防止覆盖并行改动。需要改变规则或受保护逻辑时停止。

## I/O & Edge-Case Matrix

| 场景 | 预期 |
|---|---|
| 普通用户 | 可见登记和记录，记录仅本人；统计HTTP403且路由拦截 |
| 管理员 | 可见记录和统计；登记仍被拦截 |
| 匿名 | 三页均遵守原登录保护，API401 |
| 本人有效批准预约 | 开始后记录为IN_USE，统计完成数/秒数不增；结束后COMPLETED，统计完成数增1、秒数与持久化结果一致 |
| 重复结束 | 不改变记录或重复累计统计 |
| 查询日期 | 沿用上海预约开始日期、首尾包含最多31天，UTC时间，稳定排序 |

</frozen-after-approval>

## Code Map

- `experimentA/organizer/frozen/X-accepted-20261130/source`：99文件的已接受X工程；只取相对89文件共同基线的增量。
- `experimentA/organizer/frozen/Y-accepted-20261130/source`：97文件的已接受Y工程；同样提取增量。
- `experimentA/organizer/integration-20261130-173246/before`：476个原项目Git可见文件的整合前备份，含已有未提交成果；manifest含哈希及Git状态。
- `frontend/src/App.vue`、`src/router/index.ts`、`package.json`：三处共同入口，必须合并，不能择一覆盖。
- `backend/src/main/java/com/lab/share/auth/usage/UsageQuery*`、`statistics/*`：两组独立实现；不改US-10的UsageController/Service/Repository。

## Tasks & Acceptance

- [x] 两组新增后端、前端API/页面/专用测试文件：按已接受快照复制，已有文件须哈希检查。
- [x] 三处共同入口：保留使用登记，加两角色使用记录、仅管理员使用统计；两个测试文件各纳入一次。
- [x] `frontend/tests/usage-integration-routing.test.mjs`：用真实App/路由新增联合菜单与权限验证，不修改旧测试。
- [x] 组织者隔离副本：回归、双构建、MySQL真实HTTP登记→查询→统计检查；提供新的浏览器端口及合成待操作预约。
- [x] 原故事、sprint、D交接和实验材料：记录review/待联合人工验收；实验副本done与原项目集成明确区分。

Given 整合前备份，When 比较整合结果，Then 旧业务/测试/迁移/依赖/配置哈希不变，新增故事代码与接受快照一致，只有授权入口及新增联合测试改变。

Given 隔离合成预约，When 完成实际开始/结束并查询，Then 记录和统计一致，角色拒绝正确，保留未开始预约供用户操作。

## 当前交付状态

US-11：done；US-12：done。本规格是原项目两故事的共同整合实施规格；X原规格已在副本完成，Y未追补伪造的上游规格。用户于本次消息明确接受联合交付，记录时间 2026-11-30T19:19:47.858420+08:00。验收原话及源码哈希见 `evidence/experiment-a/integration/acceptance.json`。下方Intent、任务和审查日志中的“待验收”保留为整合实施阶段原记录。

## Implementation Notes

本轮已读实际bmad-build并成功渲染；按freeform整合任务执行。dirty分支与规格继续实施已获本条明确授权，覆盖技能默认重复确认；不生成新的业务规则。临时工具/依赖/启动材料留在忽略目录。整合代码审查只审合并入口及新增联合测试，不重新评审冻结故事。

实施分工：本次实施代理只负责前三项源码增量合并和新增联合前端测试，完成后返回；后两项环境、全量验证和文档由主会话随后完成，避免并发写入。代理不得运行Git写操作，不写数据库，不更改快照或其他文档。可在组织者独立临时目录执行新增测试；默认Windows沙箱读取如失败，使用获准的require_escalated只读/本任务写入方式，不改权限。

## Spec Change Log

## Review Triage Log

2026-11-30：bmad-build 三个独立审查层（blind、edge、verification）检查本次3处公共入口合并及新联合路由测试，均未提出有效新发现。16个导入文件另以接受快照哈希核对。审查范围是整合增量，不冒充重新全审US-11/12。结果见 `evidence/experiment-a/integration/review-results.json`。用户明确禁止默认提交和直接done，故保持in-review，等待联合人工验收。

## Verification

隔离副本 `.environment/toolchain.ps1 -Task backend-test/frontend-test/backend-build/frontend-build`；新增前端联合测试进入常规命令。独立MySQL核对真实令牌、三接口链路、归属和统计一致性。真实浏览器联合验收由用户完成，自动化不替代接受。


整合验证：后端160通过/7跳过、前端120通过、双构建通过；MySQL链路与UTC读回通过，人工预约未开始。辅助脚本默认form的失败已单列environment-incident，未改业务。新增联合测试7项通过。人工联合接受尚未发生。
