// Run only against a disposable development or test database.
import assert from "node:assert/strict";

const base = process.env.SMOKE_BASE_URL ?? "http://localhost:8080";
const adminName = process.env.ADMIN_USERNAME;
const adminPassword = process.env.ADMIN_PASSWORD;
assert.ok(adminName && adminPassword, "Set ADMIN_USERNAME and ADMIN_PASSWORD for the test server");

async function request(path, { method = "GET", body, token, expected = 200 } = {}) {
  const result = await fetch(base + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token && { Authorization: `Bearer ${token}` }),
    },
    body: body && JSON.stringify(body),
  });
  assert.equal(result.status, expected, `${method} ${path}`);
  const payload = await result.json();
  assert.equal(payload.code, expected, `${method} ${path} business code`);
  return payload;
}

const login = async (username, password) => {
  const { token } = await request("/login", { method: "POST", body: { username, password } });
  assert.ok(token, "Expected a login token");
  return token;
};

const code = `B_${Date.now()}`;
const account = { username: code.toLowerCase(), password: `Test-${crypto.randomUUID()}` };
const admin = await login(adminName, adminPassword);
await request("/register", { method: "POST", body: account });
const user = await login(account.username, account.password);
const payload = { code, name: code, location: "测试实验室", description: "设备验证" };
const create = { method: "POST", body: payload };
await request("/lab/equipment", { expected: 401 });
await request("/lab/equipment", { ...create, token: user, expected: 403 });
const { data: equipment } = await request("/lab/equipment", { ...create, token: admin });
await request("/lab/equipment", { ...create, token: admin, expected: 409 });

const resource = `/lab/equipment/${equipment.equipmentId}`;
const edit = { name: `${code}_edited`, location: payload.location, description: payload.description };
await request(resource, { method: "PUT", token: admin, body: { ...edit, code: "forbidden" }, expected: 400 });
await request(resource, { method: "PUT", token: admin, body: edit });
const { data: detail } = await request(resource, { token: user });
assert.equal(detail.name, edit.name);
assert.equal(detail.code, code);
const { data: matches } = await request(`/lab/equipment?q=${code}&status=AVAILABLE`, { token: user });
assert.deepEqual(matches.map((row) => row.equipmentId), [equipment.equipmentId]);

const date = new Intl.DateTimeFormat("sv-SE", { timeZone: "Asia/Shanghai" }).format(new Date());
const slots = `${resource}/availability?date=${date}`;
const { data: availability } = await request(slots, { token: user });
assert.equal(availability.timezone, "Asia/Shanghai");
assert.equal(availability.slots.length, 24);
assert.equal(availability.slots[0].slotStart, `${date}T00:00:00Z`);
assert.equal(availability.slots[23].slotEnd, `${date}T12:00:00Z`);
await request(`${resource}/status`, { method: "PUT", token: admin, body: { status: "MAINTENANCE" } });
const { data: maintenance } = await request(slots, { token: user });
assert.ok(maintenance.slots.every((slot) => slot.state === "MAINTENANCE"));
console.log("Equipment HTTP smoke passed: six endpoints, authorization, duplicate code, 24 UTC slots, maintenance.");
