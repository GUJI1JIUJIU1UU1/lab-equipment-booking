const fs=require("node:fs"), vm=require("node:vm"), assert=require("node:assert/strict"), path=require("node:path");
const arm=process.argv[2], root=path.resolve(__dirname,arm);
const ts=require(path.join(root,"frontend/node_modules/typescript"));
const vue={ref:value=>({value}),reactive:value=>value,computed:fn=>({get value(){return fn()}}),onMounted:()=>{}};
const api={}; const auth={user:null}; let checks=0;
const file=arm==="X"?"ProfileView.vue":"UserManagementView.vue";
const source=fs.readFileSync(path.join(root,"frontend/src/views",file),"utf8").match(/<script setup lang="ts">([\s\S]*?)<\/script>/)[1];
const expose=arm==="X"?"form,profile,loading,saving,error,success,load,submit":"users,loading,saving,loadError,actionError,success,selected,statusDialog,load,askChange,confirmChange";
const code=ts.transpileModule(source+"\nexports.subject={"+expose+"};",{compilerOptions:{module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2022}}).outputText;
const ctx={exports:{},require(name){if(name==="vue")return vue;if(name==="lucide-vue-next")return {};if(name.includes("stores/auth"))return {useAuthStore:()=>auth};if(name.includes("api/"))return api;throw new Error(name);}};
vm.runInNewContext(code,ctx);const s=ctx.exports.subject;
function user(id=1,status="0",role="user"){return {userId:id,userName:"alice",nickName:"Alice",email:"",phonenumber:"",sex:"2",status,role};}
function deferred(){let resolve,reject;const promise=new Promise((a,b)=>{resolve=a;reject=b});return {promise,resolve,reject};}
(async()=>{
if(arm==="X"){
api.getProfile=async()=>({data:user()}); await s.load(); assert.equal(s.profile.value.userId,1); assert.equal(auth.user.nickName,"Alice");checks++;
s.form.nickName=" "; let writes=0;api.updateProfile=async()=>{writes++};await s.submit();assert.equal(writes,0);assert.ok(s.error.value);checks++;
s.form.nickName="Changed";let d=deferred();api.updateProfile=()=>{writes++;return d.promise};let first=s.submit();await s.submit();assert.equal(writes,1);assert.equal(s.saving.value,true);d.resolve();await first;assert.equal(s.saving.value,false);assert.equal(s.success.value,"资料已保存");checks++;
api.updateProfile=async()=>{throw new Error("denied")};await s.submit();assert.match(s.error.value,/denied/);assert.equal(s.saving.value,false);checks++;
api.updateProfile=async()=>{};api.getProfile=async()=>{throw new Error("reload failed")};await s.submit();assert.match(s.error.value,/已保存/);assert.equal(s.success.value,"");checks++;
}else{
api.listManagedUsers=async()=>[user(),user(2,"0","admin")];await s.load();assert.equal(s.users.value.length,2);checks++;
let show=0,close=0;s.statusDialog.value={showModal(){show++},close(){close++}};
s.askChange(user(2,"0","admin"));assert.equal(show,0);assert.equal(s.selected.value,null);checks++;
s.askChange(s.users.value[0]);let d=deferred(),writes=0;api.setUserStatus=(id,status)=>{writes++;assert.equal(id,1);assert.equal(status,"1");return d.promise};let first=s.confirmChange();await s.confirmChange();assert.equal(writes,1);assert.equal(s.saving.value,true);d.resolve(user(1,"1"));await first;assert.equal(s.users.value[0].status,"1");assert.equal(s.selected.value,null);assert.equal(s.saving.value,false);checks++;
s.askChange(s.users.value[0]);api.setUserStatus=async()=>{throw new Error("denied")};await s.confirmChange();assert.match(s.actionError.value,/denied/);assert.equal(s.users.value[0].status,"1");assert.equal(s.saving.value,false);checks++;
api.listManagedUsers=async()=>{throw new Error("offline")};await s.load();assert.match(s.loadError.value,/offline/);assert.equal(s.loading.value,false);checks++;
}
console.log(JSON.stringify({arm,scope:"Component script state tests with mocked Vue refs and API; no browser or DOM validation",checks,failures:0}));
})().catch(e=>{console.error(e);process.exitCode=1});
