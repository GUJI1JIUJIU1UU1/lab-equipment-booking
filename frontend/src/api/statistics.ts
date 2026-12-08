import http, { type Envelope } from "./http";

export interface Summary {
  reservationCount: number;
  approvedCount: number;
  completedUsageCount: number;
  totalUsageSeconds: number;
}
export interface EquipmentStatistics extends Summary {
  equipmentId: number;
  equipmentName: string;
}
export interface RangeStatistics {
  dateFrom: string;
  dateTo: string;
  timeZone: string;
  totals: Summary;
  equipment: EquipmentStatistics[];
  ranking: EquipmentStatistics[];
}
async function data<T>(request: Promise<{ data: Envelope<T> }>): Promise<T> {
  const response = (await request).data;
  if (response.code !== 200 || response.data == null) throw new Error(response.msg || "统计响应无效");
  return response.data;
}
export const getSummary = () => data<Summary>(http.get("/lab/usage/statistics"));
export const getRange = (dateFrom: string, dateTo: string) =>
  data<RangeStatistics>(http.get("/lab/usage/statistics/range", { params: { dateFrom, dateTo } }));

