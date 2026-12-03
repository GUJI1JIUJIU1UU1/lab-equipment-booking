> A模块来源归档：保留原阶段内容与结论；其中“当前”“待执行”等描述指原交付阶段，不代表全组当前状态。当前整合说明见[A材料入口](../../../../README.md)。相对链接已按归档位置调整。

---
title: 'US-02 本人资料：实验 X'
type: feature
created: '2026-11-24'
status: in-review
route: dispatch
review_loop_iteration: 0
baseline_commit: NO_VCS
context:
  - '{project-root}/_bmad-output/project-context.md'
  - '{project-root}/docs/contracts/openapi.json'
---

<frozen-after-approval reason="human-owned intent">

## Intent

实验副本已有登录与数据模型，资料页面和读写接口尚未实现。完成 US-02：用户维护本人资料，保存后刷新一致。

## Boundaries & Constraints

始终复用现有认证、DTO、响应、样式和用户行锁；仅修改实验 X。禁止访问其他副本或原成品，禁止实现用户管理、修改角色、删除数据或变更迁移。

## I/O & Edge-Case Matrix

| 场景 | 输入/状态 | 预期 | 错误 |
| --- | --- | --- | --- |
| 读取 | 已登录 | GET /system/user/profile，data为本人 | 无认证401 |
| 保存 | 合法nickName/email/phonenumber/sex | PUT后再GET一致，他人不变 | 非法字段400 |
| 校验 | 空姓名、非法邮箱/手机号/sex | 不写入 | 400 |
| 注入 | role/status/userId/password | 拒绝未知字段 | 400 |
| 竞态边界 | 更新时账号停用 | 行锁重读状态，不恢复旧状态 | 401 |
| 页面 | 加载、编辑、保存、失败、刷新 | 正确回显、明确提示；按钮防重复 | 显示错误 |

</frozen-after-approval>

## Code Map

- backend/src/main/java/com/lab/share/auth/controller/AuthController.java：复用CurrentUser；添加资料GET/PUT。
- backend/src/main/java/com/lab/share/auth/service/AuthService.java：已有profile读取；新增事务更新，复用lockById和view。
- backend/src/main/java/com/lab/share/auth/dto/AuthDtos.java：已有ProfileInput校验，禁止扩大白名单。
- frontend/src/api/account.ts：添加资料请求；http.ts已有Bearer处理。
- frontend/src/views/ProfileView.vue：占位页；参考登录页/公共样式与auth store。
- backend/src/test/resources/application-test.yml：隔离H2；DEV-ENV.txt为工具路径。

## Tasks & Acceptance

- [x] controller/service：实现资料读取与白名单更新。
- [x] account.ts/ProfileView.vue：实现可操作资料表单。
- [x] backend/src/test：覆盖矩阵全部接口边界，保留原认证行为。
- [x] 运行后端测试与前端构建，保存原始日志。
- Given两个用户，when一人更新并重读，then只更新本人。
- Given已登录用户，when非法或越权字段提交，then拒绝且数据不变。
- Given正常表单，when保存或刷新，then显示后端持久化结果。

## Implementation Notes

## Spec Change Log

## Review Triage Log

## Verification

使用DEV-ENV.txt中的Maven与依赖缓存运行H2测试；frontend执行npm ci及npm run build。不得用静态推演替代运行。保存命令、退出码和输出；环境阻塞如实报告。当前无不可逆操作、无业务意图缺口；约6个文件含新测试，跨前后端与持久化，采用dispatch。
