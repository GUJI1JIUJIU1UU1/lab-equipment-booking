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
  for (const state of states) assert.ok(html.includes(`slot-card ${state}`));
  assert.doesNotMatch(html, /userId|reservationId|purpose/);
});
