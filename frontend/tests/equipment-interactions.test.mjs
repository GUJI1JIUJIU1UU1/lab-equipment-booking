import assert from "node:assert/strict";
import { mock, test } from "node:test";
import { JSDOM } from "jsdom";

const { window } = new JSDOM("<!doctype html><body></body>", { url: "http://localhost/" });
for (const key of ["window", "document", "Element", "HTMLElement", "SVGElement", "Event", "history", "location", "localStorage"]) {
  globalThis[key] = window[key];
}

let respond;
const calls = [];
const http = Object.fromEntries(["get", "post", "put"].map(method => [method, async (path, input) => {
  calls.push([method, path, input]);
  return { data: { code: 200, data: await respond(method, path, input) } };
}]));
mock.module(new URL("../src/api/http.ts", import.meta.url).href, {
  defaultExport: http,
  namedExports: { tokenKey: "lab_auth_token" },
});

const { createApp, h, nextTick } = await import("vue");
const { createPinia } = await import("pinia");
const { createRouter, createMemoryHistory, RouterView } = await import("vue-router");
const { useAuthStore } = await import("../src/stores/auth.ts");
const { default: Detail } = await import("../src/views/EquipmentDetailView.vue");
const { default: Form } = await import("../src/views/EquipmentFormView.vue");
const { default: List } = await import("../src/views/EquipmentListView.vue");

const equipment = id => ({ equipmentId: Number(id), code: `B${id}`, name: `设备${id}`, location: "B01", status: "AVAILABLE" });
const slots = (date, state = "FREE") => [{ slotStart: `${date}T00:00:00Z`, slotEnd: `${date}T00:30:00Z`, state }];
function equipmentResponse(method, path, input) {
  const match = /^\/lab\/equipment\/(\d+)(\/availability)?$/.exec(path);
  assert.ok(method === "get" && match, `Unexpected ${method} ${path}`);
  if (!match[2]) return equipment(match[1]);
  const { date } = input.params;
  return { equipmentId: Number(match[1]), date, serverNow: new Date().toISOString(), slots: slots(date) };
}

async function flush() {
  await new Promise(resolve => setImmediate(resolve));
  await nextTick();
}

async function mount(context, path, role = "user") {
  calls.length = 0;
  const host = document.createElement("div");
  document.body.appendChild(host);
  const router = createRouter({ history: createMemoryHistory(), routes: [
    { path: "/equipment", component: List },
    { path: "/equipment/new", component: Form },
    { path: "/equipment/:id/edit", component: Form },
    { path: "/equipment/:id", component: Detail },
  ] });
  const pinia = createPinia();
  useAuthStore(pinia).roles = [role];
  await router.push(path);
  const app = createApp({ render: () => h(RouterView) });
  app.use(pinia).use(router).mount(host);
  context.after(() => { app.unmount(); host.remove(); });
  await flush();
  return { host, router };
}

function changeDate(host) {
  const select = host.querySelector("select");
  select.selectedIndex = 1;
  select.dispatchEvent(new Event("change", { bubbles: true }));
}

test("changing date or equipment clears the previous reservation slot", async context => {
  respond = equipmentResponse;
  const { host, router } = await mount(context, "/equipment/7");
  host.querySelector(".slot-card").click();
  await flush();
  assert.ok(host.querySelector("input[readonly]").value);
  changeDate(host);
  await flush();
  assert.equal(host.querySelector("input[readonly]").value, "");
  assert.equal(host.querySelector("button[type=submit]").disabled, true);
  host.querySelector(".slot-card").click();
  await router.push("/equipment/8");
  await flush();
  assert.equal(host.querySelector("input[readonly]").value, "");
});

test("refresh clears a selected slot that is now occupied", async context => {
  let occupied = false;
  respond = (...args) => {
    const data = equipmentResponse(...args);
    return occupied && data.slots ? { ...data, slots: slots(data.date, "OCCUPIED") } : data;
  };
  const { host } = await mount(context, "/equipment/7");
  host.querySelector(".slot-card").click();
  occupied = true;
  host.querySelector(".equipment-availability form").dispatchEvent(new Event("submit", { cancelable: true }));
  await flush();
  assert.equal(host.querySelector("input[readonly]").value, "");
  assert.equal(host.querySelector("button[type=submit]").disabled, true);
});

test("availability recovers when the browser date is outside the server booking window", async context => {
  const serverNow = new Date(Date.now() + 86400000);
  const { shanghaiDate } = await import("../src/equipment/time.ts");
  const serverToday = shanghaiDate(serverNow);
  respond = (method, path, input) => {
    const data = equipmentResponse(method, path, input);
    if (!data.slots) return data;
    if (data.date !== serverToday) {
      throw Object.assign(new Error("日期超出可预约范围"), { status: 400, serverDate: serverNow.toUTCString() });
    }
    return { ...data, serverNow: serverNow.toISOString() };
  };
  const { host } = await mount(context, "/equipment/7");
  assert.equal(host.querySelector("select").value, serverToday);
  assert.equal(host.querySelector(".slot-card").classList.contains("FREE"), true);
  assert.equal(host.querySelector("[role=alert]"), null);
  assert.equal(calls.filter(([, path]) => path.endsWith("/availability")).length, 2);
});

test("a pending reservation response does not appear on another date", async context => {
  let finish;
  respond = (method, path, input) => {
    if (method === "post" && path === "/lab/reservations") {
      return new Promise(resolve => { finish = () => resolve({ ...input, slotEnd: slots(input.slotStart.slice(0, 10))[0].slotEnd, status: "PENDING" }); });
    }
    return equipmentResponse(method, path, input);
  };
  const { host } = await mount(context, "/equipment/7");
  host.querySelector(".slot-card").click();
  const purpose = host.querySelector("input:not([readonly])");
  purpose.value = "实验";
  purpose.dispatchEvent(new Event("input"));
  await flush();
  host.querySelector("button[type=submit]").click();
  changeDate(host);
  await flush();
  finish();
  await flush();
  assert.doesNotMatch(host.textContent, /预约提交成功/);
  assert.equal(calls.filter(([method]) => method === "post").length, 1);
});

test("a reservation conflict reloads slots and preserves the conflict message", async context => {
  let occupied = false;
  respond = (method, path, input) => {
    if (method === "post" && path === "/lab/reservations") {
      occupied = true;
      throw Object.assign(new Error("该时段已被预约"), { status: 409 });
    }
    const data = equipmentResponse(method, path, input);
    return occupied && data.slots ? { ...data, slots: slots(data.date, "OCCUPIED") } : data;
  };
  const { host } = await mount(context, "/equipment/7");
  host.querySelector(".slot-card").click();
  const purpose = host.querySelector("input:not([readonly])");
  purpose.value = "实验";
  purpose.dispatchEvent(new Event("input"));
  await flush();
  host.querySelector("button[type=submit]").click();
  await flush();
  assert.match(host.querySelector("[role=alert]").textContent, /该时段已被预约/);
  assert.equal(host.querySelector("input[readonly]").value, "");
  assert.ok(host.querySelector(".slot-card").classList.contains("OCCUPIED"));
});

test("administrators can read free slots without a reservation action", async context => {
  respond = equipmentResponse;
  const { host } = await mount(context, "/equipment/7", "admin");
  assert.equal(host.querySelector(".slot-card").disabled, true);
  assert.match(host.querySelector(".slot-card").textContent, /空闲/);
  assert.equal(host.querySelector("input[readonly]"), null);
});

test("a directory request failure renders only the error state", async context => {
  respond = () => { throw new Error("网络请求失败"); };
  const { host } = await mount(context, "/equipment");
  assert.match(host.querySelector("[role=alert]").textContent, /网络请求失败/);
  assert.doesNotMatch(host.textContent, /没有符合条件的设备/);
});

test("an edit response does not redirect an administrator who left the form", async context => {
  let finish;
  respond = (method, path, input) => {
    if (method === "put" && path === "/lab/equipment/7") {
      return new Promise(resolve => { finish = () => resolve(equipment(7)); });
    }
    if (path === "/lab/equipment") return [];
    return equipmentResponse(method, path, input);
  };
  const { host, router } = await mount(context, "/equipment/7/edit", "admin");
  host.querySelector("form").dispatchEvent(new Event("submit", { cancelable: true }));
  await router.push("/equipment");
  finish();
  await flush();
  assert.equal(router.currentRoute.value.path, "/equipment");
});
