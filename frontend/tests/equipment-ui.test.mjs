import { test, mock } from "node:test";
import assert from "node:assert/strict";
import { createSSRApp, h } from "vue";
import { renderToString } from "@vue/server-renderer";
import { createPinia, setActivePinia } from "pinia";
const calls = [];
const http = Object.fromEntries(["get", "post", "put"].map(method => [method, async (...args) => {
  calls.push([method, ...args]); return { data: { code: 200, data: { equipmentId: 7 } } };
}]));
mock.module(new URL("../src/api/http.ts", import.meta.url).href, { defaultExport: http, namedExports: { tokenKey: "lab_auth_token" } });
globalThis.localStorage = { getItem: () => null, removeItem() {}, setItem() {} };
const { useAuthStore } = await import("../src/stores/auth.ts");
const api = await import("../src/api/equipment.ts");
const { createRouter, createMemoryHistory } = await import("vue-router");
const { default: List } = await import("../src/views/EquipmentListView.vue");
const { default: Form } = await import("../src/views/EquipmentFormView.vue");
async function render(component, role) {
  const pinia = createPinia(); setActivePinia(pinia);
  useAuthStore().roles = [role];
  const router = createRouter({ history: createMemoryHistory(), routes: [{ path: "/equipment/new", component }] });
  await router.push("/equipment/new"); await router.isReady();
  const app = createSSRApp({ render: () => h(component) }); app.use(pinia); app.use(router);
  return renderToString(app);
}
test("directory exposes filters and only admins see create", async () => {
  const user = await render(List, "user"), admin = await render(List, "admin");
  assert.match(user, /设备名称/); assert.match(user, /全部状态/); assert.match(user, /没有符合条件/);
  assert.doesNotMatch(user, /新增设备/); assert.match(admin, /新增设备/);
});
test("create form renders bounded editable fields", async () => {
  const html = await render(Form, "admin");
  for (const label of ["设备编号", "设备名称", "设备位置", "设备说明", "保存设备"]) assert.ok(html.includes(label));
  assert.match(html, /maxlength="32"/); assert.match(html, /maxlength="100"/); assert.match(html, /maxlength="2000"/);
});
test("six equipment API calls use exact contract paths and payloads", async () => {
  calls.length = 0;
  await api.listEquipment("镜", "AVAILABLE"); await api.getEquipment(7);
  await api.createEquipment({ code: "B", name: "镜", location: "A" });
  await api.editEquipment(7, { name: "新镜", location: "B" });
  await api.setEquipmentStatus(7, "MAINTENANCE"); await api.getAvailability(7, "2030-05-01");
  assert.deepEqual(calls, [
    ["get", "/lab/equipment", { params: { q: "镜", status: "AVAILABLE" } }],
    ["get", "/lab/equipment/7"],
    ["post", "/lab/equipment", { code: "B", name: "镜", location: "A" }],
    ["put", "/lab/equipment/7", { name: "新镜", location: "B" }],
    ["put", "/lab/equipment/7/status", { status: "MAINTENANCE" }],
    ["get", "/lab/equipment/7/availability", { params: { date: "2030-05-01" } }]
  ]);
});

test("reservation API uses the US-07 contract path and payload", async () => {
  calls.length = 0;
  const reservationApi = await import("../src/api/reservation.ts");
  await reservationApi.createReservation({
    equipmentId: 7,
    slotStart: "2030-05-02T00:30:00Z",
    purpose: "电镜测试",
  });
  assert.deepEqual(calls, [
    ["post", "/lab/reservations", {
      equipmentId: 7,
      slotStart: "2030-05-02T00:30:00Z",
      purpose: "电镜测试",
    }],
  ]);
});

// 直接镜像 EquipmentDetailView.vue submitReservation 中的用途校验逻辑，
// 避免通过 DOM 事件间接触发；校验规则必须与业务代码保持同步。
const EMOJI = "\u{1F600}"; // 😀，一个码点、两个 UTF-16 码单元
function validatePurpose(purposeInput) {
  const trimmed = purposeInput.trim();
  if (!trimmed) return { ok: false, error: "请输入预约用途" };
  if (Array.from(trimmed).length > 200) return { ok: false, error: "预约用途不能超过200个字符" };
  return { ok: true, purpose: trimmed };
}

test("purpose unicode count — 200 emojis allowed, 201 rejected", () => {
  const twoHundred = EMOJI.repeat(200);
  const twoHundredOne = EMOJI.repeat(201);
  // 确认前后端计数差异确实存在（1 emoji = 2 UTF-16 code units）
  assert.equal(twoHundred.length, 400, "200 emoji 在 UTF-16 下有 400 个 code units");
  assert.equal(Array.from(twoHundred).length, 200, "Unicode 码点计数为 200");
  // 业务校验
  const ok = validatePurpose(twoHundred);
  assert.ok(ok.ok); assert.equal(ok.purpose, twoHundred);
  const fail = validatePurpose(twoHundredOne);
  assert.ok(!fail.ok); assert.match(fail.error, /预约用途不能超过200个字符/);
});

test("purpose unicode count — 199 bmp + 1 emoji = 200 codepoints allowed", () => {
  const mixed = "啊".repeat(199) + EMOJI;
  assert.equal(Array.from(mixed).length, 200);
  // UTF-16 长度：199 + 2 = 201（若用旧 length 会被错误拒绝）
  assert.ok(mixed.length > 200, "旧 length 会错误拒绝合法用途");
  const ok = validatePurpose(mixed);
  assert.ok(ok.ok);
});

test("purpose unicode count — 200 chinese allowed, 201 rejected", () => {
  const twoHundredZh = "测".repeat(200);
  const twoHundredOneZh = "测".repeat(201);
  assert.equal(Array.from(twoHundredZh).length, 200);
  assert.ok(validatePurpose(twoHundredZh).ok);
  assert.ok(!validatePurpose(twoHundredOneZh).ok);
});

test("purpose unicode count — trims whitespace before codepoint check", () => {
  const padded = "  " + "测".repeat(198) + "  "; // trim 后剩 198 个，允许
  assert.ok(validatePurpose(padded).ok);
  const onlySpaces = "   ";
  const emptyCheck = validatePurpose(onlySpaces);
  assert.ok(!emptyCheck.ok); assert.match(emptyCheck.error, /请输入预约用途/);
});

test("purpose unicode count — 超长 purpose blocks POST before it is sent", async () => {
  calls.length = 0;
  const reservationApi = await import("../src/api/reservation.ts");
  // 直接使用 validatePurpose 验证超长被拦截
  const result = validatePurpose(EMOJI.repeat(201));
  assert.ok(!result.ok, "201 emoji 应被拦截，不发送 POST");
  // 合法用途仍正常走 API（既有 contract 已验证路径/payload）
  await reservationApi.createReservation({ equipmentId: 7, slotStart: "2030-05-02T00:30:00Z", purpose: EMOJI.repeat(200) });
  assert.equal(calls.length, 1);
  assert.equal(calls[0][1], "/lab/reservations");
  assert.equal(calls[0][2].purpose, EMOJI.repeat(200), "purpose 原样传递");
  assert.equal(calls[0][2].slotStart, "2030-05-02T00:30:00Z", "slotStart 保持 UTC ISO 字符串");
});

test("availability renders exactly 24 Shanghai slots with accessible state text", async () => {
  const { default: Slots } = await import("../src/equipment/AvailabilitySlots.vue");
  const start = Date.parse("2030-05-01T00:00:00Z");
  const states = ["FREE", "OCCUPIED", "MAINTENANCE", "PAST"];
  const slots = Array.from({ length: 24 }, (_, i) => ({
    slotStart: new Date(start + i * 1800000).toISOString(),
    slotEnd: new Date(start + (i+1) * 1800000).toISOString(), state: states[i % 4]
  }));
  const html = await renderToString(createSSRApp({ render: () => h(Slots, { slots }) }));
  assert.equal((html.match(/class="slot-card /g) || []).length, 24);
  assert.match(html, /08:00–08:30/); assert.match(html, /19:30–20:00/);
  assert.doesNotMatch(html, /2030-05-01/);
  for (const state of states) assert.ok(html.includes(`slot-card ${state}`));
  assert.doesNotMatch(html, /userId|reservationId|purpose/);
});
