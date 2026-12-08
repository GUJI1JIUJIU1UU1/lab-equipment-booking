import http, { type Envelope } from "./http";

export interface UsageDetail {
  usageId: number;
  reservationId: number;
  actualStart: string;
  actualEnd: string | null;
  durationSeconds: number | null;
  status: "IN_USE" | "COMPLETED";
  notes: string;
}
async function data<T>(request: Promise<{ data: Envelope<T> }>): Promise<T> {
  const response = (await request).data;
  if (response.code !== 200 || response.data === undefined) throw new Error(response.msg || "使用登记响应无效");
  return response.data;
}
export const getUsage = (id: number) => data<UsageDetail | null>(http.get(`/lab/usage/by-reservation/${id}`));
export const startUsage = (id: number) => data<UsageDetail>(http.post(`/lab/usage/start/${id}`));
export const finishUsage = (id: number, notes: string) => data<UsageDetail>(http.post(`/lab/usage/${id}/finish`, { notes }));
