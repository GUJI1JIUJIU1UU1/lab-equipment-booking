import http, { type Envelope } from "./http";

export type ReservationStatus =
  | "PENDING"
  | "APPROVED"
  | "REJECTED"
  | "CANCELLED"
  | "EXPIRED";

export interface ReservationInput {
  equipmentId: number;
  slotStart: string;
  purpose: string;
}

export interface Reservation {
  reservationId: number;
  equipmentName: string;
  applicantName: string;
  slotStart: string;
  slotEnd: string;
  purpose: string;
  status: ReservationStatus;
  /** 仅 REJECTED 预约返回驳回原因；其他状态不返回。 */
  reviewReason?: string;
}

/** 数据库仅允许这五种预约状态；「全部」只是页面筛选条件，不属于预约状态。 */
export const reservationStatusLabels: Record<ReservationStatus, string> = {
  PENDING: "待审批",
  APPROVED: "已批准",
  CANCELLED: "已取消",
  REJECTED: "已驳回",
  EXPIRED: "已过期",
};

export const reservationStatuses = Object.keys(
  reservationStatusLabels,
) as ReservationStatus[];

export function errorStatus(error: unknown): number | undefined {
  const status = (error as { status?: unknown } | null)?.status;
  return typeof status === "number" ? status : undefined;
}

async function data<T>(
  request: Promise<{ data: Envelope<T> }>,
): Promise<T> {
  const result = (await request).data.data;
  if (result === undefined) throw new Error("响应缺少数据");
  return result;
}

export const createReservation = (input: ReservationInput) =>
  data<Reservation>(http.post("/lab/reservations", input));

export const listMyReservations = () =>
  data<Reservation[]>(http.get("/lab/reservations/mine"));

export const getReservation = (reservationId: number) =>
  data<Reservation>(http.get(`/lab/reservations/${reservationId}`));

export const cancelReservation = (reservationId: number) =>
  data<Reservation>(http.post(`/lab/reservations/${reservationId}/cancel`));

export type ReviewAction = "APPROVE" | "REJECT";

export interface ReviewInput {
  action: ReviewAction;
  /** 仅 REJECT 必填；APPROVE 携带会被服务端忽略，前端不发送。 */
  reason?: string;
}

export const listPendingReservations = () =>
  data<Reservation[]>(http.get("/lab/reservations/pending"));

export const listAllReservations = (status?: ReservationStatus) =>
  data<Reservation[]>(
    http.get("/lab/reservations", status ? { params: { status } } : undefined),
  );

export const reviewReservation = (
  reservationId: number,
  input: ReviewInput,
) => data<Reservation>(http.put(`/lab/reservations/${reservationId}/review`, input));
