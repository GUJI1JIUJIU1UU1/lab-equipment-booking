// Exercise the combined production App, router and auth store; mock only HTTP.
import { test, mock, beforeEach, afterEach } from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";

const dom = new JSDOM("<!doctype html><html><body></body></html>", { url: "http://localhost/" });
for (const key of ["window", "document", "Node", "Element", "HTMLElement", "SVGElement", "Event", "MouseEvent", "CustomEvent", "MutationObserver", "history", "location", "localStorage"])
  globalThis[key] = dom.window[key];

let role, calls;
const user = { userId: 41, userName: "synthetic", nickName: "测试用户", email: "", phonenumber: "", sex: "2" };
const http = {
  async get(url) {
    calls.push(url);
    if (url === "/getInfo") return { data: { code: 200, user, roles: [role] } };
    if (url === "/system/user/profile") return { data: { code: 200, data: user } };
    if (url === "/lab/reservations/mine") return { data: { code: 200, data: [] } };
    if (url === "/lab/usage/search") return { data: { code: 200, rows: [], total: 0 } };
    if (url === "/lab/usage/statistics") return { data: { code: 200, data: {
      reservationCount: 0, approvedCount: 0, completedUsageCount: 0, totalUsageSeconds: 0,
    } } };
    throw new Error(`Unexpected HTTP request: ${url}`);
  },
};
mock.module(new URL("../src/api/http.ts", import.meta.url).href, {
  defaultExport: http, namedExports: { tokenKey: "usage-integration-test-token" },
});
const { createApp, nextTick } = await import("vue");
const { createPinia, setActivePinia } = await import("pinia");
const { useAuthStore } = await import("../src/stores/auth.ts");
const { default: router } = await import("../src/router/index.ts");
const { default: App } = await import("../src/App.vue");
let app, host, pinia;

async function settle() {
  for (let i = 0; i < 6; i++) { await nextTick(); await new Promise(resolve => setTimeout(resolve, 0)); }
}
async function until(predicate) {
  const deadline = Date.now() + 3000;
  while (!predicate() && Date.now() < deadline) await settle();
  assert.ok(predicate(), "Production navigation did not render the expected page");
}
async function mount(roleName, path) {
  role = roleName;
  const auth = useAuthStore(pinia);
  auth.token = roleName ? "synthetic-session" : "";
  // Production loadInfo must establish the role from the HTTP boundary.
  auth.user = null;
  auth.roles = [];
  await router.push(path);
  host = document.createElement("div");
  document.body.append(host);
  app = createApp(App);
  app.use(pinia);
  app.use(router);
  app.mount(host);
  await router.isReady();
  await settle();
}
const menu = (path) => [...host.querySelectorAll(".sidebar a")].filter(link => link.getAttribute("href") === path);
function assertMenu(paths) {
  for (const [path, label] of [["/usage", "使用登记"], ["/usage-records", "使用记录"], ["/statistics", "使用统计"]]) {
    const links = menu(path);
    assert.equal(links.length, paths.includes(path) ? 1 : 0, `${label} menu visibility and uniqueness`);
    if (links.length) {
      assert.equal(links[0].textContent.trim(), label);
      assert.ok(links[0].querySelector("svg"));
    }
  }
}
async function clickMenu(path, title, selector) {
  const link = menu(path)[0];
  assert.ok(link);
  link.dispatchEvent(new MouseEvent("click", { bubbles: true, cancelable: true, button: 0 }));
  await until(() => router.currentRoute.value.path === path && !!host.querySelector(selector));
  assert.equal(host.querySelector("h1").textContent, title);
  assert.ok(host.querySelector(".breadcrumb").textContent.trim().endsWith(title));
}
beforeEach(async () => {
  calls = [];
  localStorage.clear();
  pinia = createPinia();
  setActivePinia(pinia);
  await router.push("/login");
});
afterEach(() => {
  app?.unmount();
  host?.remove();
  app = undefined;
  host = undefined;
});

test("ordinary user can navigate between registration and records in the combined App", async () => {
  await mount("user", "/profile");
  assert.ok(calls.includes("/getInfo"));
  assertMenu(["/usage", "/usage-records"]);
  await clickMenu("/usage", "使用登记", "#usage-reservation");
  assert.ok(calls.includes("/lab/reservations/mine"));
  await clickMenu("/usage-records", "使用记录", ".usage-filters");
  assert.equal(router.currentRoute.value.name, "usage-records");
  assert.ok(calls.includes("/lab/usage/search"));
  assert.equal(host.querySelector('[name="userId"]'), null);
  assert.equal(calls.includes("/lab/usage/statistics"), false);
});

test("administrator can navigate between records and statistics in the combined App", async () => {
  await mount("admin", "/profile");
  assert.ok(calls.includes("/getInfo"));
  assertMenu(["/usage-records", "/statistics"]);
  await clickMenu("/usage-records", "使用记录", ".usage-filters");
  assert.ok(host.querySelector('[name="userId"]'));
  assert.ok(calls.includes("/lab/usage/search"));
  await clickMenu("/statistics", "使用统计", ".statistics-metrics");
  assert.equal(router.currentRoute.value.name, "usage-statistics");
  assert.ok(calls.includes("/lab/usage/statistics"));
  assert.equal(calls.includes("/lab/reservations/mine"), false);
});

test("ordinary user direct statistics access is rejected before the statistics request", async () => {
  await mount("user", "/statistics");
  assert.equal(router.currentRoute.value.path, "/profile");
  assertMenu(["/usage", "/usage-records"]);
  assert.equal(host.querySelector(".statistics-page"), null);
  assert.equal(calls.some(url => url.startsWith("/lab/usage/statistics")), false);
});

test("administrator direct registration access remains rejected after integration", async () => {
  await mount("admin", "/usage?reservationId=42");
  assert.equal(router.currentRoute.value.path, "/profile");
  assertMenu(["/usage-records", "/statistics"]);
  assert.equal(host.querySelector("#usage-reservation"), null);
  assert.equal(calls.some(url => url.startsWith("/lab/usage") || url === "/lab/reservations/mine"), false);
});

for (const path of ["/usage", "/usage-records", "/statistics"]) {
  test(`anonymous direct access to ${path} uses the production login guard`, async () => {
    await mount(null, path);
    assert.equal(router.currentRoute.value.path, "/login");
    assert.ok(host.querySelector(".auth-form"));
    assert.equal(host.querySelector(".sidebar"), null);
    assert.deepEqual(calls, []);
  });
}
