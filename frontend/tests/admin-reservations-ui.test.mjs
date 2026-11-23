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
let reviewBehavior = null;
let reviewGate = null;

function reservation(id, overrides = {}) {
  return {
    reservationId: id,
    equipmentName: `设备${id}`,
    applicantName: "张三",
    slotStart: "2030-05-02T00:30:00Z",
    slotEnd: "2030-05-02T01:00:00Z",
    purpose: `用途${id}`,
    status: "PENDING",
    ...overrides,
  };
}

function reviewSucceeds(id) {
  const index = serverRows.findIndex(
    (item) => item.reservationId === id,
  );
  if (index >= 0) serverRows.splice(index, 1);
  return { data: { code: 200, data: { reservationId: id } } };
}

async function route(method, url, body) {
  if (method === "get" && url === "/lab/reservations/pending") {
    return {
      data: { code: 200, data: serverRows.map((row) => ({ ...row })) },
    };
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
  get(url) {
    calls.push(["get", url]);
    return route("get", url);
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
const api = await import("../src/api/reservation.ts");
const { default: View } = await import(
  "../src/views/AdminReservationsView.vue"
);

function mount() {
  const host = document.createElement("div");
  document.body.appendChild(host);
  const app = createApp(View);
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

function getPendingCalls() {
  return calls.filter(
    ([method, path]) => method === "get" && path === "/lab/reservations/pending",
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

beforeEach(() => {
  calls = [];
  serverRows = [];
  reviewBehavior = null;
  reviewGate = null;
  document.body.innerHTML = "";
});

test("exposes pending list and review endpoints with the documented methods", async () => {
  serverRows = [reservation(1)];
  await api.listPendingReservations();
  await api.reviewReservation(1, { action: "APPROVE" });
  await api.reviewReservation(2, { action: "REJECT", reason: "不符合规范" });
  assert.deepEqual(
    calls.map(([method, url]) => [method, url]),
    [
      ["get", "/lab/reservations/pending"],
      ["put", "/lab/reservations/1/review"],
      ["put", "/lab/reservations/2/review"],
    ],
  );
  const approvePayload = putCalls().find(
    ([, url]) => url === "/lab/reservations/1/review",
  )[2];
  assert.deepEqual(approvePayload, { action: "APPROVE" });
  assert.ok(!("reason" in approvePayload));
  const rejectPayload = putCalls().find(
    ([, url]) => url === "/lab/reservations/2/review",
  )[2];
  assert.deepEqual(rejectPayload, { action: "REJECT", reason: "不符合规范" });
});

test("loads the pending list with equipment, applicant, time and purpose", async () => {
  serverRows = [reservation(1), reservation(2)];
  const { app, host } = mount();
  await flush();

  assert.equal(tableRows(host).length, 2);
  assert.ok(host.textContent.includes("设备1"));
  assert.ok(host.textContent.includes("张三"));
  assert.ok(host.textContent.includes("2030-05-02 08:30–09:00"));
  assert.ok(host.textContent.includes("用途1"));
  assert.equal(buttons(host, "批准").length, 2);
  assert.equal(buttons(host, "驳回").length, 2);
  app.unmount();
  host.remove();
});

test("shows an empty state when there are no pending reservations", async () => {
  const { app, host } = mount();
  await flush();
  assert.ok(host.textContent.includes("暂无待审批预约"));
  assert.equal(tableRows(host).length, 0);
  app.unmount();
  host.remove();
});

test("asks for approval confirmation before sending the request", async () => {
  serverRows = [reservation(1)];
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

test("approves after confirmation and reloads the pending list", async () => {
  serverRows = [reservation(1), reservation(2)];
  const { app, host } = mount();
  await flush();
  assert.equal(getPendingCalls().length, 1);

  buttons(host, "批准")[0].click();
  await flush();
  buttons(host, "确认批准")[0].click();
  await flush();

  assert.equal(putCalls().length, 1);
  assert.equal(putCalls()[0][1], "/lab/reservations/1/review");
  assert.equal(getPendingCalls().length, 2);
  assert.ok(host.textContent.includes("已批准"));
  assert.equal(tableRows(host).length, 1);
  app.unmount();
  host.remove();
});

test("validates the reject reason with Unicode code point boundaries", async () => {
  serverRows = [reservation(1)];
  const { app, host } = mount();
  await flush();

  buttons(host, "驳回")[0].click();
  await flush();
  const modal = dialog(host);
  assert.ok(modal);

  const confirm = buttons(host, "确认驳回")[0];
  assert.equal(confirm.disabled, true);

  setTextarea(host, "测".repeat(200));
  await flush();
  assert.ok(host.textContent.includes("已输入 200 / 200"));
  assert.equal(confirm.disabled, false);

  setTextarea(host, "测".repeat(201));
  await flush();
  assert.ok(host.textContent.includes("已输入 201 / 200"));
  assert.equal(confirm.disabled, true);
  assert.ok(host.textContent.includes("驳回原因不能超过200个字符"));

  setTextarea(host, "   ");
  await flush();
  assert.equal(confirm.disabled, true);
  assert.ok(host.textContent.includes("驳回原因不能为空"));
  app.unmount();
  host.remove();
});

test("rejects with a valid reason and reloads the pending list", async () => {
  serverRows = [reservation(1)];
  const { app, host } = mount();
  await flush();

  buttons(host, "驳回")[0].click();
  await flush();
  setTextarea(host, "不符合规范");
  await flush();
  buttons(host, "确认驳回")[0].click();
  await flush();

  assert.equal(putCalls().length, 1);
  assert.equal(putCalls()[0][1], "/lab/reservations/1/review");
  assert.deepEqual(putCalls()[0][2], {
    action: "REJECT",
    reason: "不符合规范",
  });
  assert.equal(getPendingCalls().length, 2);
  assert.ok(host.textContent.includes("已驳回"));
  assert.equal(tableRows(host).length, 0);
  app.unmount();
  host.remove();
});

test("refetches the pending list after a 409 conflict", async () => {
  serverRows = [reservation(1)];
  reviewBehavior = () => {
    throw Object.assign(new Error("预约状态已变化"), { status: 409 });
  };
  const { app, host } = mount();
  await flush();

  buttons(host, "批准")[0].click();
  await flush();
  buttons(host, "确认批准")[0].click();
  await flush();

  assert.equal(putCalls().length, 1);
  assert.equal(getPendingCalls().length, 2);
  assert.ok(host.textContent.includes("预约状态已变化"));
  app.unmount();
  host.remove();
});

test("handles 403, 404 and network errors without losing existing rows", async () => {
  const cases = [
    [Object.assign(new Error("无权限"), { status: 403 }), "当前账号无权审批预约"],
    [Object.assign(new Error("不存在"), { status: 404 }), "预约不存在或已被处理"],
    [new Error("网络请求失败"), "网络请求失败"],
  ];
  for (const [failure, message] of cases) {
    calls = [];
    serverRows = [reservation(1)];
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

test("prevents duplicate review submissions while a request is in flight", async () => {
  serverRows = [reservation(1)];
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
