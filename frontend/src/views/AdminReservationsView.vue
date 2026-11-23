<script setup lang="ts">
import { onMounted, ref } from "vue";
import { listPendingReservations, type Reservation } from "../api/reservation";
import { shanghaiSlotLabel } from "../equipment/time";
import ReservationReviewDialogs from "../reservation/ReservationReviewDialogs.vue";
import { useReservationReview } from "../reservation/useReservationReview";

const rows = ref<Reservation[]>([]);
const loading = ref(false);
const error = ref("");

async function loadPending() {
  loading.value = true;
  error.value = "";
  try {
    rows.value = await listPendingReservations();
  } catch (e) {
    error.value = (e as Error).message || "待审批列表加载失败";
  } finally {
    loading.value = false;
  }
}

const {
  submitting,
  error: reviewError,
  notice,
  pendingApprove,
  pendingReject,
  rejectReason,
  rejectReasonState,
  rejectCounter,
  requestApprove,
  dismissApprove,
  requestReject,
  dismissReject,
  confirmApprove,
  confirmReject,
} = useReservationReview(loadPending);

function updateRejectReason(value: string) {
  rejectReason.value = value;
}

onMounted(loadPending);
</script>

<template>
  <div class="content-head">
    <div>
      <p class="eyebrow">RESERVATION REVIEW</p>
      <h1>待审批预约</h1>
      <p>批准或驳回尚未开始的预约申请。</p>
    </div>
    <button
      class="secondary-button"
      :disabled="loading || submitting"
      @click="loadPending"
    >
      {{ loading ? "刷新中" : "刷新列表" }}
    </button>
  </div>

  <p v-if="error || reviewError" class="form-error" role="alert">
    {{ error || reviewError }}
  </p>
  <p v-if="notice" class="form-success" role="status">{{ notice }}</p>

  <section class="card table-card">
    <div class="table-toolbar">
      <span class="table-count">共 {{ rows.length }} 条待审批</span>
    </div>

    <div v-if="loading" class="loading-card" role="status">
      正在加载待审批预约…
    </div>
    <div v-else-if="!rows.length" class="empty-state">
      暂无待审批预约
    </div>
    <div v-else class="equipment-table">
      <table>
        <thead>
          <tr>
            <th>设备名称</th>
            <th>申请人</th>
            <th>预约时间</th>
            <th>用途</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in rows" :key="item.reservationId">
            <td>{{ item.equipmentName }}</td>
            <td>{{ item.applicantName }}</td>
            <td>{{ shanghaiSlotLabel(item.slotStart, item.slotEnd) }}</td>
            <td>{{ item.purpose }}</td>
            <td class="reservation-actions">
              <button
                class="table-action"
                :disabled="submitting"
                @click="requestApprove(item)"
              >
                批准
              </button>
              <button
                class="table-action danger"
                :disabled="submitting"
                @click="requestReject(item)"
              >
                驳回
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>

  <ReservationReviewDialogs
    :pending-approve="pendingApprove"
    :pending-reject="pendingReject"
    :reject-reason="rejectReason"
    :reject-reason-state="rejectReasonState"
    :reject-counter="rejectCounter"
    :submitting="submitting"
    @update:reject-reason="updateRejectReason"
    @dismiss-approve="dismissApprove"
    @dismiss-reject="dismissReject"
    @confirm-approve="confirmApprove"
    @confirm-reject="confirmReject"
  />
</template>
