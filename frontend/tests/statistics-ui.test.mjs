import { test, mock, beforeEach, afterEach } from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";
const dom = new JSDOM("<!doctype html><html><body></body></html>", { url: "http://localhost/" });
for (const key of ["window","document","Document","Node","Element","HTMLElement","SVGElement","Event","MouseEvent","CustomEvent","MutationObserver","history","location","localStorage"])
  globalThis[key]=dom.window[key];
let role, calls, failure, gate, empty;
const summary={reservationCount:8,approvedCount:3,completedUsageCount:2,totalUsageSeconds:3722};
const equipment=[
  {equipmentId:1,equipmentName:"显微镜",reservationCount:6,approvedCount:2,completedUsageCount:1,totalUsageSeconds:61},
  {equipmentId:2,equipmentName:"离心机",reservationCount:1,approvedCount:1,completedUsageCount:1,totalUsageSeconds:3661},
  {equipmentId:3,equipmentName:"零时长设备",reservationCount:1,approvedCount:0,completedUsageCount:0,totalUsageSeconds:0},
];
const person={userId:41,userName:"synthetic",nickName:"统计测试",sex:"2"};
const http={async get(url,config){
  calls.push([url,config]);
  if(url==="/getInfo")return {data:{code:200,user:person,roles:[role]}};
  if(url==="/system/user/profile")return {data:{code:200,data:person}};
  if(!url.startsWith("/lab/usage/statistics"))throw new Error("Unexpected GET "+url);
  if(gate)await gate;
  if(failure)throw new Error(failure);
  if(url==="/lab/usage/statistics")return {data:{code:200,data:summary}};
  if(url==="/lab/usage/statistics/range")return {data:{code:200,data:{
    ...config.params,timeZone:"Asia/Shanghai",
    totals:empty?{reservationCount:0,approvedCount:0,completedUsageCount:0,totalUsageSeconds:0}:summary,
    equipment:empty?[]:[equipment[1],equipment[0],equipment[2]],ranking:empty?[]:[equipment[1],equipment[0],equipment[2]],
  }}};
  throw new Error("Unexpected path");
}};
mock.module(new URL("../src/api/http.ts",import.meta.url).href,{defaultExport:http,namedExports:{tokenKey:"statistics-session"}});
const {createApp,nextTick}=await import("vue");
const {createPinia,setActivePinia}=await import("pinia");
const {useAuthStore}=await import("../src/stores/auth.ts");
const {default:router}=await import("../src/router/index.ts");
const {default:App}=await import("../src/App.vue");
let app,host,pinia;
async function flush(){for(let i=0;i<6;i++){await nextTick();await new Promise(r=>setTimeout(r,0));}}
async function mount(as="admin",path="/statistics"){
  role=as;const auth=useAuthStore(pinia);auth.token=as?"synthetic-session":"";auth.user=null;auth.roles=[];
  await router.push(path);
  host=document.createElement("div");document.body.append(host);
  app=createApp(App);app.use(pinia);app.use(router);app.mount(host);await flush();
}
function button(text){return [...host.querySelectorAll("button")].find(x=>x.textContent.trim()===text);}
function dates(start="2030-05-02",end="2030-05-02"){
  for(const [label,value] of [["开始日期",start],["结束日期",end]]){
    const input=host.querySelector(`input[aria-label="${label}"]`);input.value=value;input.dispatchEvent(new Event("input",{bubbles:true}));
  }
}
async function submit(){host.querySelector(".statistics-filter").dispatchEvent(new Event("submit",{bubbles:true,cancelable:true}));await flush();}
const menu=()=>[...host.querySelectorAll(".sidebar a")].find(x=>x.textContent.trim()==="使用统计");
const requests=()=>calls.filter(x=>x[0].startsWith("/lab/usage/statistics"));
beforeEach(()=>{calls=[];failure="";gate=null;empty=false;localStorage.clear();pinia=createPinia();setActivePinia(pinia);});
afterEach(()=>{app?.unmount();host?.remove();});

test("administrator reaches statistics by actual menu and sees all four totals",async()=>{
  await mount("admin","/profile");assert.ok(menu());menu().dispatchEvent(new MouseEvent("click",{bubbles:true,cancelable:true,button:0}));
  const deadline=Date.now()+3000;while(!host.querySelector(".statistics-metrics")&&Date.now()<deadline)await flush();
  assert.equal(router.currentRoute.value.path,"/statistics");
  assert.equal(host.querySelector(".statistics-page h1").textContent,"使用统计");
  assert.deepEqual([...host.querySelectorAll("dd")].map(x=>x.textContent),["8","3","2","1 小时 2 分 2 秒"]);
  assert.deepEqual(requests(),[["/lab/usage/statistics",undefined]]);
  assert.equal(host.querySelectorAll('input[type="date"]').length,2);assert.equal(host.querySelector("select"),null);
});
test("date query sends only date strings and renders equipment and descending duration ranking",async()=>{
  await mount();dates();await submit();
  assert.deepEqual(requests()[1],["/lab/usage/statistics/range",{params:{dateFrom:"2030-05-02",dateTo:"2030-05-02"}}]);
  assert.match(host.textContent,/2030-05-02 至 2030-05-02（北京时间）/);
  const cells = label => [...host.querySelectorAll(`table[aria-label="${label}"] tbody tr`)]
    .map(row => [...row.children].map(cell => cell.textContent.trim()));
  assert.deepEqual(cells("设备统计"),[
    ["离心机（#2）","1","1","1","1 小时 1 分 1 秒"],
    ["显微镜（#1）","6","2","1","0 小时 1 分 1 秒"],
    ["零时长设备（#3）","1","0","0","0 小时 0 分 0 秒"],
  ]);
  assert.deepEqual(cells("设备使用时长排名"),[
    ["1","离心机（#2）","1 小时 1 分 1 秒"],
    ["2","显微镜（#1）","0 小时 1 分 1 秒"],
    ["3","零时长设备（#3）","0 小时 0 分 0 秒"],
  ]);
  // Check completed seconds from each visible duration, independent of the page formatter.
  const seconds = text => { const [h,m,s]=text.match(/\d+/g).map(Number);return h*3600+m*60+s; };
  assert.deepEqual(cells("设备统计").map(row=>seconds(row[4])),[3661,61,0]);
  assert.deepEqual(cells("设备使用时长排名").map(row=>seconds(row[2])),[3661,61,0]);
  assert.match(host.textContent,/跨午夜不拆分/);
  button("查看全部汇总").click();await flush();assert.equal(requests().at(-1)[0],"/lab/usage/statistics");
  assert.equal(host.querySelector("input").value,"");assert.equal(host.querySelector("table"),null);
});
test("invalid or partial dates do not request date statistics",async()=>{
  await mount();
  for(const [start,end] of [["",""],["2030-05-02",""],["2030-05-03","2030-05-02"]]){
    dates(start,end);await submit();assert.match(host.querySelector('[role="alert"]').textContent,/请选择有效/);
  }
  assert.equal(requests().length,1);
});
for (const [from,last,tooFar] of [
  ["2030-05-01","2030-05-31","2030-06-01"],
  ["2030-12-15","2031-01-14","2031-01-15"],
  ["2032-02-01","2032-03-02","2032-03-03"],
]) test(`inclusive 31 days accepted and 32 blocked from ${from}`,async()=>{
  await mount();dates(from,last);await submit();
  assert.deepEqual(requests().at(-1),["/lab/usage/statistics/range",{params:{dateFrom:from,dateTo:last}}]);
  const count=requests().length;
  dates(from,tooFar);await submit();
  assert.equal(requests().length,count);
  assert.match(host.querySelector('[role="alert"]').textContent,/包含首尾，最多31天/);
  button("查看全部汇总").click();await flush();
  assert.equal(requests().at(-1)[0],"/lab/usage/statistics");
});
test("empty range displays zero totals and explicit empty equipment and ranking",async()=>{
  await mount();empty=true;dates();await submit();
  assert.deepEqual([...host.querySelectorAll("dd")].map(x=>x.textContent),["0","0","0","0 小时 0 分 0 秒"]);
  assert.match(host.textContent,/所选日期内暂无预约/);assert.match(host.textContent,/暂无设备排名/);
});
test("range failure clears previous results and retry recovers",async()=>{
  await mount();dates();await submit();
  failure="网络错误";await submit();assert.match(host.textContent,/网络错误/);
  assert.equal(host.querySelector("table"),null);assert.equal(host.querySelector("dd"),null);
  failure="";await submit();assert.ok(host.querySelector("table"));
});
test("initial failure remains an error and whole-summary retry recovers",async()=>{
  failure="没有操作权限";await mount();assert.match(host.textContent,/没有操作权限/);assert.equal(host.querySelector("dd"),null);
  failure="";button("查看全部汇总").click();await flush();assert.ok(host.querySelector("dd"));
});
test("pending request disables controls and suppresses duplicate submissions",async()=>{
  await mount();dates();let release;gate=new Promise(r=>release=r);
  await submit();await submit();assert.equal(requests().length,2);
  assert.ok([...host.querySelectorAll(".statistics-filter input,.statistics-filter button")].every(x=>x.disabled));
  assert.equal(host.querySelector("dd"),null);release();await flush();assert.ok(host.querySelector("dd"));
});
test("ordinary user cannot see menu or navigate directly to statistics",async()=>{
  await mount("user");assert.equal(router.currentRoute.value.path,"/profile");assert.equal(menu(),undefined);
  assert.equal(host.querySelector(".statistics-page"),null);assert.equal(requests().length,0);
});
test("anonymous direct navigation requires login",async()=>{
  await mount(null);assert.equal(router.currentRoute.value.path,"/login");assert.equal(menu(),undefined);assert.equal(requests().length,0);
});
test("statistics API rejects invalid response envelopes",async()=>{
  const api=await import("../src/api/statistics.ts");const original=http.get;
  try {
    for(const response of [{code:200},{code:200,data:null},{code:403,data:summary}]){
      http.get=async()=>({data:response});
      await assert.rejects(()=>api.getSummary());await assert.rejects(()=>api.getRange("2030-05-02","2030-05-02"));
    }
  } finally {http.get=original;}
});

