const fs=require("node:fs"),vm=require("node:vm"),path=require("node:path"),assert=require("node:assert/strict");
const [arm,root,base]=process.argv.slice(2);
const ts=require(path.join(root,"frontend/node_modules/typescript"));
const token=process.env.NODE_API_TOKEN,targetId=Number(process.env.NODE_TARGET_USER_ID);
async function request(method,url,body){
 const r=await fetch(base+url,{method,headers:{"Content-Type":"application/json",Authorization:"Bearer "+token},...(body?{body:JSON.stringify(body)}:{})});
 const data=await r.json();if(r.status!==200||data.code!==200)throw new Error("HTTP "+r.status+" code "+data.code);return {data};
}
const http={get:url=>request("GET",url),put:(url,b)=>request("PUT",url,b),post:(url,b)=>request("POST",url,b)};
function evaluate(source,requires){
 const code=ts.transpileModule(source,{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
 const ctx={exports:{},require:n=>{if(n in requires)return requires[n];throw new Error(n)}};vm.runInNewContext(code,ctx);return ctx.exports;
}
const apiFile=arm==="X"?"account.ts":"userManagement.ts";
const adapter=evaluate(fs.readFileSync(path.join(root,"frontend/src/api",apiFile),"utf8"),{"./http":{default:http}});
const vue={ref:value=>({value}),reactive:value=>value,computed:fn=>({get value(){return fn()}}),onMounted:()=>{}};
const view=arm==="X"?"ProfileView.vue":"UserManagementView.vue";
const code=fs.readFileSync(path.join(root,"frontend/src/views",view),"utf8").match(/<script setup lang="ts">([\s\S]*?)<\/script>/)[1];
const expose=arm==="X"?"form,profile,load,submit,error,success":"users,load,askChange,confirmChange,statusDialog,actionError,success";
const auth={user:null};
const comp=evaluate(code+"\nexports.subject={"+expose+"};",{"vue":vue,"lucide-vue-next":{},"../api/account":adapter,"../api/userManagement":adapter,"../stores/auth":{useAuthStore:()=>auth}}).subject;
(async()=>{
if(arm==="X"){
 await comp.load();assert.equal(comp.profile.value.userId,targetId);
 comp.form.nickName="Edited";comp.form.email="edited@example.test";comp.form.phonenumber="13800138000";comp.form.sex="1";await comp.submit();
 assert.equal(comp.error.value,"");assert.equal(comp.profile.value.email,"edited@example.test");assert.equal(comp.profile.value.nickName,"Edited");
 const persisted=(await http.get("/system/user/profile")).data.data;
 assert.equal(persisted.email,"edited@example.test");assert.equal(persisted.phonenumber,"13800138000");assert.equal(auth.user.email,"edited@example.test");
}else{
 comp.statusDialog.value={showModal(){},close(){}};
 await comp.load();let u=comp.users.value.find(x=>x.userId===targetId);assert.equal(u.status,"0");
 comp.askChange(u);await comp.confirmChange();assert.equal(comp.actionError.value,"");u=comp.users.value.find(x=>x.userId===targetId);assert.equal(u.status,"1");
 comp.askChange(u);await comp.confirmChange();assert.equal(comp.actionError.value,"");assert.equal(comp.users.value.find(x=>x.userId===targetId).status,"0");
 const persisted=(await http.get("/lab/accounts/users")).data.data.find(x=>x.userId===targetId);assert.equal(persisted.status,"0");
}
console.log(JSON.stringify({arm,scenario:arm==="X"?"edited profile roundtrip":"disable-enable roundtrip",realAdapter:true,realHttp:true,database:"isolated H2",browser:false,result:"PASS"}));
})().catch(e=>{console.error(e.message);process.exitCode=1});
