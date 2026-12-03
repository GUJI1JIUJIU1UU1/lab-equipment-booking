// D 接入测试：加载生产 App、router、Pinia store，仅替换 HTTP 边界。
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
    if (url === "/lab/reservations/mine") return { data: { code: 200, data: [{ reservationId: 42, equipmentName: "隔离预约", slotStart: "2030-05-01T16:05:00Z", slotEnd: "2030-05-01T17:05:00Z", status: "APPROVED" }] } };
    if (url === "/lab/usage/by-reservation/42") return { data: { code: 200, data: null } };
    throw new Error(`Unexpected HTTP request: ${url}`);
  },
};
mock.module(new URL("../src/api/http.ts", import.meta.url).href, { defaultExport: http, namedExports: { tokenKey: "usage-routing-test-token" } });
const { createApp, nextTick } = await import("vue");
const { createPinia, setActivePinia } = await import("pinia");
const { useAuthStore } = await import("../src/stores/auth.ts");
const { default: router } = await import("../src/router/index.ts");
const { default: App } = await import("../src/App.vue");
let app, host, pinia;
async function settle() { for (let i=0;i<6;i++) { await nextTick(); await new Promise(r=>setTimeout(r,0)); } }
async function until(predicate) {
  const deadline = Date.now()+3000;
  while (!predicate() && Date.now()<deadline) await settle();
  assert.ok(predicate(), "生产路由没有在期限内显示预期页面");
}
async function mount(roleName, path) {
  role=roleName;
  const auth=useAuthStore(pinia);
  // 让生产 beforeEach 调用真实 loadInfo，角色仅由模拟 /getInfo 响应提供。
  auth.token=roleName ? "synthetic-test-session" : "";
  auth.user=null;auth.roles=[];
  await router.push(path);
  host=document.createElement("div");document.body.append(host);
  app=createApp(App);app.use(pinia);app.use(router);app.mount(host);
  await router.isReady();await settle();
}
const menu = () => [...host.querySelectorAll(".sidebar a")].find(a=>a.textContent.trim()==="使用登记");
const registration = () => host.querySelector("#usage-reservation");
beforeEach(()=>{calls=[];localStorage.clear();pinia=createPinia();setActivePinia(pinia);});
afterEach(()=>{app?.unmount();host?.remove();});

test("ordinary user clicks production usage menu and reaches production page",async()=>{
  await mount("user","/profile");
  assert.ok(calls.includes("/getInfo"));
  const link=menu();assert.ok(link);assert.equal(link.getAttribute("href"),"/usage");
  assert.ok(link.querySelector("svg"),"使用登记菜单应使用现有图标库");
  link.dispatchEvent(new MouseEvent("click",{bubbles:true,cancelable:true,button:0}));
  await until(()=>router.currentRoute.value.path==="/usage" && !!registration());
  assert.equal(router.currentRoute.value.name,"usage-registration");
  assert.equal(host.querySelector(".usage-page h1").textContent,"使用登记");
  assert.ok(calls.includes("/lab/reservations/mine"));
});

test("ordinary user direct production route retains selected reservation",async()=>{
  await mount("user","/usage?reservationId=42");
  assert.equal(router.currentRoute.value.path,"/usage");assert.equal(router.currentRoute.value.query.reservationId,"42");
  assert.ok(registration());assert.equal(registration().value,"42");
  assert.ok(calls.includes("/lab/usage/by-reservation/42"));
  assert.match(host.textContent,/尚未开始使用/);
});

test("administrator has no usage menu in the actual App",async()=>{
  await mount("admin","/profile");assert.equal(menu(),undefined);assert.equal(registration(),null);
});

test("production role guard redirects administrator direct access",async()=>{
  await mount("admin","/usage?reservationId=42");
  assert.equal(router.currentRoute.value.path,"/profile");assert.equal(registration(),null);assert.equal(menu(),undefined);
  assert.equal(calls.some(url=>url.startsWith("/lab/usage") || url==="/lab/reservations/mine"),false);
});

test("production login guard redirects anonymous usage access",async()=>{
  await mount(null,"/usage?reservationId=42");
  assert.equal(router.currentRoute.value.path,"/login");assert.equal(registration(),null);assert.equal(menu(),undefined);
  assert.ok(host.querySelector(".auth-form"));assert.match(host.textContent,/登录账户/);assert.equal(calls.length,0);
});
