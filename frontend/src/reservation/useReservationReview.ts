import { computed, ref } from "vue";
import {
  errorStatus,
  reviewReservation,
  type Reservation,
} from "../api/reservation";

function codePointCount(value: string): number {
  return [...value].length;
}

export function useReservationReview(reload: () => Promise<void>) {
  const submitting = ref(false);
  const error = ref("");
  const notice = ref("");
  const pendingApprove = ref<Reservation>();
  const pendingReject = ref<Reservation>();
  const rejectReason = ref("");

  const rejectReasonState = computed(() => {
    const value = rejectReason.value;
    if (!value.trim()) {
      return { valid: false, message: "驳回原因不能为空" };
    }
    if (codePointCount(value) > 200) {
      return { valid: false, message: "驳回原因不能超过200个字符" };
    }
    return { valid: true, message: "" };
  });

  const rejectCounter = computed(() => codePointCount(rejectReason.value));

  function requestApprove(item: Reservation) {
    if (submitting.value) return;
    error.value = "";
    notice.value = "";
    pendingApprove.value = item;
  }

  function dismissApprove() {
    if (!submitting.value) pendingApprove.value = undefined;
  }

  function requestReject(item: Reservation) {
    if (submitting.value) return;
    error.value = "";
    notice.value = "";
    rejectReason.value = "";
    pendingReject.value = item;
  }

  function dismissReject() {
    if (!submitting.value) pendingReject.value = undefined;
  }

  async function handleError(e: unknown) {
    const status = errorStatus(e);
    if (status === 409) {
      await reload();
      error.value = (e as Error).message || "预约状态已变化，已刷新最新状态";
    } else if (status === 403) {
      error.value = "当前账号无权审批预约";
    } else if (status === 404) {
      await reload();
      error.value = "预约不存在或已被处理";
    } else {
      error.value = (e as Error).message || "网络异常，请稍后重试";
    }
  }

  async function confirmApprove() {
    const target = pendingApprove.value;
    if (submitting.value || !target) return;
    submitting.value = true;
    error.value = "";
    notice.value = "";
    try {
      await reviewReservation(target.reservationId, { action: "APPROVE" });
      pendingApprove.value = undefined;
      notice.value = "已批准";
      await reload();
    } catch (e) {
      await handleError(e);
    } finally {
      submitting.value = false;
    }
  }

  async function confirmReject() {
    const target = pendingReject.value;
    if (submitting.value || !target || !rejectReasonState.value.valid) return;
    submitting.value = true;
    error.value = "";
    notice.value = "";
    try {
      await reviewReservation(target.reservationId, {
        action: "REJECT",
        reason: rejectReason.value,
      });
      pendingReject.value = undefined;
      rejectReason.value = "";
      notice.value = "已驳回";
      await reload();
    } catch (e) {
      await handleError(e);
    } finally {
      submitting.value = false;
    }
  }

  return {
    submitting,
    error,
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
  };
}
