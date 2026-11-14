<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { RefreshCw, Search, UserCheck, UserX } from "lucide-vue-next";
import { getUsers, updateUserStatus } from "../api/account";
import type { User } from "../api/http";
const users = ref<User[]>([]),
  loading = ref(true),
  error = ref(""),
  query = ref(""),
  updating = ref<number | null>(null);
const filtered = computed(() =>
  users.value.filter(
    (u) =>
      !query.value ||
      u.userName.toLowerCase().includes(query.value.toLowerCase()) ||
      u.nickName.includes(query.value),
  ),
);
async function load() {
  loading.value = true;
  error.value = "";
  try {
    users.value = await getUsers();
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}
async function toggle(u: User) {
  if (u.role === "admin") return;
  updating.value = u.userId;
  try {
    await updateUserStatus(u.userId, u.status === "0" ? "1" : "0");
    u.status = u.status === "0" ? "1" : "0";
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    updating.value = null;
  }
}
onMounted(load);
</script>
<template>
  <div class="content-head">
    <div>
      <div class="eyebrow">ACCESS CONTROL</div>
      <h1>用户管理</h1>
      <p>查看普通用户状态并管理访问权限。</p>
    </div>
    <button class="secondary-button" @click="load">
      <RefreshCw :size="16" />刷新
    </button>
  </div>
  <div class="card table-card">
    <div class="table-toolbar">
      <div class="search-wrap">
        <Search :size="16" /><input
          v-model.trim="query"
          placeholder="搜索用户名或姓名"
        />
      </div>
      <span class="table-count">共 {{ filtered.length }} 位用户</span>
    </div>
    <p v-if="error" class="form-error table-message">{{ error }}</p>
    <div v-if="loading" class="loading-card">正在加载用户…</div>
    <div v-else-if="!filtered.length" class="empty-state">
      没有找到匹配的用户
    </div>
    <table v-else>
      <thead>
        <tr>
          <th>用户</th>
          <th>角色</th>
          <th>状态</th>
          <th class="align-right">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="u in filtered" :key="u.userId">
          <td>
            <div class="user-cell">
              <span class="small-avatar">{{ u.nickName.slice(0, 1) }}</span>
              <div>
                <strong>{{ u.nickName }}</strong
                ><small>@{{ u.userName }}</small>
              </div>
            </div>
          </td>
          <td>
            <span class="role-pill">{{
              u.role === "admin" ? "管理员" : "普通用户"
            }}</span>
          </td>
          <td>
            <span
              :class="['status-pill', u.status === '0' ? 'active' : 'inactive']"
              ><span></span>{{ u.status === "0" ? "正常" : "已停用" }}</span
            >
          </td>
          <td class="align-right">
            <button
              v-if="u.role !== 'admin'"
              class="table-action"
              :disabled="updating === u.userId"
              @click="toggle(u)"
            >
              <UserX v-if="u.status === '0'" :size="15" />
              <UserCheck v-else :size="15" />
              {{ u.status === "0" ? "停用" : "启用" }}</button
            ><span v-else class="protected-label">受保护</span>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
