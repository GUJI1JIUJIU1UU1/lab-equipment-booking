<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useAuthStore } from "../stores/auth";
import { listEquipment, type Equipment } from "../api/equipment";
const auth = useAuthStore();
const q = ref(""); const status = ref(""); const rows = ref<Equipment[]>([]);
const busy = ref(false); const error = ref("");
let request = 0;
async function load() {
  const current = ++request; busy.value = true; error.value = "";
  try { const result = await listEquipment(q.value, status.value); if (current === request) rows.value = result; }
  catch (e) { if (current === request) { rows.value = []; error.value = (e as Error).message; } }
  finally { if (current === request) busy.value = false; }
}
onMounted(load);
</script>
<template>
  <div class="content-head"><div><p class="eyebrow">设备目录</p><h1>实验室设备</h1><p>查询设备资料与未来七天的可用时段</p></div>
    <RouterLink v-if="auth.isAdmin" class="primary-button" to="/equipment/new">新增设备</RouterLink></div>
  <section class="table-card card">
    <form class="equipment-filters" @submit.prevent="load">
      <label>设备名称<input v-model="q" maxlength="100" placeholder="输入名称搜索" /></label>
      <label>设备状态<select v-model="status"><option value="">全部状态</option><option value="AVAILABLE">可用</option><option value="MAINTENANCE">维护中</option></select></label>
      <button class="primary-button" :disabled="busy">查询</button>
    </form>
    <p v-if="error" class="form-error table-message" role="alert">{{ error }}</p>
    <div v-else-if="busy" class="loading-card" role="status">正在加载设备…</div>
    <div v-else-if="!rows.length" class="empty-state">没有符合条件的设备</div>
    <div v-else class="equipment-table"><table><thead><tr><th>编号</th><th>名称</th><th>位置</th><th>状态</th><th>操作</th></tr></thead>
      <tbody><tr v-for="item in rows" :key="item.equipmentId"><td>{{ item.code }}</td><td>{{ item.name }}</td><td>{{ item.location }}</td><td>{{ item.status === 'AVAILABLE' ? '可用' : '维护中' }}</td><td><RouterLink :to="`/equipment/${item.equipmentId}`">详情与时段</RouterLink></td></tr></tbody></table></div>
  </section>
</template>
