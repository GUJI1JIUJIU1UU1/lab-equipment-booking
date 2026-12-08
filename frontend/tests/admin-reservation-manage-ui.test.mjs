import { test, mock, beforeEach } from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";

const dom = new JSDOM("<!doctype html><html><body></body></html>", {
  url: "http://localhost/",
});
for (const key of [
  "window",
  "document",
  "Node",
  "Element",
  "HTMLElement",
  "SVGElement",
  "Event",
  "CustomEvent",
  "MutationObserver",
  "history",
  "location",
]) {
  globalThis[key] = dom.window[key];
}
globalThis.localStorage = {
  getItem: () => null,
  setItem() {},
  removeItem() {},
};

let calls = [];
let serverRows = [];
let reviewBehavior = null;
let reviewGate = null;

function reservation(id, status, overrides = {}) {
  return {
    reservationId: id,
    equipmentName: `设备${id}`,
    applicantName: "张三",
    slotStart: "2030-05-02T00:30:00Z",
    slotEnd: "2030-05-02T01:00:00Z",
    purpose: `用途${id}`,
    status,
    ...overrides,
  };
}

function seedFiveStatuses() {
  serverRows = [
    reservation(1, "PENDING"),
    reservation(2, "APPROVED"),
    reservation(3, "REJECTED", { reviewReason: "资料不全" }),
    reservation(4, "CANCELLED"),
    reservation(5, "EXPIRED"),
  ];
}

function reviewSucceeds(id) {
  const index = serverRows.findIndex((item) => item.reservationId === id);
  if (index >= 0) serverRows.splice(index, 1);
  return { data: { code: 200, data: { reservationId: id } } };
}

async function route(method, url, config, body) {
  if (method === "get" && url === "/lab/reservations") {
    const status = config?.params?.status;
    const rows = status
      ? serverRows.filter((row) => row.status === status)
      : serverRows;
    return { data: { code: 200, data: rows.map((row) => ({ ...row })) } };
  }
  const review = /^\/lab\/reservations\/(\d+)\/review$/.exec(url);
  if (method === "put" && review) {
    if (reviewGate) await reviewGate;
    if (reviewBehavior) return reviewBehavior(Number(review[1]), body);
    return reviewSucceeds(Number(review[1]));
  }
  throw new Error(`unexpected ${method} ${url}`);
}

const http = {
  get(url, config) {
    calls.push(["get", url, config]);
    return route("get", url, config);
  },
  put(url, body) {
    calls.push(["put", url, body]);
    return route("put", url, body);
  },
};

mock.module(new URL("../src/api/http.ts", import.meta.url).href, {
  defaultExport: http,
  namedExports: { tokenKey: "lab_auth_token" },
});

const { createApp, nextTick } = await import("vue");
const { createPinia, setActivePinia } = await import("pinia");
const { createRouter, createMemoryHistory } = await import("vue-router");
const { useAuthStore } = await import("../src/stores/auth.ts");
const { default: View } = await import(
  "../src/views/AdminReservationManageView.vue"
);
const { default: App } = await import("../src/App.vue");

function mount() {
  const host = document.createElement("div");
  document.body.appendChild(host);
  const app = createApp(View);
  app.mount(host);
  return { app, host };
}

async function mountApp(role) {
  const pinia = createPinia();
  setActivePinia(pinia);
  const auth = useAuthStore();
  auth.token = "test-token";
  auth.roles = [role];
  auth.user = {
    userId: 1,
    userName: "tester",
    nickName: "测试用户",
    status: "0",
    role,
  };
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: "/", name: "profile", component: { template: "<div>profile</div>" } },
      {
        path: "/reservations",
        name: "reservations",
        component: { template: "<div>mine</div>" },
      },
      {
        path: "/reservations/manage",
        name: "reservations-manage",
        component: { template: "<div>manage</div>" },
      },
      {
        path: "/reservations/pending",
        name: "reservations-pending",
        component: { template: "<div>pending</div>" },
      },
    ],
  });
  await router.push("/");
  await router.isReady();
  const host = document.createElement("div");
  document.body.appendChild(host);
  const app = createApp(App);
  app.use(pinia);
  app.use(router);
  app.mount(host);
  await flush();
  return { app, host };
}

async function flush() {
  for (let i = 0; i < 6; i += 1) {
    await nextTick();
    await new Promise((resolve) => setTimeout(resolve, 0));
  }
}

function buttons(root, text) {
  return [...root.querySelectorAll("button")].filter(
    (button) => button.textContent.trim() === text,
  );
}

function tableRows(host) {
  return [...host.querySelectorAll("tbody tr")];
}

function getCalls() {
  return calls.filter(
    ([method, url]) => method === "get" && url === "/lab/reservations",
  );
}

function putCalls() {
  return calls.filter(([method]) => method === "put");
}

function dialog(host) {
  return host.querySelector("[role='dialog']");
}

function setTextarea(host, value) {
  const textarea = host.querySelector("#reject-reason-input");
  textarea.value = value;
  textarea.dispatchEvent(new dom.window.Event("input"));
}

function changeFilter(host, value) {
  const select = host.querySelector("select[aria-label='预约状态筛选']");
  select.value = value;
  select.dispatchEvent(new dom.window.Event("change"));
}

beforeEach(() => {
  calls = [];
  serverRows = [];
  reviewBehavior = null;
  reviewGate = null;
  document.body.innerHTML = "";
});

test("loads all reservations by default with equipment, applicant, time and status", async () => {
  seedFiveStatuses();
  const { app, host } = mount();
  await flush();

  assert.equal(getCalls().length, 1);
  assert.equal(getCalls()[0][2], undefined);
  assert.equal(tableRows(host).length, 5);
  assert.ok(host.textContent.includes("设备1"));
  assert.ok(host.textContent.includes("张三"));
  assert.ok(host.textContent.includes("2030-05-02 08:30–09:00"));
  assert.ok(host.textContent.includes("用途1"));
  for (const label of ["待审批", "已批准", "已驳回", "已取消", "已过期"]) {
    assert.ok(host.textContent.includes(label), `missing label ${label}`);
  }
  app.unmount();
  host.remove();
});

test("filters by each of the five statuses through the documented query parameter", async () => {
  seedFiveStatuses();
  const { app, host } = mount();
  await flush();

  for (const status of [
    "PENDING",
    "APPROVED",
    "REJECTED",
    "CANCELLED",
    "EXPIRED",
  ]) {
    changeFilter(host, status);
    await flush();

    const last = getCalls().at(-1);
    assert.equal(last[2]?.params?.status, status);
    assert.equal(tableRows(host).length, 1);
    assert.ok(tableRows(host)[0].textContent.includes(
      {
        PENDING: "待审批",
        APPROVED: "已批准",
        REJECTED: "已驳回",
        CANCELLED: "已取消",
        EXPIRED: "已过期",
      }[status],
    ));
  }
  app.unmount();
  host.remove();
});

test("shows approval actions only for pending reservations", async () => {
  seedFiveStatuses();
  const { app, host } = mount();
  await flush();

  assert.equal(buttons(host, "批准").length, 1);
  assert.equal(buttons(host, "驳回").length, 1);

  const pendingRow = tableRows(host).find((row) =>
    row.textContent.includes("待审批"),
  );
  const approvedRow = tableRows(host).find((row) =>
    row.textContent.includes("已批准"),
  );
  assert.ok(pendingRow.textContent.includes("批准"));
  assert.ok(pendingRow.textContent.includes("驳回"));
  assert.equal(pendingRow.querySelectorAll("button").length, 2);
  assert.equal(approvedRow.querySelectorAll("button").length, 0);
  app.unmount();
  host.remove();
});

test("shows the rejection reason only for rejected reservations", async () => {
  serverRows = [
    reservation(1, "REJECTED", { reviewReason: "资料不全" }),
    reservation(2, "APPROVED", { reviewReason: "不应显示的原因" }),
  ];
  const { app, host } = mount();
  await flush();

  assert.ok(host.textContent.includes("资料不全"));
  assert.ok(!host.textContent.includes("不应显示的原因"));

  const rejectedRow = tableRows(host).find((row) =>
    row.textContent.includes("已驳回"),
  );
  const approvedRow = tableRows(host).find((row) =>
    row.textContent.includes("已批准"),
  );
  assert.ok(rejectedRow.textContent.includes("资料不全"));
  assert.ok(!approvedRow.textContent.includes("不应显示的原因"));
  app.unmount();
  host.remove();
});

test("asks for approval confirmation before sending the request", async () => {
  serverRows = [reservation(1, "PENDING")];
  const { app, host } = mount();
  await flush();

  buttons(host, "批准")[0].click();
  await flush();

  const modal = dialog(host);
  assert.ok(modal);
  assert.ok(modal.textContent.includes("确认批准预约"));
  assert.ok(modal.textContent.includes("设备1"));
  assert.ok(modal.textContent.includes("张三"));
  assert.ok(modal.textContent.includes("2030-05-02 08:30–09:00"));
  assert.ok(modal.textContent.includes("用途1"));
  assert.ok(modal.textContent.includes("已批准"));
  assert.equal(putCalls().length, 0);

  buttons(host, "返回")[0].click();
  await flush();
  assert.equal(dialog(host), null);
  assert.equal(putCalls().length, 0);
  app.unmount();
  host.remove();
});

test("approves after confirmation and reloads the list", async () => {
  serverRows = [reservation(1, "PENDING"), reservation(2, "PENDING")];
  const { app, host } = mount();
  await flush();
  assert.equal(getCalls().length, 1);

  buttons(host, "批准")[0].click();
  await flush();
  buttons(host, "确认批准")[0].click();
  await flush();

  assert.equal(putCalls().length, 1);
  assert.equal(putCalls()[0][1], "/lab/reservations/1/review");
  assert.equal(getCalls().length, 2);
  assert.ok(host.textContent.includes("已批准"));
  assert.equal(tableRows(host).length, 1);
  app.unmount();
  host.remove();
});

test("validates the reject reason and reloads after a successful rejection", async () => {
  serverRows = [reservation(1, "PENDING")];
  const { app, host } = mount();
  await flush();

  buttons(host, "驳回")[0].click();
  await flush();
  const confirm = buttons(host, "确认驳回")[0];
  assert.equal(confirm.disabled, true);

  setTextarea(host, "测".repeat(200));
  await flush();
  assert.ok(host.textContent.includes("已输入 200 / 200"));
  assert.equal(confirm.disabled, false);

  setTextarea(host, "测".repeat(201));
  await flush();
  assert.equal(confirm.disabled, true);
  assert.ok(host.textContent.includes("驳回原因不能超过200个字符"));

  setTextarea(host, "   ");
  await flush();
  assert.equal(confirm.disabled, true);
  assert.ok(host.textContent.includes("驳回原因不能为空"));

  setTextarea(host, "不符合规范");
  await flush();
  buttons(host, "确认驳回")[0].click();
  await flush();

  assert.equal(putCalls().length, 1);
  assert.deepEqual(putCalls()[0][2], {
    action: "REJECT",
    reason: "不符合规范",
  });
  assert.equal(getCalls().length, 2);
  assert.ok(host.textContent.includes("已驳回"));
  assert.equal(tableRows(host).length, 0);
  app.unmount();
  host.remove();
});

test("refetches after 409 and reports 403, 404 and network errors", async () => {
  const cases = [
    [Object.assign(new Error("预约状态已变化"), { status: 409 }), "预约状态已变化"],
    [Object.assign(new Error("无权限"), { status: 403 }), "当前账号无权审批预约"],
    [Object.assign(new Error("不存在"), { status: 404 }), "预约不存在或已被处理"],
    [new Error("网络请求失败"), "网络请求失败"],
  ];
  for (const [failure, message] of cases) {
    calls = [];
    serverRows = [reservation(1, "PENDING")];
    reviewBehavior = () => {
      throw failure;
    };
    const { app, host } = mount();
    await flush();
    buttons(host, "批准")[0].click();
    await flush();
    buttons(host, "确认批准")[0].click();
    await flush();

    assert.equal(putCalls().length, 1);
    assert.ok(host.textContent.includes(message), `missing ${message}`);
    assert.equal(tableRows(host).length, 1);
    app.unmount();
    host.remove();
  }
});

test("shows the management entry only to administrators", async () => {
  const user = await mountApp("user");
  const userNav = user.host.querySelector(".sidebar").textContent;
  assert.ok(userNav.includes("我的预约"));
  assert.ok(!userNav.includes("预约管理"));
  assert.ok(!userNav.includes("待审批预约"));
  user.app.unmount();
  user.host.remove();

  const admin = await mountApp("admin");
  const adminNav = admin.host.querySelector(".sidebar").textContent;
  assert.ok(adminNav.includes("预约管理"));
  assert.ok(!adminNav.includes("我的预约"));
  assert.ok(!adminNav.includes("待审批预约"));
  admin.app.unmount();
  admin.host.remove();
});

test("prevents duplicate review submissions while a request is in flight", async () => {
  serverRows = [reservation(1, "PENDING")];
  let release;
  reviewGate = new Promise((resolve) => {
    release = resolve;
  });
  const { app, host } = mount();
  await flush();

  buttons(host, "批准")[0].click();
  await flush();
  const confirm = buttons(host, "确认批准")[0];
  confirm.click();
  confirm.click();
  confirm.click();
  await flush();

  assert.equal(putCalls().length, 1);
  release();
  await flush();
  assert.equal(putCalls().length, 1);
  app.unmount();
  host.remove();
});
