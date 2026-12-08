<script setup lang="ts">
import { onMounted, ref, watch } from "vue";
import {
  listAllReservations,
  reservationStatusLabels,
  reservationStatuses,
  type Reservation,
  type ReservationStatus,
} from "../api/reservation";
import { shanghaiSlotLabel } from "../equipment/time";
import ReservationReviewDialogs from "../reservation/ReservationReviewDialogs.vue";
import { useReservationReview } from "../reservation/useReservationReview";

type StatusFilter = "ALL" | ReservationStatus;

const rows = ref<Reservation[]>([]);
const filter = ref<StatusFilter>("ALL");
const loading = ref(false);
const error = ref("");

const filters: { value: StatusFilter; label: string }[] = [
  { value: "ALL", label: "全部" },
  ...reservationStatuses.map((value) => ({
    value,
    label: reservationStatusLabels[value],
  })),
];

async function loadRows() {
  loading.value = true;
  error.value = "";
  try {
    rows.value = await listAllReservations(
      filter.value === "ALL" ? undefined : filter.value,
    );
  } catch (e) {
    error.value = (e as Error).message || "预约列表加载失败";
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
} = useReservationReview(loadRows);

function updateRejectReason(value: string) {
  rejectReason.value = value;
}

function rejectionReason(item: Reservation) {
  return item.status === "REJECTED" ? item.reviewReason || "" : "";
}

watch(filter, () => {
  void loadRows();
});

onMounted(loadRows);
</script>

<template>
  <div class="content-head">
    <div>
      <p class="eyebrow">RESERVATION MANAGEMENT</p>
      <h1>预约管理</h1>
      <p>查看全部预约，批准或驳回尚未开始的待审批申请。</p>
    </div>
    <button
      class="secondary-button"
      :disabled="loading || submitting"
      @click="loadRows"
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
      <span class="table-count">共 {{ rows.length }} 条</span>
    </div>

    <div v-if="loading" class="loading-card" role="status">
      正在加载预约…
    </div>
    <div v-else-if="!rows.length" class="empty-state">
      暂无预约记录
    </div>
    <div v-else class="equipment-table">
      <table>
        <thead>
          <tr>
            <th>设备名称</th>
            <th>申请人</th>
            <th>预约时间</th>
            <th>用途</th>
            <th>状态</th>
            <th>驳回原因</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in rows" :key="item.reservationId">
            <td>{{ item.equipmentName }}</td>
            <td>{{ item.applicantName }}</td>
            <td>{{ shanghaiSlotLabel(item.slotStart, item.slotEnd) }}</td>
            <td>{{ item.purpose }}</td>
            <td>
              <span class="reservation-status" :class="item.status">
                {{ reservationStatusLabels[item.status] }}
              </span>
            </td>
            <td>{{ rejectionReason(item) }}</td>
            <td class="reservation-actions">
              <template v-if="item.status === 'PENDING'">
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
              </template>
              <span v-else>—</span>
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
