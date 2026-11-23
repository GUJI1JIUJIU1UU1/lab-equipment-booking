export function shanghaiDate(now = new Date()): string {
  const parts = new Intl.DateTimeFormat("en-US", { timeZone: "Asia/Shanghai", year: "numeric", month: "2-digit", day: "2-digit" }).formatToParts(now);
  const part = (type: string) => parts.find(p => p.type === type)!.value;
  return `${part("year")}-${part("month")}-${part("day")}`;
}
export function bookingDates(now = new Date()): string[] {
  const start = new Date(`${shanghaiDate(now)}T00:00:00+08:00`).getTime();
  return Array.from({ length: 7 }, (_, i) => shanghaiDate(new Date(start + i * 86400000)));
}
export const slotTime = (value: string) => new Intl.DateTimeFormat("zh-CN", { timeZone: "Asia/Shanghai", hour: "2-digit", minute: "2-digit", hourCycle: "h23" }).format(new Date(value));
export function shanghaiSlotLabel(start: string, end: string): string {
  const startDate = shanghaiDate(new Date(start));
  const endDate = shanghaiDate(new Date(end));
  const startTime = slotTime(start);
  const endTime = slotTime(end);
  return startDate === endDate
    ? `${startDate} ${startTime}–${endTime}`
    : `${startDate} ${startTime}–${endDate} ${endTime}`;
}
export const slotLabels = { FREE: "空闲", OCCUPIED: "已占用", MAINTENANCE: "维护中", PAST: "已开始" };
