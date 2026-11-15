import http, { type Envelope } from "./http";
export type EquipmentStatus = "AVAILABLE" | "MAINTENANCE";
export interface Equipment {
  equipmentId: number; code: string; name: string; location: string;
  description: string; status: EquipmentStatus;
}
export interface EquipmentEdit { name: string; location: string; description?: string }
export interface Slot { slotStart: string; slotEnd: string; state: "FREE" | "OCCUPIED" | "MAINTENANCE" | "PAST" }
export interface Availability { equipmentId: number; date: string; timezone: "Asia/Shanghai"; serverNow: string; slots: Slot[] }
async function data<T>(request: Promise<{ data: Envelope<T> }>): Promise<T> {
  const result = (await request).data.data;
  if (result === undefined) throw new Error("响应缺少数据");
  return result;
}
export const listEquipment = (q = "", status = "") => data<Equipment[]>(http.get("/lab/equipment", { params: { q, status } }));
export const getEquipment = (id: number) => data<Equipment>(http.get(`/lab/equipment/${id}`));
export const createEquipment = (input: EquipmentEdit & { code: string }) => data<Equipment>(http.post("/lab/equipment", input));
export const editEquipment = (id: number, input: EquipmentEdit) => data<Equipment>(http.put(`/lab/equipment/${id}`, input));
export const setEquipmentStatus = (id: number, status: EquipmentStatus) => data<Equipment>(http.put(`/lab/equipment/${id}/status`, { status }));
export const getAvailability = (id: number, date: string) => data<Availability>(http.get(`/lab/equipment/${id}/availability`, { params: { date } }));
