<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { RefreshCw, Search, ShieldCheck } from "lucide-vue-next";
import { listManagedUsers, setUserStatus, type ManagedUser } from "../api/userManagement";

const users = ref<ManagedUser[]>([]);
const query = ref("");
const loading = ref(false);
const loadError = ref("");
const actionError = ref("");
const success = ref("");
const saving = ref(false);
const selected = ref<ManagedUser | null>(null);
const statusDialog = ref<HTMLDialogElement>();
const filteredUsers = computed(() => {
  const text = query.value.trim().toLocaleLowerCase();
  return users.value.filter((u) => `${u.userName} ${u.nickName}`.toLocaleLowerCase().includes(text));
});
const action = computed(() => selected.value?.status === "0" ? "停用" : "启用");

async function load() {
  if (loading.value || saving.value) return;
  loading.value = true;
  loadError.value = "";
  success.value = "";
  try {
    users.value = await listManagedUsers();
  } catch (error) {
    loadError.value = (error as Error).message;
  } finally {
    loading.value = false;
  }
}

function askChange(user: ManagedUser) {
  if (user.role !== "user" || saving.value) return;
  selected.value = user;
  actionError.value = "";
  success.value = "";
  statusDialog.value?.showModal();
}

function cancel(event?: Event) {
  if (saving.value) {
    event?.preventDefault();
    return;
  }
  statusDialog.value?.close();
  selected.value = null;
}

async function confirmChange() {
  const user = selected.value;
  if (!user || saving.value) return;
  const status = user.status === "0" ? "1" : "0";
  saving.value = true;
  actionError.value = "";
  try {
    const updated = await setUserStatus(user.userId, status);
    users.value = users.value.map((item) => item.userId === updated.userId ? updated : item);
    success.value = `账号 ${updated.userName} 已${status === "0" ? "启用，可重新登录" : "停用，已有登录已失效"}`;
    statusDialog.value?.close();
    selected.value = null;
  } catch (error) {
    actionError.value = (error as Error).message;
  } finally {
    saving.value = false;
  }
}

onMounted(load);
</script>

<template>
  <div class="content-head">
    <div>
      <div class="eyebrow">账户与权限</div>
      <h1>用户管理</h1>
      <p>查看平台账号，启用或停用普通用户。</p>
    </div>
    <button class="secondary-button" :disabled="loading || saving" @click="load">
      <RefreshCw :size="15" />刷新列表
    </button>
  </div>
  <p class="management-note"><ShieldCheck :size="16" />管理员账号受保护。停用保留账号和历史记录，并使已有登录失效。</p>
  <p v-if="success" class="form-success" role="status">{{ success }}</p>
  <section class="card table-card" aria-label="账号列表" :aria-busy="loading">
    <div class="table-toolbar">
      <label class="search-wrap">
        <Search :size="16" /><input v-model="query" aria-label="搜索用户名或昵称" placeholder="搜索用户名或昵称" type="search" />
      </label>
      <span class="table-count">共 {{ users.length }} 个账号</span>
    </div>
    <div v-if="loading" class="loading-card" role="status">正在加载账号…</div>
    <div v-else-if="loadError" class="empty-state">
      <p class="form-error" role="alert">加载失败：{{ loadError }}</p>
      <button class="secondary-button" @click="load">重试</button>
    </div>
    <div v-else-if="filteredUsers.length === 0" class="empty-state" role="status">
      {{ users.length ? "没有匹配的账号，请调整搜索条件。" : "暂无账号。" }}
    </div>
    <div v-else class="table-scroll">
      <table>
        <caption class="sr-only">用户账号、角色和状态</caption>
        <thead><tr><th scope="col">账号</th><th scope="col">昵称</th><th scope="col">角色</th><th scope="col">状态</th><th scope="col" class="align-right">操作</th></tr></thead>
        <tbody>
          <tr v-for="user in filteredUsers" :key="user.userId" :data-user-id="user.userId">
            <td><div class="user-cell"><span class="small-avatar" aria-hidden="true">{{ user.nickName.slice(0, 1) }}</span><div><strong>{{ user.userName }}</strong><small>ID {{ user.userId }}</small></div></div></td>
            <td>{{ user.nickName }}</td>
            <td>{{ user.role === "admin" ? "管理员" : "普通用户" }}</td>
            <td><span class="status-pill" :class="{ inactive: user.status === '1' }"><span aria-hidden="true"></span>{{ user.status === "0" ? "已启用" : "已停用" }}</span></td>
            <td class="align-right">
              <span v-if="user.role === 'admin'" class="protected-label">受保护</span>
              <button v-else class="table-action" :disabled="saving" :aria-label="`${user.status === '0' ? '停用' : '启用'} ${user.userName}`" @click="askChange(user)">{{ user.status === "0" ? "停用" : "启用" }}</button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
  <dialog ref="statusDialog" class="status-dialog" aria-labelledby="status-dialog-title" aria-describedby="status-dialog-description" @cancel="cancel">
    <h2 id="status-dialog-title">确认{{ action }}账号</h2>
    <p id="status-dialog-description">{{ action }} {{ selected?.userName }}？{{ selected?.status === "0" ? "该用户的所有已有登录将失效，无法继续访问平台。账号和历史记录会保留。" : "该用户可重新登录。之前失效的登录不会恢复。" }}</p>
    <p v-if="actionError" class="form-error" role="alert">操作失败：{{ actionError }}</p>
    <div class="dialog-actions"><button class="secondary-button" :disabled="saving" autofocus @click="cancel()">取消</button><button class="primary-button" :disabled="saving" @click="confirmChange">{{ saving ? "正在保存…" : `确认${action}` }}</button></div>
  </dialog>
</template>
