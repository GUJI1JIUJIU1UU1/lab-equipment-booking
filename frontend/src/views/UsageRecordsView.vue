<script setup lang="ts">
import { nextTick, onMounted, onBeforeUnmount, reactive, ref } from "vue";
import { useAuthStore } from "../stores/auth";
import { searchUsage, type UsageQuery, type UsageRecord } from "../api/usageQuery";

const auth = useAuthStore();
const form = reactive({ equipmentId: "", userId: "", status: "", dateFrom: "", dateTo: "" });
const rows = ref<UsageRecord[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(20);
const sizeControl = ref<HTMLSelectElement | null>(null);
const queryControl = ref<HTMLButtonElement | null>(null);
const retryControl = ref<HTMLButtonElement | null>(null);
let stopRetryTracking = () => {};
const loading = ref(false);
const error = ref("");
let sequence = 0;
let applied: Omit<UsageQuery, "pageNum" | "pageSize"> = {};
const dateFormat = new Intl.DateTimeFormat("zh-CN", { timeZone: "Asia/Shanghai", year: "numeric", month: "2-digit", day: "2-digit", hour: "2-digit", minute: "2-digit", second: "2-digit", hourCycle: "h23" });
const displayTime = (value: string) => dateFormat.format(new Date(value));
async function load() {
  const request = ++sequence;
  loading.value = true; error.value = "";
  try {
    const result = await searchUsage({ ...applied, pageNum: pageNum.value, pageSize: pageSize.value });
    if (request !== sequence) return;
    rows.value = result.rows; total.value = result.total;
  } catch (e) {
    if (request === sequence) error.value = (e as Error).message || "使用记录加载失败";
  } finally { if (request === sequence) loading.value = false; }
}
function apply() {
  applied = {};
  for (const key of ["equipmentId", "status", "dateFrom", "dateTo"] as const)
    if (form[key]) applied[key] = form[key];
  if (auth.isAdmin && form.userId) applied.userId = form.userId;
  pageNum.value = 1; void load();
}
function reset() {
  Object.assign(form, { equipmentId: "", userId: "", status: "", dateFrom: "", dateTo: "" });
  apply();
}
function go(page: number) { if (loading.value) return; pageNum.value = page; void load(); }
async function retry() {
  stopRetryTracking();
  const origin = retryControl.value;
  const restoreFocus = origin !== null && document.activeElement === origin;
  let focusMoved = false;
  // Remember an intervening focus move even if the user later blurs back to body.
  const trackFocus = (event: FocusEvent) => {
    if (event.target !== origin && event.target !== document.body) focusMoved = true;
  };
  document.addEventListener("focusin", trackFocus);
  const cleanup = () => document.removeEventListener("focusin", trackFocus);
  stopRetryTracking = cleanup;
  const request = sequence + 1;
  try {
    await load();
    await nextTick();
    if (request === sequence && restoreFocus && !focusMoved)
      (error.value ? retryControl.value : queryControl.value)?.focus();
  } finally { cleanup(); }
}
async function resize() {
  const restoreFocus = document.activeElement === sizeControl.value;
  pageNum.value = 1;
  await load();
  await nextTick();
  if (restoreFocus && !loading.value && !error.value && document.activeElement === document.body)
    sizeControl.value?.focus();
}
onMounted(load);
onBeforeUnmount(() => { sequence++; stopRetryTracking(); });
</script>

<template>
  <div class="content-head"><div><p class="eyebrow">USAGE RECORDS</p><h1>使用记录</h1><p>查看使用记录；日期按预约开始的上海日期筛选，默认不限日期。</p></div></div>
  <section class="panel">
    <form class="usage-filters" @submit.prevent="apply">
      <label>设备 ID<input v-model="form.equipmentId" name="equipmentId" inputmode="numeric" /></label>
      <label v-if="auth.isAdmin">用户 ID<input v-model="form.userId" name="userId" inputmode="numeric" /></label>
      <label>使用状态<select v-model="form.status" name="status"><option value="">全部</option><option value="IN_USE">使用中</option><option value="COMPLETED">已完成</option></select></label>
      <label>开始日期<input v-model="form.dateFrom" name="dateFrom" type="date" /></label>
      <label>结束日期<input v-model="form.dateTo" name="dateTo" type="date" /></label>
      <button ref="queryControl" class="primary-button" type="submit">查询</button><button class="secondary-button" type="button" @click="reset">重置</button>
    </form>
    <p class="muted">日期需成对填写，包含首尾，最多 31 天。时间显示为上海时间。</p>
    <p v-if="loading" role="status">正在加载使用记录…</p>
    <div v-else-if="error" role="alert" class="form-error">使用记录加载失败：{{ error }} <button ref="retryControl" class="secondary-button" @click="retry">重试</button></div>
    <template v-else>
      <p v-if="rows.length === 0" role="status">暂无使用记录</p>
      <div v-else class="table-wrap"><table><thead><tr><th>记录 ID</th><th>设备</th><th>使用人</th><th>实际开始</th><th>实际结束</th><th>时长（秒）</th><th>状态</th></tr></thead>
        <tbody><tr v-for="row in rows" :key="row.usageId"><td>{{ row.usageId }}</td><td>{{ row.equipmentName }}</td><td>{{ row.applicantName }}</td><td><time :datetime="row.actualStart">{{ displayTime(row.actualStart) }}</time></td><td><time v-if="row.actualEnd" :datetime="row.actualEnd">{{ displayTime(row.actualEnd) }}</time><span v-else>—</span></td><td>{{ row.durationSeconds ?? '—' }}</td><td>{{ row.status === 'IN_USE' ? '使用中' : '已完成' }}</td></tr></tbody>
      </table></div>
    </template>
    <div v-show="!error" class="usage-pages"><span v-show="!loading">共 {{ total }} 条 · 第 {{ pageNum }} 页</span><label>每页<select ref="sizeControl" v-model.number="pageSize" name="pageSize" :disabled="loading" @change="resize"><option :value="20">20</option><option :value="50">50</option><option :value="100">100</option></select></label><button class="secondary-button" :disabled="!loading && pageNum <= 1" :aria-disabled="loading" @click="go(pageNum - 1)">上一页</button><button class="secondary-button" :disabled="!loading && pageNum * pageSize >= total" :aria-disabled="loading" @click="go(pageNum + 1)">下一页</button></div>
  </section>
</template>

<style scoped>
.usage-filters, .usage-pages { display: flex; flex-wrap: wrap; gap: 16px; align-items: end; padding: 20px; }
.usage-filters label, .usage-pages label { display: grid; gap: 8px; }
.muted { padding: 0 20px; color: #64748b; }
.table-wrap { overflow-x: auto; max-width: 100%; }
.table-wrap table { min-width: 880px; }
.usage-pages button[aria-disabled="true"] { opacity: 0.5; cursor: not-allowed; }
</style>
