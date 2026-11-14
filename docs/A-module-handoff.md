# A → B/C/D 交接说明

故事：US-01～US-03 / Story 1.1～1.3。接口提供方为 A；按团队安排，D交叉检查，B/C接入身份与普通用户操作时追加核对。

## 统一身份接入

业务控制器必须处于组件扫描范围内。当前启动类位于 com.lab.share.auth；合并时建议移至 com.lab.share，并同步调整实体与仓库扫描。不要重复创建另一套SecurityFilterChain或账号表。

```java
@RestController
@RequestMapping("/lab/reservations")
public class ReservationController {
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public Object create(@AuthenticationPrincipal CurrentUser identity,
                         @Valid @RequestBody ReservationInput input) {
        return reservationService.create(identity.userId(), input);
    }
}
```

这是接入示例，预约服务由C实现。CurrentUser实际类型为 com.lab.share.auth.security.CurrentUser，提供userId()/userName()/role()/isAdmin()。token()仅供A登出使用，业务代码不记录、不返回该值。客户端传入的归属不能代替identity.userId()。

管理操作用 `@PreAuthorize("hasRole('ADMIN')")`。私人资源由所属模块校验归属，不允许访问时返回404；普通用户列表范围必须服务端限制。菜单、前端路由守卫不能代替后端检查。

公共请求位于frontend/src/api/http.ts，自动携带Bearer，401清理身份并返回登录；HTTP200也检查JSON code。各接口字段按契约读取，login的token和getInfo的user位于顶层。

## 数据与迁移

- sys_user.user_id为共享稳定ID，不按数值推断角色。
- user_name唯一，统一小写；role只有admin/user；status的0正常、1停用。
- 展示字段可用userId/userName/nickName，密码和会话不参与业务返回。
- A维护账号与资料，其它模块不写这些字段；不提供删除账号或修改角色接口。
- B/C/D历史外键可引用sys_user(user_id)，不得级联删除历史。
- V1在backend/src/main/resources/db/migration，Flyway自动执行。团队协调后续编号，不修改已在共享环境执行的迁移。
- 首次管理员通过环境变量创建，.env、真实密码、令牌与个人数据库文件不提交。

## 请求与错误检查

| 输入/操作 | 预期 |
| --- | --- |
| 未登录GET /getInfo | HTTP401、code401 |
| user调用GET /lab/accounts/users | HTTP403、code403 |
| 注册额外提交role/userId | HTTP400，不创建账号 |
| 资料写入role/status/userId/password | HTTP400，原字段不变 |
| 重名注册（含大小写变体） | HTTP409，bizCode=USERNAME_CONFLICT |
| 退出后使用刚才令牌 | HTTP401 |
| 停用后使用任意旧令牌 | HTTP401 |
| 重新启用后继续使用旧令牌 | HTTP401，需重新登录 |
| 停用管理员 | HTTP403，账号保持正常 |
| 启停不存在的用户 | HTTP404 |
| 空姓名、非法联系方式/sex | HTTP400 |

列表仍为data数组，没有擅改为rows/total；getInfo为user/roles/permissions。资料返回sex，便于表单回显。

## 契约补充与受影响方

附件OpenAPI的A部分补充到5.0.1-a，B/C/D路径与模型保持原样：注册单独使用RegisterInput；明确用户名3～30位ASCII字符及小写规范、密码8～64字符且UTF-8至多72字节；A写入输入不接受未知字段；手机号可空或11位大陆手机号；User补充sex回显。

原因是初始昵称长度约束、BCrypt字节长度边界与角色/归属注入防护。受影响方为A页面与D检查脚本；只提交已约定字段的B/C/D请求保持兼容。联调前由D与团队核对这些细化规则。若团队需要国际手机号或其它用户名规则，同时调整DTO、表单、OpenAPI与测试。

合并其它页面目录时同步getRouters的component和Vue映射。当前只发布A的真实菜单，B/C/D完成后追加各自菜单。

## 验证与交叉检查

实际测试见verification.md。真实MySQL、团队已有表结构及完整主流程须在共享环境复现后登记，本交付不替代团队人工交叉验收。

AI会话证据可使用当前聊天与输出源码。方案为同库可撤销JWT、用户行锁、白名单DTO、Flyway迁移、H2隔离测试；没有伪造BMAD技能或人工检查记录。
