import { test, mock, beforeEach, afterEach } from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";
const dom = new JSDOM("<!doctype html><html><body></body></html>", { url: "http://localhost/usage" });
for (const key of ["window", "document", "Node", "Element", "HTMLElement", "SVGElement", "Event", "CustomEvent", "MutationObserver"]) globalThis[key] = dom.window[key];
let calls, server, serverB, queryFailure, writeFailure, gate, rows, route, replaceGate, getQueues, listFailure, writeBeforeFailure;
function deferred() { let resolve,reject;const promise=new Promise((a,b)=>{resolve=a;reject=b;});return {promise,resolve,reject}; }
const detail = (status = "IN_USE") => ({ usageId: 7, reservationId: 1, actualStart: "2020-01-01T00:00:00Z", actualEnd: status === "COMPLETED" ? "2020-01-01T00:01:00Z" : null, durationSeconds: status === "COMPLETED" ? 60 : null, status, notes: "" });
const http = {
  async get(url) {
    calls.push(["get", url]);
    if (url === "/lab/reservations/mine") { if(listFailure) throw new Error("预约网络错误"); return { data: { code: 200, data: rows } }; }
    const match=/^\/lab\/usage\/by-reservation\/(1|2)$/.exec(url);
    if (!match) throw new Error(`Unexpected GET ${url}`);
    const id=Number(match[1]);
    const snapshot=id===1?server:serverB;
    const pending=getQueues[id].shift();
    if(pending) await pending.promise;
    if (queryFailure) throw new Error("网络错误");
    return { data: { code: 200, data: snapshot && { ...snapshot } } };
  },
  async post(url, body) {
    calls.push(["post", url, body]);
    const start=/^\/lab\/usage\/start\/(1|2)$/.exec(url);
    const finish=/^\/lab\/usage\/(7|8)\/finish$/.exec(url);
    if (!start && !finish) throw new Error(`Unexpected POST ${url}`);
    const id=start?Number(start[1]):Number(finish[1])-6;
    if(finish && !(id===1?server:serverB)) throw new Error("Cannot finish missing usage");
    if (gate) await gate;
    if (writeBeforeFailure) throw new Error("请求未送达");
    const result={...detail(start?"IN_USE":"COMPLETED"),reservationId:id,usageId:id+6,notes:start?"":body.notes};
    if(id===1)server=result;else serverB=result;
    if (writeFailure) throw new Error("响应丢失");
    return { data: { code: 200, data: { ...result } } };
  },
};
mock.module(new URL("../src/api/http.ts", import.meta.url).href, { defaultExport: http });
mock.module("vue-router", { namedExports: { useRoute: () => route, useRouter: () => ({ replace: async ({ query }) => { if(replaceGate) await replaceGate; route.query = query; } }) } });
const { createApp, nextTick, reactive } = await import("vue");
const { default: View } = await import("../src/views/UsageRegistrationView.vue");
const api = await import("../src/api/usage.ts");
let app, host;
async function flush() { for (let i=0;i<6;i++) { await nextTick(); await new Promise(resolve => setTimeout(resolve,0)); } }
async function mount(id="1") { route.query.reservationId=id; host=document.createElement("div");document.body.append(host);app=createApp(View);app.mount(host);await flush(); }
function button(text) { return [...host.querySelectorAll("button")].find(b=>b.textContent.trim()===text); }
function posts() { return calls.filter(c=>c[0]==="post"); }
beforeEach(() => {
  listFailure=false;writeBeforeFailure=false;calls=[];server=null;serverB=null;replaceGate=null;getQueues={1:[],2:[]};queryFailure=false;writeFailure=false;gate=null;route=reactive({query:{}});
  rows=[{reservationId:1,equipmentName:"过去设备",slotStart:"2020-01-01T00:00:00Z",slotEnd:"2020-01-01T01:00:00Z",status:"APPROVED"}, {reservationId:2,equipmentName:"待审批设备",slotStart:"2030-01-01T00:00:00Z",slotEnd:"2030-01-01T01:00:00Z",status:"PENDING"}];
});
afterEach(()=>{app?.unmount();host?.remove();});
test("past approved reservations remain accessible, pending excluded", async()=>{ await mount();assert.match(host.textContent,/过去设备/);assert.doesNotMatch(host.textContent,/待审批设备/);assert.ok(button("开始使用")); });
test("refresh restores server in-use record", async()=>{server=detail();await mount();assert.ok(button("结束使用"));assert.match(host.textContent,/使用中/);assert.equal(posts().length,0);});
test("completed record restores original notes and no write control",async()=>{server={...detail("COMPLETED"),notes:"已保存"};await mount();assert.match(host.textContent,/已完成/);assert.equal(host.querySelector("textarea").value,"已保存");assert.equal(button("开始使用"),undefined);assert.equal(button("结束使用"),undefined);});
test("failed query never appears unstarted and retry recovers",async()=>{queryFailure=true;await mount();assert.match(host.textContent,/状态查询失败/);assert.doesNotMatch(host.textContent,/尚未开始/);assert.equal(button("开始使用"),undefined);queryFailure=false;button("刷新使用状态").click();await flush();assert.ok(button("开始使用"));});
test("lost start response recovers in-use from server",async()=>{writeFailure=true;await mount();button("开始使用").click();await flush();assert.ok(button("结束使用"));assert.match(host.textContent,/操作未确认/);assert.equal(posts().length,1);});
test("lost finish response recovers completed and first notes",async()=>{server=detail();writeFailure=true;await mount();const input=host.querySelector("textarea");input.value="实验备注";input.dispatchEvent(new Event("input"));await flush();button("结束使用").click();await flush();assert.match(host.textContent,/已完成/);assert.equal(input.value,"实验备注");assert.equal(posts().length,1);});
test("failed write followed by failed recovery leaves unknown state",async()=>{writeFailure=true;await mount();queryFailure=true;button("开始使用").click();await flush();assert.match(host.textContent,/当前状态未知/);assert.doesNotMatch(host.textContent,/尚未开始/);assert.equal(button("开始使用"),undefined);});
test("duplicate clicks submit once and disable selector",async()=>{let release;gate=new Promise(r=>release=r);await mount();const begin=button("开始使用");begin.click();begin.click();await flush();assert.equal(posts().length,1);assert.equal(host.querySelector("select").disabled,true);release();await flush();assert.ok(button("结束使用"));});
test("1000 supplementary codepoints allowed, 1001 blocked",async()=>{server=detail();await mount();const input=host.querySelector("textarea");input.value="😀".repeat(1001);input.dispatchEvent(new Event("input"));await flush();assert.equal(button("结束使用").disabled,true);input.value="😀".repeat(1000);input.dispatchEvent(new Event("input"));await flush();assert.equal(button("结束使用").disabled,false);button("结束使用").click();await flush();assert.equal(posts()[0][2].notes,"😀".repeat(1000));});
test("empty notes are submitted as empty string",async()=>{server=detail();await mount();button("结束使用").click();await flush();assert.deepEqual(posts()[0][2],{notes:""});});
test("selection is written to URL and reads status",async()=>{await mount("");const select=host.querySelector("select");select.value="1";select.dispatchEvent(new Event("change"));await flush();assert.equal(route.query.reservationId,"1");assert.ok(button("开始使用"));});
test("API preserves explicit null but rejects missing data or business failure",async()=>{assert.equal(await api.getUsage(1),null);const original=http.get;try{http.get=async()=>({data:{code:200}});await assert.rejects(()=>api.getUsage(1));http.get=async()=>({data:{code:409,data:null}});await assert.rejects(()=>api.getUsage(1));}finally{http.get=original;}});

test("route navigation during write cannot apply previous reservation response",async()=>{let release;gate=new Promise(r=>release=r);await mount();button("开始使用").click();await flush();route.query.reservationId="2";await flush();release();await flush();assert.equal(host.querySelector("select").value,"2");assert.match(host.textContent,/尚未开始/);assert.equal(button("结束使用"),undefined);});

test("lookup and start use reservation ID while finish uses usage ID",async()=>{
  await mount();button("开始使用").click();await flush();button("结束使用").click();await flush();
  assert.ok(calls.some(c=>c[1]==="/lab/usage/by-reservation/1"));
  assert.equal(posts()[0][1],"/lab/usage/start/1");assert.equal(posts()[1][1],"/lab/usage/7/finish");
  await assert.rejects(()=>http.get("/lab/usage/by-reservation/7"));
  await assert.rejects(()=>http.post("/lab/usage/1/finish",{}));
});
test("delayed router replacement immediately hides previous actionable usage",async()=>{
  server=detail();rows[1].status="APPROVED";await mount();
  const wait=deferred();replaceGate=wait.promise;
  const select=host.querySelector("select");select.value="2";select.dispatchEvent(new Event("change"));await flush();
  assert.equal(button("结束使用"),undefined);assert.doesNotMatch(host.textContent,/实际开始：/);
  wait.resolve();await flush();
});
for(const failure of [false,true])test(`late A GET ${failure?"failure":"success"} cannot overwrite B`,async()=>{
  await mount();const wait=deferred();getQueues[1].push(wait);button("刷新使用状态").click();await flush();
  serverB={...detail("COMPLETED"),reservationId:2,usageId:8,notes:"B saved"};route.query.reservationId="2";await flush();
  if(failure)wait.reject(new Error("old A failed"));else wait.resolve();await flush();
  assert.match(host.textContent,/已完成/);assert.equal(host.querySelector("textarea").value,"B saved");assert.doesNotMatch(host.textContent,/old A failed/);
});
for(const lateFailure of [false,true])test(`A-B-A write recovery invalidates older GET ${lateFailure?"failure":"success"}`,async()=>{
  const write=deferred();gate=write.promise;await mount();button("开始使用").click();await flush();
  route.query.reservationId="2";await flush();const read=deferred();getQueues[1].push(read);route.query.reservationId="1";await flush();
  write.resolve();await flush();assert.ok(button("结束使用"));
  if(lateFailure)read.reject(new Error("stale A read"));else read.resolve();await flush();
  assert.ok(button("结束使用"));assert.doesNotMatch(host.textContent,/尚未开始|stale A read/);
  assert.ok(calls.filter(c=>c[1]==="/lab/usage/by-reservation/1").length>=3);
});
test("empty approved list and server start rules are explained",async()=>{rows=[];await mount("");assert.match(host.textContent,/暂无已批准预约/);assert.match(host.textContent,/首次开始须在预约时间内且设备非维护，最终由服务器判断/);});

// UTC 日期跨上海午夜；按各自标签核对，防止漏字段、交换字段或按测试机器时区显示。
test("refresh restores actual start and end in Shanghai across date boundary",async()=>{
  server={...detail("COMPLETED"),actualStart:"2030-05-01T16:05:00Z",actualEnd:"2030-05-01T16:06:01Z",durationSeconds:61};
  await mount();
  const originalHost=host;app.unmount();originalHost.remove();
  await mount("1"); // 模拟刷新，重新挂载并从服务器读取；不保留页面内状态。
  const times=[...host.querySelectorAll("time")];assert.equal(times.length,2);
  const startLine=times.find(t=>t.parentElement.textContent.startsWith("实际开始："));
  const endLine=times.find(t=>t.parentElement.textContent.startsWith("实际结束："));
  assert.ok(startLine);assert.ok(endLine);
  assert.equal(startLine.getAttribute("datetime"),"2030-05-01T16:05:00Z");
  assert.equal(endLine.getAttribute("datetime"),"2030-05-01T16:06:01Z");
  assert.match(startLine.textContent,/2030[\/-]0?5[\/-]0?2\s+00:05:00/);
  assert.match(endLine.textContent,/2030[\/-]0?5[\/-]0?2\s+00:06:01/);
  assert.match(host.textContent,/使用时长：61 秒/);assert.equal(posts().length,0);
  assert.equal(calls.filter(c=>c[1]==="/lab/usage/by-reservation/1").length,2);
});

for (const begun of [false,true]) test(`write failure before persistence restores ${begun?"in-use":"unstarted"} state`,async()=>{
  server=begun?detail():null;writeBeforeFailure=true;await mount();
  if(begun){const input=host.querySelector("textarea");input.value="未保存备注";input.dispatchEvent(new Event("input"));await flush();}
  button(begun?"结束使用":"开始使用").click();await flush();
  assert.match(host.textContent,/操作未确认/);assert.ok(button(begun?"结束使用":"开始使用"));
  assert.equal(server?.status ?? null,begun?"IN_USE":null);
  if(begun)assert.equal(host.querySelector("textarea").value,"未保存备注");
  writeBeforeFailure=false;button(begun?"结束使用":"开始使用").click();await flush();
  assert.equal(server.status,begun?"COMPLETED":"IN_USE");
});

test("reservation list failure remains separate from URL-selected usage and can retry",async()=>{
  listFailure=true;server=detail();await mount();
  assert.match(host.textContent,/预约加载失败：预约网络错误/);assert.ok(button("结束使用"));
  assert.doesNotMatch(host.textContent,/使用状态查询失败/);
  listFailure=false;button("重试预约加载").click();await flush();
  assert.doesNotMatch(host.textContent,/预约加载失败/);assert.match(host.textContent,/过去设备/);assert.ok(button("结束使用"));
});
