<script setup lang="ts">
import { computed, onMounted, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { listMyReservations, type Reservation } from "../api/reservation";
import { getUsage, startUsage, finishUsage, type UsageDetail } from "../api/usage";

const route = useRoute();
const router = useRouter();
const reservations = ref<Reservation[]>([]);
const selected = ref("");
const usage = ref<UsageDetail | null>(null);
const state = ref<"idle" | "loading" | "ready" | "error">("idle");
const listError = ref("");
const listLoading = ref(true);
const queryError = ref("");
const actionError = ref("");
const busy = ref(false);
const notes = ref("");
let sequence = 0;
const notesLength = computed(() => Array.from(notes.value).length);
const displayTime = (value: string) => new Date(value).toLocaleString("zh-CN", { timeZone: "Asia/Shanghai", hour12: false });
async function refresh() {
  const id = Number(selected.value);
  const request = ++sequence;
  usage.value = null;
  queryError.value = "";
  if (!Number.isSafeInteger(id) || id <= 0) { state.value = "idle"; return; }
  state.value = "loading";
  try {
    const result = await getUsage(id);
    if (request !== sequence) return;
    usage.value = result;
    if (result?.status === "COMPLETED") notes.value = result.notes;
    state.value = "ready";
  } catch (error) {
    if (request !== sequence) return;
    state.value = "error";
    queryError.value = (error as Error).message;
  }
}
async function loadOptions() {
  listLoading.value = true;
  listError.value = "";
  try { reservations.value = (await listMyReservations()).filter(row => row.status === "APPROVED"); }
  catch (error) { listError.value = (error as Error).message; }
  finally { listLoading.value = false; }
}
watch(selected, () => {
  ++sequence;
  usage.value = null;
  state.value = selected.value ? "loading" : "idle";
  notes.value = "";
  queryError.value = "";
  actionError.value = "";
}, { flush: "sync" });
async function choose() {
  const selection = sequence;
  await router.replace({ query: { ...route.query, reservationId: selected.value || undefined } });
  if (selection === sequence) await refresh();
}
async function act() {
  if (busy.value || state.value !== "ready" || !selected.value || notesLength.value > 1000) return;
  if (usage.value?.status === "COMPLETED") return;
  const actedOn = selected.value;
  const request = ++sequence;
  busy.value = true;
  actionError.value = "";
  try {
    const result = usage.value ? await finishUsage(usage.value.usageId, notes.value) : await startUsage(Number(actedOn));
    if (selected.value !== actedOn) return;
    if (request !== sequence) { await refresh(); return; }
    ++sequence;
    usage.value = result;
    state.value = "ready";
    if (usage.value.status === "COMPLETED") notes.value = usage.value.notes;
  } catch (error) {
    if (selected.value !== actedOn) return;
    if (request !== sequence) { await refresh(); return; }
    actionError.value = `操作未确认：${(error as Error).message}。已重新查询服务器状态，请核对后再操作。`;
    await refresh();
  } finally { busy.value = false; }
}
watch(() => route.query.reservationId, value => {
  const next = typeof value === "string" && /^[1-9]\d*$/.test(value) ? value : "";
  if (next !== selected.value) { selected.value = next; notes.value = ""; actionError.value = ""; void refresh(); }
}, { flush: "sync" });
onMounted(async () => {
  const value = route.query.reservationId;
  selected.value = typeof value === "string" && /^[1-9]\d*$/.test(value) ? value : "";
  await Promise.all([loadOptions(), refresh()]);
});
</script>

<template>
  <section class="usage-page">
    <div class="content-head">
      <div>
        <p class="eyebrow">USAGE REGISTRATION</p>
        <h1>使用登记</h1>
        <p>选择本人已批准预约，登记实际开始和结束。时间按上海时区显示。</p>
      </div>
    </div>
    <div class="card usage-card">
      <p class="usage-hint">首次开始须在预约时间内且设备非维护，最终由服务器判断。</p>
      <p v-if="listLoading" class="loading-card" role="status">正在加载预约…</p>
      <p v-else-if="!listError && reservations.length === 0" class="empty-state">暂无已批准预约可供登记。</p>
      <div v-if="listError" class="form-error" role="alert">
        预约加载失败：{{ listError }}
        <button class="secondary-button" @click="loadOptions">重试预约加载</button>
      </div>
      <label class="field-label" for="usage-reservation">选择预约</label>
      <select id="usage-reservation" v-model="selected" class="select-input" :disabled="busy" @change="choose">
        <option value="">请选择预约</option>
        <option v-if="selected && !reservations.some(row => String(row.reservationId) === selected)" :value="selected">预约 #{{ selected }}</option>
        <option v-for="row in reservations" :key="row.reservationId" :value="String(row.reservationId)">
          #{{ row.reservationId }} {{ row.equipmentName }} · {{ displayTime(row.slotStart) }} — {{ displayTime(row.slotEnd) }}
        </option>
      </select>
      <div class="usage-actions">
        <button class="secondary-button" :disabled="!selected || busy || state === 'loading'" @click="refresh">刷新使用状态</button>
      </div>
      <p v-if="state === 'loading'" class="loading-card" role="status">正在查询使用状态…</p>
      <p v-if="state === 'error'" class="form-error" role="alert">使用状态查询失败：{{ queryError }}。请重试，当前状态未知。</p>
      <p v-if="actionError" class="form-error" role="alert">{{ actionError }}</p>
      <div v-if="state === 'ready'" class="usage-detail" aria-live="polite">
        <p v-if="!usage" class="usage-hint">尚未开始使用</p>
        <template v-else>
          <p :class="usage.status === 'COMPLETED' ? 'form-success' : 'usage-status'">状态：{{ usage.status === 'IN_USE' ? '使用中' : '已完成' }}</p>
          <p>实际开始：<time :datetime="usage.actualStart">{{ displayTime(usage.actualStart) }}</time></p>
          <p v-if="usage.actualEnd">实际结束：<time :datetime="usage.actualEnd">{{ displayTime(usage.actualEnd) }}</time></p>
          <p v-if="usage.durationSeconds !== null">使用时长：{{ usage.durationSeconds }} 秒</p>
        </template>
        <template v-if="usage">
          <label class="field-label" for="usage-notes">备注（可选）</label>
          <textarea id="usage-notes" v-model="notes" :disabled="busy || usage.status === 'COMPLETED'"
            aria-describedby="usage-notes-count" :aria-invalid="notesLength > 1000" />
          <p id="usage-notes-count" :class="notesLength > 1000 ? 'form-error' : 'usage-hint'" aria-live="polite">
            {{ notesLength }} / 1000 字符<span v-if="notesLength > 1000">，请缩短备注后再提交。</span>
          </p>
        </template>
        <div v-if="usage?.status !== 'COMPLETED'" class="form-actions">
          <button class="primary-button" :disabled="busy || notesLength > 1000" @click="act">{{ busy ? '提交中…' : usage ? '结束使用' : '开始使用' }}</button>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.usage-page { max-width: 900px; }
.usage-card { padding: 24px; }
.usage-hint { color: #71857e; font-size: 13px; line-height: 1.7; }
.usage-actions { display: flex; justify-content: flex-end; margin-top: 12px; }
.usage-detail { margin-top: 20px; padding-top: 16px; border-top: 1px solid #e7eeea; }
.usage-detail p { overflow-wrap: anywhere; }
.usage-status { color: #36534d; font-weight: 600; }
.usage-detail .field-label { margin-top: 20px; }
.usage-page textarea { box-sizing: border-box; width: 100%; min-height: 100px; padding: 10px 11px; border: 1px solid #dce5e1; border-radius: 7px; color: #36534d; background: #fff; font: inherit; resize: vertical; }
.usage-page textarea:focus, .usage-page select:focus { outline: 2px solid #79ae8f; outline-offset: 2px; }
.usage-page button:disabled { cursor: not-allowed; opacity: .6; }
@media (max-width: 600px) { .usage-card { padding: 16px; } }
</style>
