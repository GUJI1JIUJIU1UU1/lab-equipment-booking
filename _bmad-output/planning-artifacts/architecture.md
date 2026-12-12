# 系统架构

## 系统边界与组件

系统采用模块化单体。Vue 3 通过 JSON/Bearer 接口访问同一 Spring Boot 应用，应用通过 Flyway 管理同一 MySQL 8 库。沿用 A 的工程入口 `backend/`、`frontend/` 及认证实现。账号 A、设备 B、预约 C、实际使用 D 各自维护所属数据，跨模块调用传业务标识与必要状态。

### 模块化单体与模块依赖

系统采用模块化单体作为设计范式：A、B、C、D 在同一 Spring Boot进程和同一MySQL库中部署，共享工程入口、JWT身份组件和事务基础设施，但仍按业务归属划分写入责任。

```mermaid
flowchart LR
  Vue[Vue 3] --> API[Spring Boot /lab API]
  API --> A[A: 账号与身份]
  API --> B[B: 设备与可用时段]
  API --> C[C: 预约与审批]
  API --> D[D: 实际使用与统计]
  A --> DB[(MySQL 8)]
  B --> DB
  C --> DB
  D --> DB
  B -->|读取有效占用| C
  D -->|读取预约归属、状态及时间| C
  C -->|核对设备状态和标识| B
  C -->|复用 userId 和权限身份| A
  D -->|复用 userId 和角色身份| A
```

模块边界和依赖规则：

| 模块 | 主要归属数据 | 可依赖模块 | 不负责的数据写入 |
| --- | --- | --- | --- |
| A | sys_user、auth_session、身份、角色、资料、启停状态 | 无业务下游依赖 | 不维护设备、预约或使用状态 |
| B | lab_equipment、设备维护状态、可用时段投影 | A 的身份；只读 C 的有效占用 | 不创建、取消、批准、驳回或过期预约 |
| C | lab_reservation、预约状态、审批和取消记录 | A 的身份；B 的设备标识与状态 | 不维护设备资料、不维护实际使用记录 |
| D | 实际使用记录、使用状态、实际时长 | A 的身份；只读 C 的预约归属、状态及时间；只读 B 的设备标识 | 不修改预约状态为完成，不维护设备资料 |

跨模块调用传业务标识和必要状态，不传或依赖客户端提交的归属字段。共享表写入只由数据归属模块执行；B只读C的有效占用，C只核对B的设备状态，D在US-10首次开始时检查C的批准预约；US-11按权限读取关联记录，US-12读取范围内全部五种状态的预约及其使用记录，不将统计查询限于批准预约。D只读B的设备标识和展示信息，US-11/12不写入共享业务状态。

| ADR | 需求 | 采用方案及依据 | 被否决的备选方案及理由 | 验证 |
| --- | --- | --- | --- | --- |
| ADR-01 | FR-01～12，NFR-04 | 单体后端和一个 MySQL 库，模块间用服务接口协作，可在一次事务内保护相关写入 | 分拆成独立服务会增加部署和跨服务事务成本 | 用 README 在干净环境启动并执行端到端流程 |
| ADR-02 | FR-01～12，NFR-02 | 复用 A 的 Bearer 认证、`admin/user` 权限和响应格式，服务端校验角色及资源归属 | 由 Vue 隐藏操作作为权限控制，直接请求时没有保护 | 匿名读取、普通用户管理请求、他人记录与管理员授权查询 |
| ADR-03 | FR-04、FR-05 | int64 主键用于引用，业务 `code` 只在创建时写入，使用数据库唯一约束 | 只查重再插入，会在并发请求中出现竞态 | 重复编号、编辑字段白名单、写后查询 |
| ADR-04 | FR-06～12，NFR-01、03 | 时段按上海日期切成24槽，UTC保存并返回。B读取C的有效占用；D查询与统计按预约开始的上海日期取范围，完成时长按实际起止计算 | 给B维护第二份可用性表，会在取消、驳回或过期后失去一致性 | 边界、占用及释放、已过时间、维护状态、跨午夜归属和UTC读回 |
| ADR-05 | FR-06～10，NFR-01 | 活跃预约用 `(equipment_id, active_slot)` 唯一键。涉及维护、预约、审批和开始使用时，按设备行、预约行的顺序加锁，锁内重新校验 | 服务端先读再写，无法阻止重复占用或维护与新预约交叉提交 | 在 MySQL 用独立连接复测抢占和维护竞争 |
| ADR-06 | FR-04、07、10，NFR-04 | 沿用 Flyway 编号迁移。先账号及设备，再预约与使用。保留 ID 和历史数据 | 由 Hibernate 自动修改已部署的表，升级步骤和现有数据变更难以审查 | 空库应用迁移，V1 库原地升级并保留账户 |

## 数据与事务设计

| 数据 | 归属 | 键与约束 |
| --- | --- | --- |
| sys_user、auth_session | A | 复用 V1。会话关联用户，保留历史账号标识 |
| 设备 | B | int64 主键、业务编号唯一、名称、位置、说明、AVAILABLE/MAINTENANCE |
| 预约 | C | 外键关联用户及设备；起止为 UTC；状态、用途、审批记录和取消时间；活动槽为 PENDING/APPROVED 的开始时间，其余为 NULL |
| 实际使用 | D | 主键和唯一的预约外键；开始、结束、时长、备注、IN_USE/COMPLETED；设备和用户通过预约追溯 |

预约竞争由数据库兜底。C 修改预约状态与释放槽位在同一事务完成，过期更新不能因随后业务拒绝而被回滚。B 可用性读取只投影时间和槽状态。D 开始使用需检查归属、批准状态、设备和时段，已开始的使用可在维护时结束。审批、预约和使用写入服务由各所属模块负责。

跨模块变更同步核对 `docs/contracts/` 下的接口、OpenAPI、故事和验收测试。门禁由团队评审后确认。

## C 模块预约与审批技术设计

### 预约状态与过期机制

预约状态转换遵循以下规则：

| 当前状态 | 到达开始时间后 | 可执行的状态转换 |
| --- | --- | --- |
| PENDING | 转为 EXPIRED | PENDING -> CANCELLED（未开始取消）、PENDING -> APPROVED（未开始审批通过）、PENDING -> REJECTED（未开始驳回）、PENDING -> EXPIRED（到达开始时间） |
| APPROVED | 保持 APPROVED | APPROVED -> CANCELLED（未开始取消）；已开始后取消返回冲突且不修改状态 |
| CANCELLED | 不再变化 | 不再由过期任务或审批任务修改 |
| REJECTED | 不再变化 | 不再由过期任务或取消任务修改 |
| EXPIRED | 不再变化 | 不再由过期任务、取消任务或审批任务修改 |

PENDING 到达其 `slot_start` 时必须转为 EXPIRED。APPROVED 到达开始时间后保持 APPROVED，不作为过期任务的目标。C 负责持久化预约状态；B 读取有效占用时只投影 PENDING/APPROVED 的未过期占用，不维护第二份占用表。

过期采用后台定时任务与查询时检查相结合：

- 定时任务负责全局持久化过期状态。
- 查询或写操作按其作用域执行必要的过期兜底，防止定时任务延迟或多实例重叠时继续产生错误状态。
- `/lab/reservations/mine` 和 `/lab/reservations/{reservationId}` 使用统一的响应 DTO 状态投影：数据库状态为 PENDING 且 `slotStart <= now` 时，响应状态临时显示为 EXPIRED。
- 状态投影不修改数据库实体，也不修改数据库 `lab_reservation.status`；临时显示 EXPIRED 不代表数据库已经提交过期状态或释放 `active_slot`。
- 定时任务提交状态更新后，V2 的虚拟生成列会自动将 `active_slot` 置为 NULL，不手动维护该列。

### 定时任务设计

定时任务由 C 模块使用 Spring Boot `@Scheduled` 实现。第一版建议参数：

- `fixedDelay=60_000`，即上一次批次结束后 60 秒再执行下一次。
- 每批最多处理 100 条候选 PENDING 预约。
- 每批使用独立事务并在提交后结束锁范围。
- 不使用 MySQL `GET_LOCK()`；第一版依靠行锁和条件 UPDATE 保证幂等与多实例正确性。
- 候选按 `equipment_id ASC, reservation_id ASC` 排序，使设备行和预约行始终按统一顺序加锁。

当前实现采用上述60秒与100条参数：调度见 `ReservationExpirationScheduler`，批量控制见 `ReservationExpirationService`。这是运行配置，不作为已验证的吞吐量或性能结论。候选查询只读取待处理ID；锁定和再次确认后再执行带状态及时间条件的UPDATE。

批量过期伪代码：

```text
查询最多 100 条：
  PENDING
  slotStart <= 当前候选时间
按 equipment_id、reservation_id 排序

开启独立事务
按 equipment_id 升序锁设备行
按 equipment_id、reservation_id 升序锁预约行
重新通过 Clock 获取 nowUtc
重新读取预约状态和 slotStart
若仍为 PENDING 且 slotStart <= nowUtc：
  UPDATE lab_reservation
  SET status='EXPIRED'
  WHERE reservation_id=?
    AND status='PENDING'
    AND slot_start<=?
提交事务
```

定时任务、查询兜底和写操作的重复执行必须保持幂等：

```sql
UPDATE lab_reservation
SET status = 'EXPIRED'
WHERE reservation_id = ?
  AND status = 'PENDING'
  AND slot_start <= ?;
```

受影响行数为 0 表示预约已经被取消、驳回、批准或其他过期任务处理，不覆盖其他状态。

### 查询入口与过期兜底的事务边界

定时任务负责全局持久化，查询入口只按接口作用域提供必要兜底，不触发全表无限扫描：

| 入口 | 事务范围 | 到期 PENDING处理 | 查询约束 |
| --- | --- | --- | --- |
| GET `/lab/reservations/mine` | 当前登录用户范围，每次最多处理一批已到期 PENDING | 最多持久化本人候选记录；数据库未持久化记录允许由响应DTO投影为EXPIRED | 普通用户和管理员调用均只查询本人记录，不扩大数据范围 |
| GET `/lab/reservations/pending` | 管理员待审批范围，每次最多处理一批已到期 PENDING | 刷新候选后仍查询未开始PENDING，不无限循环处理积压 | 查询结果始终排除 `slotStart <= now` 的 PENDING |
| GET `/lab/reservations/{reservationId}` | 只处理目标预约和目标设备 | 目标 PENDING已到期时可持久化为EXPIRED；普通用户先校验归属 | 普通用户只本人，管理员详情按现有契约授权 |
| POST `/lab/reservations/{reservationId}/cancel` | 只处理目标预约和目标设备 | PENDING已到期时持久化为EXPIRED并提交后返回409；APPROVED已到期保持APPROVED并返回STARTED_CONFLICT | 不扩大本人预约之外的作用域 |
| PUT `/lab/reservations/{reservationId}/review` | 只处理目标预约和目标设备 | PENDING已到期时持久化为EXPIRED并提交后返回409；未开始PENDING才允许批准或驳回 | 先锁设备行并读取状态，再锁预约行；不重复锁设备 |

`/pending`建议分为第一个最多处理100条的独立过期事务和第二个只查询未开始PENDING的只读事务，两个事务由代理调用两个独立Bean或等价的显式TransactionTemplate边界执行，不依赖同类内部调用。第一批未处理的到期记录仍由定时任务继续处理；查询结果通过 `slotStart > now` 时间过滤，而不是无限循环批量锁定。

### 数据库事务与并发控制

C 模块继续遵循 ADR-05 和 R-07：

1. 开启事务。
2. 按 `equipment_id ASC` 锁定设备行。
3. 按 `equipment_id ASC, reservation_id ASC` 锁定相关预约行。
4. 锁定后重新通过注入的 `Clock` 获取 UTC 时间。
5. 使用最终时间校验状态、时段和设备状态。
6. 使用条件 UPDATE 执行状态转换。
7. 提交事务。

不允许先锁预约行再等待设备行，也不允许在多个设备间使用不稳定的加锁顺序。服务中的批量候选必须先按设备排序，再按预约排序。

所有状态转换均使用状态及时间条件：

- PENDING -> EXPIRED：要求状态仍为 PENDING且 `slotStart <= now`。
- PENDING -> APPROVED：要求状态仍为 PENDING且 `slotStart > now`。
- PENDING -> REJECTED：要求状态仍为 PENDING且 `slotStart > now`。
- PENDING/APPROVED -> CANCELLED：要求状态仍为对应状态且 `slotStart > now`。

过期和取消时不手动更新 `active_slot`。状态更新提交后由 V2 的虚拟生成列自动释放槽位。所有有效占用仍由 `(equipment_id, active_slot)` 唯一约束兜底。

US-07 提交预约：

- 必须在 `slotStart` 之前提交；`slotStart <= now` 时 HTTP 400。
- `purpose`去除首尾空格后不能为空，有效长度为1～200个字符。
- 获得设备锁后重新通过 `Clock` 获取时间并再次校验。
- 不执行过去时段的过期兜底。
- 保留设备锁、目标槽位冲突检查和数据库唯一约束。
- 未到期 PENDING 和 APPROVED 均为有效占用；命中唯一约束时返回 409/`SLOT_CONFLICT`。

US-08 查询、详情和取消：

- 普通用户和管理员调用 `/mine` 都只查询本人预约，不把 `/mine`扩展为全量预约目录。
- 管理员查看其他用户预约详情遵循现有契约规定的管理员权限范围；不得与 `/mine`混淆为相同查询范围。
- PENDING 未开始可取消，APPROVED 未开始可取消。
- PENDING 已开始先更新为 EXPIRED，事务正常提交后返回 409。
- APPROVED 已开始保持 APPROVED，返回 409/`STARTED_CONFLICT`。
- 重复取消 CANCELLED 返回原预约结果。
- `/mine` 和 `/detail` 可以临时投影到期 PENDING 为 EXPIRED，但数据库实体状态和 `active_slot` 不在投影阶段修改。

US-09 审批和驳回：

- 只允许未开始的 PENDING。
- 锁定设备和预约后重新获取 UTC 时间；如果已到开始时间，先持久化 PENDING -> EXPIRED，正常提交后返回 409。
- APPROVE 要重新校验设备为 AVAILABLE。
- REJECT 要校验驳回原因非空且不超过 200 字符。
- 驳回不要求设备处于 AVAILABLE。
- 驳回、取消、过期均修改状态并依靠生成列释放占用；同动作重复审批返回200及原结果且不重写审计字段，跨动作或已取消、已过期预约审批返回409。

### 锁后时间校验与事务异常

注入的 `Clock` 是每个事务的统一 UTC 时间来源。Service 不应复用请求进入方法、候选查询或等待数据库锁之前取得的旧时间。

推荐 Service 和 Controller 职责：

- Service 在 `@Transactional` 方法内锁定行、读取状态、执行条件 UPDATE，并返回领域结果。
- Service 不通过抛出业务 RuntimeException 来回滚需要持久化的过期状态。
- 事务正常提交后，Controller 再将到期、状态冲突等领域结果映射为 HTTP 409。
- 业务校验如缺少驳回原因、过去时段等仍可由领域结果或校验异常处理。

死锁重试放在事务外：

- 使用独立重试服务和独立的 `@Transactional` 单次事务服务。
- 单次事务失败并回滚后最多重试一次。
- 重试时重新开启事务、重新获取设备行和预约行锁、重新通过 `Clock` 获取时间并重新读取状态。
- 不在已回滚事务中继续数据库操作，不无限重试。
- 定时任务第二次失败时跳过本批，下一轮继续处理。

### 查询响应与状态展示

`/lab/reservations/mine`、`/lab/reservations/pending` 和 `/lab/reservations/{reservationId}` 不改变现有的用户归属、管理员权限和分页规则。

预约响应 DTO 对 PENDING 的显示规则为：

- 数据库状态为 PENDING且 `slotStart <= now`：响应状态临时显示为 EXPIRED。
- 数据库状态已经是 APPROVED、CANCELLED、REJECTED 或 EXPIRED：直接返回数据库对应状态。

该临时投影只影响响应，不持久化状态，也不代表 `active_slot` 已释放。剩余未持久化的到期 PENDING 由定时任务继续全局清理，已持久化后数据库状态与响应展示自然一致。

### FR/NFR 与架构决策追溯

| 需求 | Epic / User Story | 主要架构约束 | 验证状态 |
| --- | --- | --- | --- |
| FR-01～03 / NFR-02 | E1 / US-01～03 | ADR-02；A 维护 JWT、令牌摘要、角色和停用状态；服务端校验归属与角色 | E1三个故事已完成并纳入主项目；认证断言与历史结果见[A验证](../../docs/verification.md)及[补充追溯](../../docs/member-a/README.md) |
| FR-04～05 | E2 / US-04～05 | ADR-03；设备int64主键和编号唯一约束；V1/V2迁移；JDBC/JPA只校验结构 | 设备维护、检索及详情已交付；接口、页面与MySQL验证范围见[B交接](../../docs/B-module-handoff.md) |
| FR-06 / NFR-03 | E2 / US-06 | ADR-04；Shanghai日期和UTC时间；B只读C的有效占用，不维护第二份占用表 | 维护状态和时段查询已实现；[NFR专项](../../evidence/nfr/README.md)已按100设备／1000预约验证，列表p95为7.4759ms、可用性6.7174ms |
| FR-07 / NFR-01 | E3 / US-07 | ADR-05；设备行→预约行锁；（equipment_id, active_slot）唯一约束；锁后Clock校验；数据库冲突映射为SLOT_CONFLICT | US-07已实现；原H2与MySQL历史结果保留。[新增NFR专项](../../evidence/nfr/README.md)补齐10独立连接×20轮及HTTP抢占、60轮状态竞争、终态与锁后边界断言，逐轮输出已留存 |
| FR-08 | E3 / US-08 | ADR-02、ADR-04、ADR-05；本人归属；取消状态转换；重复取消幂等；DTO临时投影不改实体 | US-08 已实现；H2 覆盖取消/过期/并发与权限；验收库 DB1–DB4 与真实 InnoDB 死锁未专项验证 |
| FR-09 / NFR-01、NFR-02 | E3 / US-09 | ADR-05；只审批未开始PENDING；设备行锁阶段读取设备状态；预约行锁后锁内校验；到期PENDING先提交EXPIRED再返回409 | US-09 已实现；后端 93 + 前端 44 测试通过、B1–B6 浏览器人工验收与 B7 后端自动化 404 防泄露测试通过；真实 InnoDB 死锁未专项验证 |
| FR-10～12 / NFR-02、04；NFR-01相关一致性 | E4 / US-10～12 | ADR-02/04/05/06；D通过预约关系读取归属、状态及时间；首次开始检查批准，统计读取全部状态；预约外键唯一、UTC及上海日期规则 | 2026-11-30已整合并获联合人工接受，三个故事及Epic4为done；后端160通过/7跳过、前端120通过、双构建及隔离MySQL证据见[D交接](../../docs/D-module-handoff.md)。D证据不替代C并发、B性能或NFR-04组员在干净环境的实际复现记录 |

架构追溯中的“已实现或已有证据”只限现有工作区和交接记录能直接确认的范围；不把PRD、架构目标或待验证性能指标标记为已通过。


## A模块局部ADR补充

保留全组ADR-01～ADR-06；A的ADR-A-01～05为回溯细化，不替换全组决策。可撤销JWT、字段白名单及响应形状关联ADR-02；用户唯一约束与用户行锁是A的数据一致性细化，不替换ADR-05的设备→预约锁；隔离验证关联ADR-06及NFR-04。备选、代价、代码和测试见[A局部ADR](../../docs/member-a/source/docs/architecture-decisions.md)。其中代码采用事实与当时人工决策证据分别保留。
