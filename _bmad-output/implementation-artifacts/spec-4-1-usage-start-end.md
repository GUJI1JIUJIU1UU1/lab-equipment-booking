---
title: 'US-10 登记开始和结束使用'
type: feature
created: '2026-11-25'
status: done
baseline_commit: 'f529be64d714e8724f98fb55e95ba7e5024535dc'
route: dispatch
review_loop_iteration: 0
context:
  - '{project-root}/_bmad-output/implementation-artifacts/epic-4-context.md'
  - '{project-root}/evidence/us10/user-implementation-request.md'
---

## 当前状态

2026-11-29 用户确认接受当前 US-10 交付，状态为 `done`。用户反馈已完成浏览器实际操作，未发现问题，并确认接受当前交付。实际操作日期未作推断，亦不代表所有边界逐项通过。本次不重跑测试；下方 review / in-review 和“进度最多 review”保留为原实施、修正阶段记录，由本次明确接受交付的指令完成状态收尾。

<frozen-after-approval reason="用户本轮已明确确认查询A、公共接入A、材料同步A和实施授权">

## Intent
为本人批准预约提供独立使用登记页、开始/结束及刷新恢复。用户已明确批准实施，不重复询问常规细节。

## Boundaries & Constraints
只实现US-10；完整授权与禁止范围见context中的用户原文。仅追加V3和D代码；公共代码只改router/index.ts、App.vue、package.json。保护A/B/C、V1/V2、认证和请求库。不得切分支、提交、重置、清理现有文件或升级运行中数据库。MySQL只使用独立测试库、合成数据；不停止现有服务。进度最多review。

## I/O & Edge-Case Matrix
|场景|输入/状态|预期|错误|
|---|---|---|---|
|首次开始|本人APPROVED、非维护、start≤锁后now<end|唯一IN_USE，服务器UTC|非法条件409|
|重复/并发|同预约开始或同记录结束|同ID，首次时间/秒数/备注不改；完成后开始返回原完成记录|不得吞数据库异常|
|结束|本人IN_USE，可超时或维护|COMPLETED，持久化时间差非负整秒|异常不写坏数据|
|权限|匿名/管理员/他人/停用|拒绝，无变化|401/403/404/401|
|单条查询|本人预约有/无记录|200 UsageDetail / data:null；纯读|他人/不存在404|
|输入|{}、空备注、1000码点合法；null、超长、非法类型、未知字段非法|省略备注存空串；不接受归属/实际时间|400|
|刷新/丢响应|按reservationId读取|服务器恢复，查询失败独立展示，重复点击保护|失败不能当未开始|
|前人未结束|下一预约符合条件|可以开始，不增加设备在用限制|无额外限制|
</frozen-after-approval>

## Code Map
- 后端前缀 `backend/src/main/java/com/lab/share/auth/`：复用security/CurrentUser、Clock、ApiException；参考reservation/ReservationRepository的UTC JDBC，设备→预约→使用记录锁序。D读A/B/C表，绝不写。
- application.yml全局non_null；D局部明确保留响应data:null与详情空结束字段，勿改公共配置。
- 前端复用api/reservation.ts的listMyReservations、api/http.ts、stores/auth.ts；请求错误无bizCode，不改公共库。

## Tasks & Acceptance
**Execution:**
- [x] `docs/contracts/02-接口与数据字典.md`、`openapi.json`、US-10故事：同步已确认GET `/lab/usage/by-reservation/{reservationId}`及验收。
- [x] `backend/src/main/resources/db/migration/V3__usage_records.sql`：新增lab_usage，预约外键唯一、状态/非负/完整性检查。
- [x] `backend/src/main/java/com/lab/share/auth/usage/`：控制器、DTO、服务、事务与数据访问；开始/结束沿用原契约路径；锁内先归属与已有记录，再首次开始条件；查询不调用C过期逻辑。
- [x] `frontend/src/api/usage.ts`、`views/UsageRegistrationView.vue`：本人批准预约选择（保留过去预约）、单条状态、备注、刷新与不确定响应恢复；局部样式；三个已授权公共文件最小接入。
- [x] `backend/src/test/java/com/lab/share/auth/usage/`、`frontend/tests/usage-ui.test.mjs`：覆盖矩阵及用户要求，D独立H2库；MySQL隔离迁移/约束/UTC/锁竞争。
- [x] `decision-log.md`追加D-016、D进度、`evidence/us10/`和D实施说明：真实决策、逐字用户请求、命令/输出/失败证据，不冒充原始导出。
**Acceptance Criteria:**
- Given 已批准需求，When 完成D实施，Then 矩阵有实际测试证据，前后端适当回归和前端构建完成；环境阻碍如实列出。
- Given 受保护基线，When 核对diff，Then 仅批准范围变化，无US11/12、开发库迁移或虚构验收。

## Implementation Notes

原实施阶段（2026-11-25）：D Service公开事务方法直接由Spring代理调用，无需额外事务Bean；新增代码均为D范围。最终后端129项、前端69项、MySQL专项7项通过，构建成功。矩阵到实际测试映射见[最终证据](../../evidence/us10/README.md)。本轮三层检查已修正采纳项；用户保留另行独立审查与人工验收，状态不置done、不提交。


## Spec Change Log

- 2026-11-25 本次定向修正：用户明确保留现有实现，补生产 App/router 和 HTTP 时间/上海显示验证，统一 D 页面风格，迁移交接并合并审查记录。仅本次明确授权删除两份重复 Markdown，覆盖原冻结边界中“不得删除”的这两项；其余冻结业务意图不变。保留全部既有权限、幂等、恢复和异步保护；不改迁移/事务/A/B/C/US-11/12，不新增故事。此前实施结论保留为历史，不倒写为本轮结果。

## Review Triage Log

逐项裁定见 [本轮自动检查](../../evidence/us10/review-triage.md)。B1/B2/B3/B5/B6/B7/B9/B10/E1/V1/V2执行D内最小修正；B4/B8经核实不成立。该检查不替代用户另行独立审查和人工验收。

|编号|来源与问题|裁定|依据与处理|
|---|---|---|---|
|B1|越权请求先等待设备锁|medium / patch|UsageService初读后未检查归属，锁超时可能先返回500；加初检并保留锁内复检，补不取锁断言。|
|B2|选择变化等待路由期间旧详情仍可操作|medium / patch|choose先await，旧ready和usage可用；立即清空并关闭操作，再导航。|
|B3|A→B→A写入与查询响应交错|medium / patch|仅比较ID不足以识别操作世代；同步失效旧读取，必要时重查服务器。|
|B4|API未完整校验成功响应结构|false|当前三个后端成功分支固定返回Detail或GET的null；未找到会成功返回{}或非法status的实际调用路径。现有后端契约测试和前端缺data/code检查覆盖本次实际提供方，不为假设的另一服务增加运行时schema系统。|
|B5|成功空预约列表无解释|low / patch|正常用户无批准预约时确实只有空选择框；补加载和空态说明。|
|B6|未来/过期预约仍显示开始按钮|low / patch（仅文案）|用户已选无服务器上下文的方案A，并要求保留旧预约；不以客户端时钟作权威禁用，补首次开始条件提示即可。|
|B7|D写接口未明确各HTTP错误响应|low / patch|default不便于工具读取；补400/401/403/404/409及Error schema，不改实际接口行为。|
|B8|GET内联复制UsageDetail|false|当前字段与UsageDetail一致，未有实际漂移；内联type:object+nullable适配OpenAPI3.0，简单在$ref旁放nullable可能被工具忽略。不为潜在维护问题重构有效契约。|
|B9|固定超时不足以证明锁竞争|medium / patch|工作线程未调度也能超时；增加到达锁操作信号及真实MySQL等待锁证据。|
|B10|结束并发无共同屏障；建议混合开始结束|low / patch（共同屏障）|结束发令同步可直接补强已要求并发；额外混合压测无已证实故障且同一稳定锁序已有开始/结束/重复覆盖，不扩大本轮专项。|
|E1|旧查询覆盖已确认写结果|medium / patch|与B3同根因，但独立保留此条；使旧查询失效并覆盖导航返回同预约。|
|V1|前端mock不验证真实请求路径/ID|medium / patch|验证层已检查：把usageId误用为reservationId也会通过；严格匹配并断言不同ID生命周期。|
|V2|迟到GET成功/失败无测试|medium / patch|现有GET立即返回，移除sequence保护也未被测试发现；增加可控交错响应。|


## Verification
后端使用现有Maven及锁定依赖运行D与原有测试；前端npm test和npm run build。缺依赖按锁定版本补齐，禁止升级。工具默认沙箱可能失败，可用正式require_escalated审批通道；诊断不输出秘密。当前分支feat/member-c-reservation为用户已知起点，遵从不切换指令。
## 本次定向修正任务与验收

- [x] `frontend/tests/usage-routing.test.mjs`：真实 App/router/store，仅 mock HTTP；验证普通用户菜单点击/直达、管理员隐藏/拦截、匿名登录保护。
- [x] `backend/src/test/java/com/lab/share/auth/usage/UsageIntegrationTest.java`：固定 Clock，经 Controller 响应验证实际起止、显式 null、UTC、完成后查询及 JDBC 持久化一致性；补非法路径输入。
- [x] `frontend/tests/usage-ui.test.mjs`：刷新后重挂载，核对跨上海午夜的开始/结束；补写入前失败、列表失败重试，保留旧测试。
- [x] `frontend/src/views/UsageRegistrationView.vue`、`frontend/src/App.vue` 使用登记菜单项：复用既有样式及 lucide 图标，不改业务脚本、公共样式或其他菜单。
- [x] `frontend/package.json`：只扩展 D 测试入口；生产 router 本轮无需改动。
- [x] `docs/D-module-handoff.md`、`evidence/us10/README.md`、`review-triage.md`、`bmad-execution.md`、`decision-log.md` D-016：通用交接命令、证据分阶段、五字段真实决策。迁移信息并更新引用后删除两个获准重复文件。

Given 生产 App/router，When 用户点击菜单或不同身份直接访问 /usage，Then 测试实际执行生产路由和守卫；不以复制的正确路由代替生产配置。

Given 固定 UTC Clock 和已完成记录，When POST 开始/结束及 GET 按预约读取，Then HTTP 时间与数据库持久化一致；刷新页面显示上海时间，测试进程 TZ=UTC。

本轮重新执行后端 133 通过 / 7 MySQL 专项跳过、前端 78 通过 / 0 跳过、构建成功；未重跑数据库专项。保持 in-review，人工验收待完成；D-016 改写待用户核对。

### 本轮 Review Triage Log

|编号|来源与问题|裁定|核对依据与处理|
|---|---|---|---|
|F-B1|超出 JS 安全整数范围的地址参数仅回到 idle|low / 不扩大本次修正|只影响手工构造超大地址；safe-integer 检查已阻止请求。新增参数错误状态会扩大本次限定的界面修正，保留为非阻塞体验建议。|
|F-B2|router.replace 失败会留下 loading|false|生产路由本页仅改变 query，组件已加载；现有守卫捕获身份加载错误并返回重定向，未找到本页实际会抛出的导航路径。不能用人为 mock 拒绝来证明生产缺陷。|
|F-B3|纯读测试中的 PENDING 预约尚未过期|false|固定 Clock 等于 slotStart，C 在 slotStart 即判过期，不必等 slotEnd；原测试已断言 PENDING 不变及无使用记录。Verification 层亦核对并撤回这一候选。|
|F-B4|缺少锁等待期间预约状态变化的专门测试|low / 保留验证边界|现有锁测试覆盖维护和时间，非批准状态另有 4 组测试；UsageService 在设备锁后 lockReservation 再校验状态。本轮未改事务，用户限定本次两类验证缺口，不另扩展竞争矩阵；不声称已覆盖此交错组合。|
|F-B5|只测成功后丢响应，未测写入前失败|medium / patch|新增开始与结束两项用例，失败前不改服务器记录，核对恢复状态、未保存备注及重试成功。|
|F-B6|列表加载失败与重试未验证|medium / patch|新增列表单独失败、URL 选中预约仍可结束、列表恢复后重试测试，未改业务实现。|
|F-B7|生产菜单和路由未验证|medium / patch|新 usage-routing.test.mjs 使用真实 App、router、store，仅替换 HTTP；5 项覆盖菜单点击、普通用户直达、管理员和匿名保护。|
|F-B8|路径参数 400 缺少 D HTTP 验证|low / patch|新增 0、负数、非数字、long 溢出 4 组，对三个真实 Controller 入口断言 400 和无写入。公共异常处理未修改。|
|F-B9|GET 契约未单列 400/Error schema|low / 本次范围外|OpenAPI 已有 default 错误描述，后端 400 由新增用例验证。用户本次未授权接口契约变更（只允许必要文档引用），不改 OpenAPI；后续契约维护可显式补充。|
|F-B10|超长备注缺少辅助技术关联提示|low / patch|D textarea 增加 aria-describedby、aria-invalid 及可播报超长文字，与既有字符计数相连，不改校验规则。|
|F-V1|实际 router/App 未被现有测试执行|medium / patch|Verification 层已搜索并核实；与 F-B7 同根因但逐条保留，真实路由 5 项纳入 npm test。|
