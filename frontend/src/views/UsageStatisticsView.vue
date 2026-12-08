<script setup lang="ts">
import { onMounted, ref } from "vue";
import { getSummary, getRange, type Summary, type RangeStatistics } from "../api/statistics";

const dateFrom = ref("");
const dateTo = ref("");
const summary = ref<Summary | null>(null);
const range = ref<RangeStatistics | null>(null);
const loading = ref(false);
const error = ref("");
const scope = ref("全部日期");
function duration(seconds: number) {
  return `${Math.floor(seconds / 3600)} 小时 ${Math.floor(seconds % 3600 / 60)} 分 ${seconds % 60} 秒`;
}
async function load(all: boolean) {
  if (loading.value) return;
  error.value = "";
  if (!all && (!dateFrom.value || !dateTo.value || dateFrom.value > dateTo.value)) {
    error.value = "请选择有效的起止日期，开始日期不能晚于结束日期";
    return;
  }
  if (!all && (Date.parse(dateTo.value + "T00:00:00+08:00") -
      Date.parse(dateFrom.value + "T00:00:00+08:00")) / 86400000 >= 31) {
    error.value = "日期范围包含首尾，最多31天";
    return;
  }
  loading.value = true;
  summary.value = null;
  range.value = null;
  try {
    if (all) {
      dateFrom.value = ""; dateTo.value = "";
      scope.value = "全部日期";
      summary.value = await getSummary();
    } else {
      const result = await getRange(dateFrom.value, dateTo.value);
      range.value = result; summary.value = result.totals;
      scope.value = `${result.dateFrom} 至 ${result.dateTo}（北京时间）`;
    }
  } catch (e) {
    error.value = (e as Error).message || "统计加载失败";
  } finally {
    loading.value = false;
  }
}
onMounted(() => load(true));
</script>

<template>
  <div class="statistics-page">
    <div class="content-head"><div><p class="eyebrow">USAGE STATISTICS</p><h1>使用统计</h1>
      <p>按预约开始日期统计，北京时间包含起止整日，最多31天。已完成使用计入完整实际时长，跨午夜不拆分。</p>
    </div></div>
    <form class="card statistics-filter" @submit.prevent="load(false)">
      <label>开始日期<input v-model="dateFrom" type="date" aria-label="开始日期" required :disabled="loading" /></label>
      <label>结束日期<input v-model="dateTo" type="date" aria-label="结束日期" required :disabled="loading" /></label>
      <button class="primary-button" :disabled="loading" type="submit">查询日期统计</button>
      <button class="secondary-button" :disabled="loading" type="button" @click="load(true)">查看全部汇总</button>
    </form>
    <p v-if="error" class="form-error" role="alert">{{ error }}</p>
    <p v-if="loading" role="status">正在加载统计…</p>
    <template v-else-if="summary">
      <h2>{{ scope }}</h2>
      <dl class="statistics-metrics">
        <div class="card"><dt>预约总数</dt><dd>{{ summary.reservationCount }}</dd></div>
        <div class="card"><dt>当前已批准预约数</dt><dd>{{ summary.approvedCount }}</dd></div>
        <div class="card"><dt>已完成使用次数</dt><dd>{{ summary.completedUsageCount }}</dd></div>
        <div class="card"><dt>累计实际时长</dt><dd>{{ duration(summary.totalUsageSeconds) }}</dd></div>
      </dl>
      <p>已批准按当前预约状态计数，可与已完成使用重叠；未完成使用不计时长。</p>
      <template v-if="range">
        <h2>设备统计</h2>
        <p v-if="!range.equipment.length" class="empty-state">所选日期内暂无预约</p>
        <div v-else class="card equipment-table"><table aria-label="设备统计">
          <thead><tr><th>设备</th><th>预约总数</th><th>当前已批准</th><th>已完成使用</th><th>实际时长</th></tr></thead>
          <tbody><tr v-for="item in range.equipment" :key="item.equipmentId">
            <td>{{ item.equipmentName }}（#{{ item.equipmentId }}）</td><td>{{ item.reservationCount }}</td>
            <td>{{ item.approvedCount }}</td><td>{{ item.completedUsageCount }}</td><td>{{ duration(item.totalUsageSeconds) }}</td>
          </tr></tbody>
        </table></div>
        <h2>设备使用时长排名</h2>
        <p>按实际时长降序；相同时按设备编号升序排列，包含零时长设备。</p>
        <p v-if="!range.ranking.length" class="empty-state">暂无设备排名</p>
        <div v-else class="card equipment-table"><table aria-label="设备使用时长排名">
          <thead><tr><th>序号</th><th>设备</th><th>实际时长</th></tr></thead>
          <tbody><tr v-for="(item, index) in range.ranking" :key="item.equipmentId">
            <td>{{ index + 1 }}</td><td>{{ item.equipmentName }}（#{{ item.equipmentId }}）</td><td>{{ duration(item.totalUsageSeconds) }}</td>
          </tr></tbody>
        </table></div>
      </template>
    </template>
  </div>
</template>

<style scoped>
.statistics-filter { display: flex; flex-wrap: wrap; align-items: end; gap: 16px; padding: 20px; }
.statistics-filter label { display: grid; gap: 8px; }
.statistics-filter input { padding: 10px; border: 1px solid #cbd5e1; border-radius: 6px; }
.statistics-metrics { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 16px; }
.statistics-metrics div { padding: 20px; }
.statistics-metrics dd { margin: 12px 0 0; font-size: 22px; font-weight: 600; }
.statistics-page h2 { margin-top: 24px; }
</style>

