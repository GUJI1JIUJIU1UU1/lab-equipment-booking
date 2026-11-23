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
let cancelBehavior = null;
let cancelGate = null;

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

function cancelSucceeds(id) {
  const row = serverRows.find((item) => item.reservationId === id);
  row.status = "CANCELLED";
  return { data: { code: 200, data: { ...row } } };
}

async function route(method, url) {
  if (method === "get" && url === "/lab/reservations/mine") {
    return { data: { code: 200, data: serverRows.map((row) => ({ ...row })) } };
  }
  const detail = /^\/lab\/reservations\/(\d+)$/.exec(url);
  if (method === "get" && detail) {
    const row = serverRows.find(
      (item) => item.reservationId === Number(detail[1]),
    );
    if (!row) throw Object.assign(new Error("预约不存在"), { status: 404 });
    return { data: { code: 200, data: { ...row } } };
  }
  const cancel = /^\/lab\/reservations\/(\d+)\/cancel$/.exec(url);
  if (method === "post" && cancel) {
    if (cancelGate) await cancelGate;
    if (cancelBehavior) return cancelBehavior(Number(cancel[1]));
    return cancelSucceeds(Number(cancel[1]));
  }
  throw new Error(`unexpected ${method} ${url}`);
}

const http = {
  get(url) {
    calls.push(["get", url]);
    return route("get", url);
  },
  post(url, body) {
    calls.push(["post", url, body]);
    return route("post", url, body);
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
const { useAuthStore } = await import("../src/stores/auth.ts");
const api = await import("../src/api/reservation.ts");
const { default: View } = await import("../src/views/MyReservationsView.vue");

function mount(role = "user") {
  const pinia = createPinia();
  setActivePinia(pinia);
  useAuthStore().roles = [role];
  const host = document.createElement("div");
  document.body.appendChild(host);
  const app = createApp(View);
  app.use(pinia);
  app.mount(host);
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

function getCalls(url) {
  return calls.filter(([method, path]) => method === "get" && path === url);
}

function postCalls() {
  return calls.filter(([method]) => method === "post");
}

function changeFilter(host, value) {
  const select = host.querySelector("select[aria-label='预约状态筛选']");
  select.value = value;
  select.dispatchEvent(new dom.window.Event("change"));
}

beforeEach(() => {
  calls = [];
  serverRows = [];
  cancelBehavior = null;
  cancelGate = null;
  document.body.innerHTML = "";
});

test("exposes exactly five real reservation statuses and no sixth status", () => {
  assert.deepEqual(api.reservationStatuses, [
    "PENDING",
    "APPROVED",
    "CANCELLED",
    "REJECTED",
    "EXPIRED",
  ]);
  assert.deepEqual(Object.keys(api.reservationStatusLabels), [
    "PENDING",
    "APPROVED",
    "CANCELLED",
    "REJECTED",
    "EXPIRED",
  ]);
  assert.deepEqual(api.reservationStatusLabels, {
    PENDING: "待审批",
    APPROVED: "已批准",
    CANCELLED: "已取消",
    REJECTED: "已驳回",
    EXPIRED: "已过期",
  });
});

test("reuses the documented reservation endpoints without sending a status filter", async () => {
  serverRows = [reservation(1, "PENDING")];
  await api.listMyReservations();
  await api.getReservation(1);
  await api.cancelReservation(1);
  assert.deepEqual(
    calls.map(([method, url]) => [method, url]),
    [
      ["get", "/lab/reservations/mine"],
      ["get", "/lab/reservations/1"],
      ["post", "/lab/reservations/1/cancel"],
    ],
  );
  assert.ok(!JSON.stringify(calls).includes("status"));
});

test("loads the reservation list with Shanghai dates, purposes and status labels", async () => {
  serverRows = [
    reservation(1, "PENDING"),
    reservation(2, "APPROVED"),
    reservation(3, "CANCELLED"),
    reservation(4, "REJECTED"),
    reservation(5, "EXPIRED"),
  ];
  const { app, host } = mount();
  await flush();

  assert.equal(tableRows(host).length, 5);
  assert.ok(host.textContent.includes("设备1"));
  assert.ok(host.textContent.includes("2030-05-02 08:30–09:00"));
  assert.ok(host.textContent.includes("用途1"));
  for (const label of ["待审批", "已批准", "已取消", "已驳回", "已过期"]) {
    assert.ok(host.textContent.includes(label), `missing label ${label}`);
  }
  app.unmount();
  host.remove();
});

test("filters by all and by each of the five statuses", async () => {
  serverRows = [
    reservation(1, "PENDING"),
    reservation(2, "APPROVED"),
    reservation(3, "CANCELLED"),
    reservation(4, "REJECTED"),
    reservation(5, "EXPIRED"),
  ];
  const { app, host } = mount();
  await flush();

  const select = host.querySelector("select[aria-label='预约状态筛选']");
  assert.deepEqual(
    [...select.options].map((option) => option.value),
    ["ALL", "PENDING", "APPROVED", "CANCELLED", "REJECTED", "EXPIRED"],
  );
  assert.deepEqual(
    [...select.options].map((option) => option.textContent.trim()),
    ["全部", "待审批", "已批准", "已取消", "已驳回", "已过期"],
  );
  assert.equal(tableRows(host).length, 5);

  const expected = {
    PENDING: ["待审批", 1],
    APPROVED: ["已批准", 2],
    CANCELLED: ["已取消", 3],
    REJECTED: ["已驳回", 4],
    EXPIRED: ["已过期", 5],
  };
  for (const [status, [label, id]] of Object.entries(expected)) {
    changeFilter(host, status);
    await flush();
    assert.equal(tableRows(host).length, 1);
    assert.ok(tableRows(host)[0].textContent.includes(`设备${id}`));
    assert.ok(tableRows(host)[0].textContent.includes(label));
  }

  changeFilter(host, "ALL");
  await flush();
  assert.equal(tableRows(host).length, 5);
  app.unmount();
  host.remove();
});

test("shows empty states for no reservations and for an empty filter result", async () => {
  const empty = mount();
  await flush();
  assert.ok(empty.host.textContent.includes("暂无预约记录"));
  empty.app.unmount();
  empty.host.remove();

  serverRows = [reservation(1, "PENDING")];
  const filtered = mount();
  await flush();
  changeFilter(filtered.host, "APPROVED");
  await flush();
  assert.equal(tableRows(filtered.host).length, 0);
  assert.ok(filtered.host.textContent.includes("没有符合条件的预约"));
  filtered.app.unmount();
  filtered.host.remove();
});

test("opens a reservation detail with full Shanghai time, purpose and status", async () => {
  serverRows = [reservation(1, "APPROVED")];
  const { app, host } = mount();
  await flush();

  buttons(host, "查看详情")[0].click();
  await flush();

  const detail = host.querySelector(".reservation-detail");
  assert.ok(detail);
  assert.ok(detail.textContent.includes("预约详情"));
  assert.ok(detail.textContent.includes("设备1"));
  assert.ok(detail.textContent.includes("2030-05-02 08:30–09:00"));
  assert.ok(detail.textContent.includes("用途1"));
  assert.ok(detail.textContent.includes("已批准"));
  assert.ok(detail.textContent.includes("张三"));
  assert.equal(getCalls("/lab/reservations/1").length, 1);
  app.unmount();
  host.remove();
});

test("shows cancel only for future PENDING and APPROVED reservations", async () => {
  serverRows = [
    reservation(1, "PENDING"),
    reservation(2, "APPROVED"),
    reservation(3, "CANCELLED"),
    reservation(4, "REJECTED"),
    reservation(5, "EXPIRED"),
    reservation(6, "PENDING", {
      slotStart: "2020-01-01T00:30:00Z",
      slotEnd: "2020-01-01T01:00:00Z",
    }),
    reservation(7, "APPROVED", {
      slotStart: "2020-01-01T00:30:00Z",
      slotEnd: "2020-01-01T01:00:00Z",
    }),
  ];
  const { app, host } = mount();
  await flush();

  const rows = tableRows(host);
  assert.ok(rows[0].textContent.includes("取消预约"));
  assert.ok(rows[1].textContent.includes("取消预约"));
  for (const index of [2, 3, 4, 5, 6]) {
    assert.ok(!rows[index].textContent.includes("取消预约"));
  }
  app.unmount();
  host.remove();
});

test("hides cancel from administrators but keeps details", async () => {
  serverRows = [reservation(1, "PENDING"), reservation(2, "APPROVED")];
  const { app, host } = mount("admin");
  await flush();

  assert.equal(buttons(host, "取消预约").length, 0);
  assert.equal(buttons(host, "查看详情").length, 2);
  app.unmount();
  host.remove();
});

test("asks for confirmation with equipment, time and purpose before posting", async () => {
  serverRows = [reservation(1, "PENDING")];
  const { app, host } = mount();
  await flush();

  buttons(host, "取消预约")[0].click();
  await flush();

  const dialog = host.querySelector("[role='dialog']");
  assert.ok(dialog);
  assert.ok(dialog.textContent.includes("确认取消预约"));
  assert.ok(dialog.textContent.includes("设备1"));
  assert.ok(dialog.textContent.includes("2030-05-02 08:30–09:00"));
  assert.ok(dialog.textContent.includes("用途1"));
  assert.equal(postCalls().length, 0);

  buttons(host, "返回")[0].click();
  await flush();
  assert.equal(host.querySelector("[role='dialog']"), null);
  assert.equal(postCalls().length, 0);
  app.unmount();
  host.remove();
});

test("cancels only after confirmation and reloads the list", async () => {
  serverRows = [reservation(1, "PENDING")];
  const { app, host } = mount();
  await flush();
  assert.equal(getCalls("/lab/reservations/mine").length, 1);

  buttons(host, "取消预约")[0].click();
  await flush();
  buttons(host, "确认取消")[0].click();
  await flush();

  assert.equal(postCalls().length, 1);
  assert.equal(postCalls()[0][1], "/lab/reservations/1/cancel");
  assert.equal(getCalls("/lab/reservations/mine").length, 2);
  assert.ok(host.textContent.includes("已取消"));
  assert.equal(buttons(host, "取消预约").length, 0);
  app.unmount();
  host.remove();
});

test("reloads the open detail after a successful cancellation", async () => {
  serverRows = [reservation(1, "APPROVED")];
  const { app, host } = mount();
  await flush();

  buttons(host, "查看详情")[0].click();
  await flush();
  assert.equal(getCalls("/lab/reservations/1").length, 1);

  buttons(host.querySelector(".reservation-detail"), "取消预约")[0].click();
  await flush();
  buttons(host, "确认取消")[0].click();
  await flush();

  assert.equal(postCalls().length, 1);
  assert.equal(getCalls("/lab/reservations/1").length, 2);
  assert.ok(
    host.querySelector(".reservation-detail").textContent.includes("已取消"),
  );
  app.unmount();
  host.remove();
});

test("refetches server state after a 409 conflict", async () => {
  serverRows = [reservation(1, "APPROVED")];
  cancelBehavior = (id) => {
    serverRows.find((item) => item.reservationId === id).status = "EXPIRED";
    throw Object.assign(new Error("预约状态已变化"), { status: 409 });
  };
  const { app, host } = mount();
  await flush();

  buttons(host, "取消预约")[0].click();
  await flush();
  buttons(host, "确认取消")[0].click();
  await flush();

  assert.equal(postCalls().length, 1);
  assert.equal(getCalls("/lab/reservations/mine").length, 2);
  assert.ok(host.textContent.includes("预约状态已变化，已刷新最新状态"));
  assert.ok(tableRows(host)[0].textContent.includes("已过期"));
  app.unmount();
  host.remove();
});

test("handles 403, 404 and network errors without dropping existing rows", async () => {
  const cases = [
    [Object.assign(new Error("无权限"), { status: 403 }), "当前账号无权取消该预约"],
    [Object.assign(new Error("不存在"), { status: 404 }), "预约不存在或已被删除"],
    [new Error("网络请求失败"), "网络请求失败"],
  ];
  for (const [failure, message] of cases) {
    calls = [];
    serverRows = [reservation(1, "PENDING")];
    cancelBehavior = () => {
      throw failure;
    };
    const { app, host } = mount();
    await flush();
    buttons(host, "取消预约")[0].click();
    await flush();
    buttons(host, "确认取消")[0].click();
    await flush();

    assert.equal(postCalls().length, 1);
    assert.ok(host.textContent.includes(message), `missing ${message}`);
    assert.equal(tableRows(host).length, 1);
    assert.ok(tableRows(host)[0].textContent.includes("待审批"));
    app.unmount();
    host.remove();
  }
});

test("prevents duplicate cancellation submissions", async () => {
  serverRows = [reservation(1, "PENDING")];
  let release;
  cancelGate = new Promise((resolve) => {
    release = resolve;
  });
  const { app, host } = mount();
  await flush();

  buttons(host, "取消预约")[0].click();
  await flush();
  const confirm = buttons(host, "确认取消")[0];
  confirm.click();
  confirm.click();
  confirm.click();
  await flush();

  assert.equal(postCalls().length, 1);
  release();
  await flush();
  assert.equal(postCalls().length, 1);
  app.unmount();
  host.remove();
});

test("shows the rejection reason in detail only for rejected reservations", async () => {
  serverRows = [
    reservation(1, "REJECTED", { reviewReason: "用途与设备能力不符" }),
    reservation(2, "APPROVED", { reviewReason: "不应显示的原因" }),
  ];
  const { app, host } = mount();
  await flush();

  buttons(host, "查看详情")[0].click();
  await flush();
  assert.ok(host.textContent.includes("驳回原因"));
  assert.ok(host.textContent.includes("用途与设备能力不符"));

  buttons(host, "查看详情")[1].click();
  await flush();
  assert.ok(!host.textContent.includes("驳回原因"));
  assert.ok(!host.textContent.includes("不应显示的原因"));

  buttons(host, "查看详情")[0].click();
  await flush();
  assert.ok(host.textContent.includes("驳回原因"));
  assert.ok(!host.textContent.includes("不应显示的原因"));
  app.unmount();
  host.remove();
});
