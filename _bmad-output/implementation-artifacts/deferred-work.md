~~- source_spec: `E:\IDEA\Project\bmad\bmad-team-project\_bmad-output\implementation-artifacts\spec-3-2-reservation-cancel.md`~~
  ~~summary: US-07 创建预约缺少每天 08:00–20:00 的服务端时段边界校验。~~
  ~~evidence: PRD 第288行规定每天08:00～20:00，既有 ReservationService.validateSlot 仅校验整点半点、未来时间和七天窗口；属于第三阶段之前的创建逻辑，本轮不扩展修改。~~
  ~~status: 已修复 2026-11-23；ReservationService.validateSlot 新增上海本地时间 08:00 ≤ slotStart < 20:00 校验，ReservationIntegrationTest 新增 rejectsShanghaiBeforeEightAndAtTwenty / acceptsShanghaiAtEightAndAtNineteenThirty 两项边界测试。~~
- source_spec: `E:\IDEA\Project\bmad\bmad-team-project\_bmad-output\implementation-artifacts\spec-3-2-reservation-cancel.md`
  summary: 设备或日期切换时重置预约表单状态，避免沿用旧时段和旧成功提示。
  evidence: EquipmentDetailView 第61行仅重新加载数据，selectedSlot、purpose、reservation 未同步清空；属于既有前端交互，当前阶段明确禁止前端开发。
~~- source_spec: `E:\IDEA\Project\bmad\bmad-team-project\_bmad-output\implementation-artifacts\spec-3-2-reservation-cancel.md`~~
  ~~summary: 前端预约用途的字符计数与后端 Unicode 码点规则不一致。~~
  ~~evidence: EquipmentDetailView 第47、80行使用 UTF-16 length/maxlength，ReservationService 使用 codePointCount，非 BMP 字符会产生差异；留待前端阶段统一。~~
  ~~status: 已修复 2026-11-23；前端 EquipmentDetailView 改为 Array.from(trimmed).length 码点计数并移除原生 maxlength 输入截断，后端 codePointCount 保持不变。~~
- source_spec: `E:\IDEA\Project\bmad\bmad-team-project\_bmad-output\implementation-artifacts\spec-3-2-reservation-cancel.md`
  summary: 时段网格缺少当前选中时段的视觉及无障碍状态。
  evidence: AvailabilitySlots 仅接收 slots 并发出 select，未接收 selectedSlot，也无选中样式或 aria-pressed；属于既有前端交互。
- source_spec: `E:\IDEA\Project\bmad\bmad-team-project\_bmad-output\implementation-artifacts\spec-3-2-reservation-cancel.md`
  summary: 补充 EquipmentDetailView 的渲染和交互测试。
  evidence: 当前前端测试侧重 API 路径和组件 SSR，未覆盖设备/日期切换、提交成功、重复提交及冲突处理；本阶段不开发前端或前端测试。
- source_spec: `E:\IDEA\Project\bmad\bmad-team-project\_bmad-output\implementation-artifacts\spec-3-2-reservation-cancel.md`
  summary: US-07 时区回滚脚本缺少目标旧槽位唯一键冲突预检。
  evidence: 回滚脚本第38–44行直接 UPDATE，只有行数 guard；若目标槽位已被占用会以重复键失败。该脚本与第三阶段取消无关，且本轮禁止数据库/Flyway改动。
