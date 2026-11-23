<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useAuthStore } from "../stores/auth";
import {
  cancelReservation,
  errorStatus,
  getReservation,
  listMyReservations,
  reservationStatuses,
  reservationStatusLabels,
  type Reservation,
  type ReservationStatus,
} from "../api/reservation";
import { shanghaiSlotLabel } from "../equipment/time";

type StatusFilter = "ALL" | ReservationStatus;

const auth = useAuthStore();
const rows = ref<Reservation[]>([]);
const filter = ref<StatusFilter>("ALL");
const loading = ref(false);
const error = ref("");
const notice = ref("");
const detail = ref<Reservation>();
const detailLoading = ref(false);
const pendingCancel = ref<Reservation>();
const cancelling = ref(false);
const now = ref(Date.now());

const filters: { value: StatusFilter; label: string }[] = [
  { value: "ALL", label: "全部" },
  ...reservationStatuses.map((value) => ({
    value,
    label: reservationStatusLabels[value],
  })),
];

const visibleRows = computed(() =>
  filter.value === "ALL"
    ? rows.value
    : rows.value.filter((item) => item.status === filter.value),
);

function canCancel(item: Reservation) {
  if (auth.isAdmin) return false;
  if (item.status !== "PENDING" && item.status !== "APPROVED") return false;
  return new Date(item.slotStart).getTime() > now.value;
}

async function loadRows() {
  loading.value = true;
  error.value = "";
  try {
    rows.value = await listMyReservations();
    now.value = Date.now();
  } catch (e) {
    error.value = (e as Error).message || "预约列表加载失败";
  } finally {
    loading.value = false;
  }
}

async function loadDetail(reservationId: number) {
  detailLoading.value = true;
  try {
    detail.value = await getReservation(reservationId);
  } catch (e) {
    error.value = (e as Error).message || "预约详情加载失败";
  } finally {
    detailLoading.value = false;
  }
}

function openDetail(item: Reservation) {
  notice.value = "";
  detail.value = item;
  void loadDetail(item.reservationId);
}

function requestCancel(item: Reservation) {
  if (cancelling.value || !canCancel(item)) return;
  notice.value = "";
  pendingCancel.value = item;
}

function dismissCancel() {
  if (!cancelling.value) pendingCancel.value = undefined;
}

async function refreshAfterChange(reservationId: number) {
  await loadRows();
  if (detail.value?.reservationId === reservationId) {
    await loadDetail(reservationId);
  }
}

async function confirmCancel() {
  if (cancelling.value || !pendingCancel.value) return;
  const target = pendingCancel.value;
  cancelling.value = true;
  error.value = "";
  notice.value = "";
  try {
    await cancelReservation(target.reservationId);
    pendingCancel.value = undefined;
    notice.value = "预约已取消";
    await refreshAfterChange(target.reservationId);
  } catch (e) {
    const status = errorStatus(e);
    if (status === 409) {
      pendingCancel.value = undefined;
      await refreshAfterChange(target.reservationId);
      error.value = "预约状态已变化，已刷新最新状态";
    } else if (status === 403) {
      error.value = "当前账号无权取消该预约";
    } else if (status === 404) {
      error.value = "预约不存在或已被删除";
    } else {
      error.value = (e as Error).message || "网络异常，请稍后重试";
    }
  } finally {
    cancelling.value = false;
  }
}

onMounted(loadRows);
</script>

<template>
  <div class="content-head">
    <div>
      <p class="eyebrow">RESERVATIONS</p>
      <h1>我的预约</h1>
      <p>查看预约进度，取消尚未开始的预约。</p>
    </div>
    <button class="secondary-button" :disabled="loading" @click="loadRows">
      {{ loading ? "刷新中" : "刷新列表" }}
    </button>
  </div>

  <p v-if="error" class="form-error" role="alert">{{ error }}</p>
  <p v-if="notice" class="form-success" role="status">{{ notice }}</p>

  <section class="card table-card">
    <div class="table-toolbar">
      <label class="reservation-filter">
        状态筛选
        <select v-model="filter" aria-label="预约状态筛选">
          <option
            v-for="option in filters"
            :key="option.value"
            :value="option.value"
          >
            {{ option.label }}
          </option>
        </select>
      </label>
      <span class="table-count">共 {{ visibleRows.length }} 条</span>
    </div>

    <div v-if="loading" class="loading-card" role="status">
      正在加载预约…
    </div>
    <div v-else-if="!visibleRows.length" class="empty-state">
      {{ filter === "ALL" ? "暂无预约记录" : "没有符合条件的预约" }}
    </div>
    <div v-else class="equipment-table">
      <table>
        <thead>
          <tr>
            <th>设备名称</th>
            <th>预约时间</th>
            <th>用途</th>
            <th>状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in visibleRows" :key="item.reservationId">
            <td>{{ item.equipmentName }}</td>
            <td>{{ shanghaiSlotLabel(item.slotStart, item.slotEnd) }}</td>
            <td>{{ item.purpose }}</td>
            <td>
              <span class="reservation-status" :class="item.status">
                {{ reservationStatusLabels[item.status] }}
              </span>
            </td>
            <td class="reservation-actions">
              <button class="table-action" @click="openDetail(item)">
                查看详情
              </button>
              <button
                v-if="canCancel(item)"
                class="table-action danger"
                :disabled="cancelling"
                @click="requestCancel(item)"
              >
                取消预约
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>

  <section
    v-if="detail || detailLoading"
    class="card reservation-detail"
    aria-live="polite"
  >
    <div class="reservation-detail-head">
      <h2>预约详情</h2>
      <button class="secondary-button" @click="detail = undefined">
        关闭详情
      </button>
    </div>
    <p v-if="detailLoading && !detail" class="loading-card" role="status">
      正在加载详情…
    </p>
    <template v-else-if="detail">
      <dl>
        <dt>设备名称</dt>
        <dd>{{ detail.equipmentName }}</dd>
        <dt>预约时间</dt>
        <dd>{{ shanghaiSlotLabel(detail.slotStart, detail.slotEnd) }}</dd>
        <dt>用途</dt>
        <dd>{{ detail.purpose }}</dd>
        <dt>状态</dt>
        <dd>
          <span class="reservation-status" :class="detail.status">
            {{ reservationStatusLabels[detail.status] }}
          </span>
        </dd>
        <dt>申请人</dt>
        <dd>{{ detail.applicantName }}</dd>
        <template v-if="detail.status === 'REJECTED' && detail.reviewReason">
          <dt>驳回原因</dt>
          <dd>{{ detail.reviewReason }}</dd>
        </template>
      </dl>
      <div v-if="canCancel(detail)" class="reservation-detail-actions">
        <button
          class="secondary-button danger-button"
          :disabled="cancelling"
          @click="requestCancel(detail)"
        >
          取消预约
        </button>
      </div>
    </template>
  </section>

  <div v-if="pendingCancel" class="modal-backdrop">
    <div
      class="modal-card"
      role="dialog"
      aria-modal="true"
      aria-labelledby="cancel-dialog-title"
    >
      <h2 id="cancel-dialog-title">确认取消预约</h2>
      <dl>
        <dt>设备</dt>
        <dd>{{ pendingCancel.equipmentName }}</dd>
        <dt>预约时间</dt>
        <dd>
          {{ shanghaiSlotLabel(pendingCancel.slotStart, pendingCancel.slotEnd) }}
        </dd>
        <dt>用途</dt>
        <dd>{{ pendingCancel.purpose }}</dd>
      </dl>
      <p class="modal-hint">取消后该时段将重新开放预约，此操作不可撤销。</p>
      <div class="modal-actions">
        <button
          class="secondary-button"
          :disabled="cancelling"
          @click="dismissCancel"
        >
          返回
        </button>
        <button
          class="primary-button"
          :disabled="cancelling"
          @click="confirmCancel"
        >
          {{ cancelling ? "取消中…" : "确认取消" }}
        </button>
      </div>
    </div>
  </div>
</template>
