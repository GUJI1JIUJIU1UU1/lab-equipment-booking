// Run against a dedicated development/test deployment. Creates a synthetic user; prints no tokens.
import assert from "node:assert/strict";
const base = (process.env.SMOKE_BASE_URL || "http://localhost:8080").replace(
  /\/$/,
  "",
);
const username = "smoke_" + Date.now().toString(36);
const password = "Synthetic-" + crypto.randomUUID();
let passed = 0;

async function request(
  path,
  { method = "GET", body, token, expected = 200 } = {},
) {
  const response = await fetch(base + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: "Bearer " + token } : {}),
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  const result = await response.json();
  assert.equal(response.status, expected, `${method} ${path} HTTP status`);
  if (path !== "/lab/health")
    assert.equal(result.code, expected, `${path} business code`);
  passed++;
  return result;
}
async function login(name, pass) {
  const result = await request("/login", {
    method: "POST",
    body: { username: name, password: pass },
  });
  assert.ok(result.token);
  return result.token;
}
await request("/lab/health");
await request("/getInfo", { expected: 401 });
await request("/register", { method: "POST", body: { username, password } });
await request("/register", {
  method: "POST",
  body: { username, password, role: "admin" },
  expected: 400,
});
await request("/register", {
  method: "POST",
  body: { username, password },
  expected: 409,
});
const token = await login(username, password);
const info = await request("/getInfo", { token });
assert.deepEqual(info.roles, ["user"]);
assert.equal(info.user.password, undefined);
await request("/system/user/profile", {
  method: "PUT",
  token,
  body: {
    nickName: "联调测试",
    email: "synthetic@example.test",
    phonenumber: "",
    sex: "2",
  },
});
const profile = await request("/system/user/profile", { token });
assert.equal(profile.data.nickName, "联调测试");
await request("/system/user/profile", {
  method: "PUT",
  token,
  body: { nickName: "x", userId: 1 },
  expected: 400,
});
await request("/lab/accounts/users", { token, expected: 403 });
await request("/logout", { method: "POST", token });
await request("/getInfo", { token, expected: 401 });
if (process.env.SMOKE_ADMIN_USERNAME && process.env.SMOKE_ADMIN_PASSWORD) {
  const admin = await login(
    process.env.SMOKE_ADMIN_USERNAME,
    process.env.SMOKE_ADMIN_PASSWORD,
  );
  const old = await login(username, password);
  const url = `/lab/accounts/users/${info.user.userId}/status`;
  await request(url, { method: "PUT", token: admin, body: { status: "1" } });
  await request("/getInfo", { token: old, expected: 401 });
  await request(url, { method: "PUT", token: admin, body: { status: "0" } });
  await request("/getInfo", { token: old, expected: 401 });
  const fresh = await login(username, password);
  await request("/getInfo", { token: fresh });
  await request("/logout", { method: "POST", token: fresh });
  await request("/logout", { method: "POST", token: admin });
}
console.log(
  `PASS: ${passed} HTTP checks; synthetic test account retained: ${username}`,
);
