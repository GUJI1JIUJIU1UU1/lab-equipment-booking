<script setup lang="ts">
import { ref } from "vue";
import { useAuthStore } from "../stores/auth";
const auth = useAuthStore();
const busy = ref(false);
const error = ref("");
async function refresh() {
  busy.value = true;
  error.value = "";
  try { await auth.loadInfo(); }
  catch (e) { error.value = (e as Error).message; }
  finally { busy.value = false; }
}
</script>
<template>
  <div class="content-head"><div><div class="eyebrow">我的账户</div><h1>个人资料</h1><p>当前登录账号的信息。</p></div><button class="secondary-button" :disabled="busy" @click="refresh">刷新资料</button></div>
  <section class="card profile-card" aria-label="个人资料">
    <div class="profile-identity"><span class="large-avatar" aria-hidden="true">{{ auth.user?.nickName?.slice(0, 1) }}</span><div><h3>{{ auth.user?.nickName }}</h3><p>{{ auth.user?.userName }} <span class="role-pill">{{ auth.isAdmin ? "管理员" : "普通用户" }}</span></p></div></div>
    <div class="section-divider"></div>
    <p>账号 ID：{{ auth.user?.userId }}</p><p>账号状态：{{ auth.user?.status === "0" ? "已启用" : "已停用" }}</p>
    <p v-if="error" class="form-error" role="alert">{{ error }}</p>
  </section>
</template>
