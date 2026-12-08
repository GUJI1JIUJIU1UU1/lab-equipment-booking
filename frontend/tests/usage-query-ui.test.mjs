import { test, mock, beforeEach, afterEach } from "node:test";
import assert from "node:assert/strict";
import { JSDOM } from "jsdom";
const dom = new JSDOM("<!doctype html><html><body></body></html>", { url: "http://localhost/" });
for (const key of ["window", "document", "Document", "Node", "Element", "HTMLElement", "SVGElement", "Event", "MouseEvent", "CustomEvent", "MutationObserver", "history", "location", "localStorage"]) globalThis[key] = dom.window[key];
let role, calls, response, queue;
const row = {usageId:1,equipmentName:"查询设备",applicantName:"使用人",actualStart:"2030-05-01T16:05:00Z",actualEnd:null,durationSeconds:null,status:"IN_USE"};
const http = { async get(url,config) {
  if(url==="/getInfo")return {data:{code:200,user:{userId:1,nickName:"测试"},roles:[role]}};
  if(url==="/system/user/profile")return {data:{code:200,data:{userId:1,nickName:"测试"}}};
  assert.equal(url,"/lab/usage/search");calls.push({...config.params});
  const item=queue.shift();if(item)return item;
  if(response instanceof Error)throw response;
  return {data:response};
}};
mock.module(new URL("../src/api/http.ts",import.meta.url).href,{defaultExport:http,namedExports:{tokenKey:"query-test"}});
const {createApp,nextTick}=await import("vue");
const {createPinia,setActivePinia}=await import("pinia");
const {useAuthStore}=await import("../src/stores/auth.ts");
const {default:router}=await import("../src/router/index.ts");
const {default:App}=await import("../src/App.vue");
const {searchUsage}=await import("../src/api/usageQuery.ts");
let app,host,pinia;
async function flush(){for(let i=0;i<8;i++){await nextTick();await new Promise(r=>setTimeout(r,0));}}
async function mount(who="user",path="/usage-records"){
  role=who;const auth=useAuthStore(pinia);auth.token=who?"synthetic":"";auth.user=null;auth.roles=[];
  await router.push(path);host=document.createElement("div");document.body.append(host);app=createApp(App);app.use(pinia);app.use(router);app.mount(host);await flush();
}
function button(text){return [...host.querySelectorAll("button")].find(b=>b.textContent.trim()===text);}
function input(name,value){const el=host.querySelector(`[name=${name}]`);el.value=value;el.dispatchEvent(new Event(el.tagName==="SELECT"?"change":"input",{bubbles:true}));}
async function submit(){host.querySelector(".usage-filters").dispatchEvent(new Event("submit",{bubbles:true,cancelable:true}));await flush();}
function deferred(){let resolve,reject;const promise=new Promise((a,b)=>{resolve=a;reject=b;});return {promise,resolve,reject};}
beforeEach(()=>{calls=[];queue=[];response={code:200,rows:[row],total:41};localStorage.clear();pinia=createPinia();setActivePinia(pinia);});
afterEach(()=>{app?.unmount();host?.remove();});
for(const who of ["user","admin"])test(`${who} production menu and route with role form`,async()=>{
  await mount(who,"/profile");const link=host.querySelector('a[href="/usage-records"]');assert.ok(link);
  link.dispatchEvent(new MouseEvent("click",{bubbles:true,cancelable:true,button:0}));
  for(let i=0;i<30&&!host.querySelector(".usage-filters");i++)await flush();
  assert.equal(router.currentRoute.value.name,"usage-records");assert.match(host.querySelector(".breadcrumb").textContent,/使用记录/);
  assert.equal(!!host.querySelector('[name="userId"]'),who==="admin");assert.deepEqual(calls[0],{pageNum:1,pageSize:20});
  assert.match(host.textContent,/2030\/05\/02 00:05:00/);assert.match(host.textContent,/使用中/);
});
test("combined filter, paging snapshot, page-size and filter reset",async()=>{
  await mount("admin");input("equipmentId","5");input("userId","7");input("status","COMPLETED");input("dateFrom","2030-05-01");input("dateTo","2030-05-31");await submit();
  assert.deepEqual(calls.at(-1),{equipmentId:"5",userId:"7",status:"COMPLETED",dateFrom:"2030-05-01",dateTo:"2030-05-31",pageNum:1,pageSize:20});
  input("equipmentId","99");button("下一页").click();await flush();assert.equal(calls.at(-1).pageNum,2);assert.equal(calls.at(-1).equipmentId,"5");
  input("pageSize","50");await flush();assert.equal(calls.at(-1).pageNum,1);assert.equal(calls.at(-1).pageSize,50);
  await submit();assert.equal(calls.at(-1).equipmentId,"99");assert.equal(calls.at(-1).pageNum,1);
  button("重置").click();await flush();assert.deepEqual(calls.at(-1),{pageNum:1,pageSize:50});assert.equal(host.querySelector('[name="dateFrom"]').value,"");
});
test("loading failure retry and empty results are separate",async()=>{
  const wait=deferred();queue.push(wait.promise);await mount();assert.match(host.textContent,/正在加载/);assert.doesNotMatch(host.textContent,/暂无使用记录/);
  wait.reject(new Error("网络故障"));await flush();assert.match(host.textContent,/加载失败：网络故障/);assert.doesNotMatch(host.textContent,/暂无使用记录/);
  response={code:200,rows:[],total:0};button("重试").click();await flush();assert.match(host.textContent,/暂无使用记录/);assert.doesNotMatch(host.textContent,/加载失败/);assert.equal(button("下一页").disabled,true);
});
test("paging retains focused controls while loading and disables duplicate paging",async()=>{
  await mount();const next=button("下一页"),previous=button("上一页"),size=host.querySelector('[name="pageSize"]');
  const wait=deferred();queue.push(wait.promise);next.focus();next.click();await flush();
  assert.equal(button("下一页"),next);assert.equal(button("上一页"),previous);assert.equal(host.querySelector('[name="pageSize"]'),size);
  assert.equal(document.activeElement,next);assert.equal(next.getAttribute("aria-disabled"),"true");assert.equal(previous.getAttribute("aria-disabled"),"true");assert.equal(size.disabled,true);
  assert.equal(calls.at(-1).pageNum,2);const count=calls.length;next.click();previous.click();await flush();assert.equal(calls.length,count);
  wait.resolve({data:response});await flush();assert.equal(document.activeElement,next);assert.equal(button("下一页"),next);
  assert.equal(next.getAttribute("aria-disabled"),"false");assert.equal(previous.getAttribute("aria-disabled"),"false");assert.equal(next.disabled,false);assert.equal(previous.disabled,false);assert.equal(size.disabled,false);
});
test("mixed usage rows preserve status, Shanghai times, zero seconds and null placeholders in their cells",async()=>{
  response={code:200,total:3,rows:[row,
    {...row,usageId:2,status:"COMPLETED",actualEnd:"2030-05-01T16:05:00Z",durationSeconds:0},
    {...row,usageId:3,status:"COMPLETED",actualEnd:"2030-05-01T16:06:01Z",durationSeconds:61}]};
  await mount();const trs=[...host.querySelectorAll("tbody tr")];assert.equal(trs.length,3);
  for(const [index,tr] of trs.entries()){
    const cells=[...tr.querySelectorAll("td")];assert.equal(cells.length,7);
    assert.equal(cells[0].textContent,String(index+1));assert.equal(cells[1].textContent,"查询设备");assert.equal(cells[2].textContent,"使用人");
    assert.equal(cells[3].querySelector("time").getAttribute("datetime"),row.actualStart);assert.equal(cells[3].textContent,"2030/05/02 00:05:00");
    if(index===0){assert.equal(cells[4].textContent,"—");assert.equal(cells[4].querySelector("time"),null);assert.equal(cells[5].textContent,"—");assert.equal(cells[6].textContent,"使用中");}
    else {assert.equal(cells[4].querySelector("time").getAttribute("datetime"),response.rows[index].actualEnd);assert.equal(cells[4].textContent,index===1?"2030/05/02 00:05:00":"2030/05/02 00:06:01");assert.equal(cells[5].textContent,index===1?"0":"61");assert.equal(cells[6].textContent,"已完成");}
  }
});
for(const moveFocus of [false,true])test(`page-size change restores keyboard position without stealing moved focus (${moveFocus})`,async()=>{
  await mount();const size=host.querySelector('[name="pageSize"]');size.focus();
  const wait=deferred();queue.push(wait.promise);input("pageSize","50");await flush();
  assert.equal(host.querySelector('[name="pageSize"]'),size);assert.equal(size.disabled,true);assert.equal(calls.at(-1).pageSize,50);
  const equipment=host.querySelector('[name="equipmentId"]');if(moveFocus)equipment.focus();
  wait.resolve({data:response});await flush();assert.equal(size.disabled,false);assert.equal(document.activeElement,moveFocus?equipment:size);
});
for(const fail of [false,true])test(`stale ${fail?"failure":"success"} cannot overwrite newer query`,async()=>{
  await mount();const wait=deferred();queue.push(wait.promise);await submit();input("equipmentId","9");response={code:200,rows:[{...row,equipmentName:"最新设备"}],total:1};await submit();
  if(fail)wait.reject(new Error("旧错误"));else wait.resolve({data:{code:200,rows:[],total:0}});await flush();assert.match(host.textContent,/最新设备/);assert.doesNotMatch(host.textContent,/暂无使用记录|旧错误/);
});
test("anonymous route requires login",async()=>{await mount(null);assert.equal(router.currentRoute.value.path,"/login");assert.equal(calls.length,0);});
test("API rejects business errors and malformed page responses",async()=>{
  for(const body of [{code:400,msg:"非法筛选"},{code:200,rows:[]},{code:200,rows:null,total:0},{code:200,rows:[],total:-1}]){
    response=body;await assert.rejects(()=>searchUsage({pageNum:1,pageSize:20}));
  }
});
for(const fail of [false,true])test(`keyboard retry restores usable focus after ${fail?"failure":"success"}`,async()=>{
  response=new Error("初次失败");await mount();const original=button("重试");original.focus();
  const wait=deferred();queue.push(wait.promise);original.click();await flush();
  assert.equal(original.isConnected,false);assert.match(host.textContent,/正在加载/);
  if(fail)wait.reject(new Error("再次失败"));else wait.resolve({data:{code:200,rows:[row],total:1}});
  await flush();assert.equal(document.activeElement,button(fail?"重试":"查询"));
  if(fail){assert.notEqual(button("重试"),original);assert.match(host.textContent,/再次失败/);assert.doesNotMatch(host.textContent,/暂无使用记录/);}
  else {assert.equal(host.querySelectorAll("tbody tr").length,1);assert.equal(button("重试"),undefined);}
});
for(const fail of [false,true])for(const blur of [false,true])test(`retry respects focus moved elsewhere, failure=${fail}, then blur=${blur}`,async()=>{
  response=new Error("初次失败");await mount();const wait=deferred();queue.push(wait.promise);
  button("重试").focus();button("重试").click();await flush();
  const field=host.querySelector('[name="equipmentId"]');field.focus();if(blur)field.blur();
  if(fail)wait.reject(new Error("再次失败"));else wait.resolve({data:{code:200,rows:[row],total:1}});
  await flush();assert.equal(document.activeElement,blur?document.body:field);
});
for(const fail of [false,true])test(`obsolete retry ${fail?"failure":"success"} cannot restore focus or replace newer results`,async()=>{
  response=new Error("初次失败");await mount();const wait=deferred();queue.push(wait.promise);
  button("重试").focus();button("重试").click();await flush();
  response={code:200,rows:[{...row,equipmentName:"后发查询"}],total:1};await submit();
  assert.equal(document.activeElement,document.body);
  if(fail)wait.reject(new Error("过时失败"));else wait.resolve({data:{code:200,rows:[],total:0}});
  await flush();assert.equal(document.activeElement,document.body);assert.match(host.textContent,/后发查询/);assert.doesNotMatch(host.textContent,/过时失败|暂无使用记录/);
});
for(const fail of [false,true])test(`unmounted retry ${fail?"failure":"success"} never restores detached focus`,async()=>{
  response=new Error("初次失败");await mount();const wait=deferred();queue.push(wait.promise);
  const query=button("查询");let focusCalls=0;query.focus=()=>{focusCalls++;};
  button("重试").focus();button("重试").click();await flush();app.unmount();app=null;host.remove();
  if(fail)wait.reject(new Error("卸载后失败"));else wait.resolve({data:{code:200,rows:[row],total:1}});
  await flush();assert.equal(focusCalls,0);assert.equal(document.activeElement,document.body);
});
