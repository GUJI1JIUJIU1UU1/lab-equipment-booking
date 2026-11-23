<script setup lang="ts">
import type { Reservation } from "../api/reservation";
import { shanghaiSlotLabel } from "../equipment/time";

defineProps<{
  pendingApprove?: Reservation;
  pendingReject?: Reservation;
  rejectReason: string;
  rejectReasonState: { valid: boolean; message: string };
  rejectCounter: number;
  submitting: boolean;
}>();

const emit = defineEmits<{
  (event: "update:rejectReason", value: string): void;
  (event: "dismissApprove"): void;
  (event: "dismissReject"): void;
  (event: "confirmApprove"): void;
  (event: "confirmReject"): void;
}>();

function onRejectInput(event: Event) {
  emit("update:rejectReason", (event.target as HTMLTextAreaElement).value);
}
</script>

<template>
  <div v-if="pendingApprove" class="modal-backdrop">
    <div
      class="modal-card"
      role="dialog"
      aria-modal="true"
      aria-labelledby="approve-dialog-title"
    >
      <h2 id="approve-dialog-title">确认批准预约</h2>
      <dl>
        <dt>设备</dt>
        <dd>{{ pendingApprove.equipmentName }}</dd>
        <dt>申请人</dt>
        <dd>{{ pendingApprove.applicantName }}</dd>
        <dt>预约时间</dt>
        <dd>
          {{ shanghaiSlotLabel(pendingApprove.slotStart, pendingApprove.slotEnd) }}
        </dd>
        <dt>用途</dt>
        <dd>{{ pendingApprove.purpose }}</dd>
      </dl>
      <p class="modal-hint">批准后预约状态将变为「已批准」，占用的时段将被保留。</p>
      <div class="modal-actions">
        <button
          class="secondary-button"
          :disabled="submitting"
          @click="emit('dismissApprove')"
        >
          返回
        </button>
        <button
          class="primary-button"
          :disabled="submitting"
          @click="emit('confirmApprove')"
        >
          {{ submitting ? "提交中…" : "确认批准" }}
        </button>
      </div>
    </div>
  </div>

  <div v-if="pendingReject" class="modal-backdrop">
    <div
      class="modal-card"
      role="dialog"
      aria-modal="true"
      aria-labelledby="reject-dialog-title"
    >
      <h2 id="reject-dialog-title">驳回预约</h2>
      <dl>
        <dt>设备</dt>
        <dd>{{ pendingReject.equipmentName }}</dd>
        <dt>申请人</dt>
        <dd>{{ pendingReject.applicantName }}</dd>
        <dt>预约时间</dt>
        <dd>
          {{ shanghaiSlotLabel(pendingReject.slotStart, pendingReject.slotEnd) }}
        </dd>
      </dl>
      <label class="reject-reason-label" for="reject-reason-input">驳回原因</label>
      <textarea
        id="reject-reason-input"
        :value="rejectReason"
        aria-label="驳回原因"
        :disabled="submitting"
        rows="3"
        placeholder="请填写驳回原因（1–200 个字符）"
        @input="onRejectInput"
      ></textarea>
      <p class="reject-counter" :class="{ over: rejectCounter > 200 }">
        已输入 {{ rejectCounter }} / 200
      </p>
      <p v-if="!rejectReasonState.valid && rejectReason" class="form-error">
        {{ rejectReasonState.message }}
      </p>
      <div class="modal-actions">
        <button
          class="secondary-button"
          :disabled="submitting"
          @click="emit('dismissReject')"
        >
          返回
        </button>
        <button
          class="primary-button"
          :disabled="submitting || !rejectReasonState.valid"
          @click="emit('confirmReject')"
        >
          {{ submitting ? "提交中…" : "确认驳回" }}
        </button>
      </div>
    </div>
  </div>
</template>
