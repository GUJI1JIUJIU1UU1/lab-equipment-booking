import http from "./http";

export interface UsageRecord {
  usageId: number;
  equipmentName: string;
  applicantName: string;
  actualStart: string;
  actualEnd: string | null;
  durationSeconds: number | null;
  status: "IN_USE" | "COMPLETED";
}
export interface UsageQuery {
  equipmentId?: string;
  userId?: string;
  status?: string;
  dateFrom?: string;
  dateTo?: string;
  pageNum: number;
  pageSize: number;
}
export async function searchUsage(params: UsageQuery): Promise<{ rows: UsageRecord[]; total: number }> {
  const { data } = await http.get("/lab/usage/search", { params });
  if (data?.code !== 200 || !Array.isArray(data.rows) || !Number.isSafeInteger(data.total) || data.total < 0)
    throw new Error(data?.msg || "使用记录响应格式错误");
  return { rows: data.rows, total: data.total };
}
