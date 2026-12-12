<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from "vue";
import { useRoute } from "vue-router";
import { useAuthStore } from "../stores/auth";
import { getEquipment, getAvailability, setEquipmentStatus, type Equipment, type Availability, type Slot } from "../api/equipment";
import type { HttpError } from "../api/http";
import { createReservation, type Reservation } from "../api/reservation";
import { bookingDates, shanghaiSlotLabel } from "../equipment/time";
import AvailabilitySlots from "../equipment/AvailabilitySlots.vue";
const route = useRoute(); const auth = useAuthStore();
const item = ref<Equipment>(); const availability = ref<Availability>();
const dates = ref(bookingDates()); const date = ref(dates.value[0]!);
const error = ref(""); const busy = ref(false); const changing = ref(false);
const purpose = ref(""); const selectedSlot = ref<string>(""); const submitting = ref(false); const reservation = ref<Reservation>();
const id = computed(() => Number(route.params.id));
const bookableSlot = computed(() => availability.value?.slots.find(slot =>
  slot.slotStart === selectedSlot.value && slot.state === "FREE",
));
let request = 0;
let view = 0;
async function load() {
  const equipmentId = id.value;
  const day = date.value;
  const current = ++request; busy.value = true; error.value = ""; availability.value = undefined;
  try {
    const equipment = await getEquipment(equipmentId);
    if (current !== request) return;
    item.value = equipment;
    const result = await getAvailability(equipmentId, day);
    if (current === request) {
      availability.value = result;
      dates.value = bookingDates(new Date(result.serverNow));
      if (!bookableSlot.value) selectedSlot.value = "";
    }
  } catch (e) {
    if (current !== request) return;
    const failure = e as HttpError;
    const serverTime = Date.parse(failure.serverDate ?? "");
    if (failure.status === 400 && item.value?.equipmentId === equipmentId && Number.isFinite(serverTime)) {
      const serverDates = bookingDates(new Date(serverTime));
      if (!serverDates.includes(day)) {
        dates.value = serverDates;
        // Changing the date triggers a fresh lookup with the server's booking window.
        date.value = serverDates[0]!;
        return;
      }
    }
    error.value = failure.message;
  }
  finally { if (current === request) busy.value = false; }
}
async function toggleStatus() {
  if (!item.value || changing.value || busy.value) return;
  const equipment = item.value;
  const currentRoute = route.path;
  changing.value = true; error.value = "";
  try {
    const updated = await setEquipmentStatus(equipment.equipmentId, equipment.status === "AVAILABLE" ? "MAINTENANCE" : "AVAILABLE");
    if (route.path === currentRoute) {
      item.value = updated;
      await load();
    }
  } catch (e) { if (route.path === currentRoute) error.value = (e as Error).message; }
  finally { changing.value = false; }
}
function selectSlot(slot: Slot) {
  if (auth.isAdmin || busy.value || submitting.value || slot.state !== "FREE") return;
  selectedSlot.value = slot.slotStart;
  reservation.value = undefined;
  error.value = "";
}
async function submitReservation() {
  if (auth.isAdmin || busy.value || submitting.value) return;
  const slot = bookableSlot.value;
  if (!slot) { error.value = "请选择一个空闲时段"; return; }
  const trimmed = purpose.value.trim();
  if (!trimmed) { error.value = "请输入预约用途"; return; }
  if (Array.from(trimmed).length > 200) { error.value = "预约用途不能超过200个字符"; return; }
  const currentView = view;
  submitting.value = true; error.value = ""; reservation.value = undefined;
  try {
    const result = await createReservation({
      equipmentId: id.value,
      slotStart: slot.slotStart,
      purpose: trimmed,
    });
    if (currentView !== view) return;
    reservation.value = result;
    selectedSlot.value = "";
    purpose.value = "";
    await load();
  } catch (e) {
    if (currentView !== view) return;
    if ((e as HttpError).status === 409) await load();
    if (currentView === view) error.value = (e as Error).message;
  }
  finally { submitting.value = false; }
}
watch([id, date], ([equipmentId], previous) => {
  view++;
  if (equipmentId !== previous?.[0]) {
    item.value = undefined;
    purpose.value = "";
  }
  selectedSlot.value = "";
  reservation.value = undefined;
  if (route.params.id) void load();
  else request++;
}, { immediate: true, flush: "sync" });
onUnmounted(() => { request++; view++; });
</script>
<template>
  <div class="equipment-detail">
    <RouterLink to="/equipment">← 设备目录</RouterLink>
    <p v-if="error" class="form-error" role="alert">{{ error }}</p>
    <div v-if="item" class="content-head"><div><p class="eyebrow">{{ item.code }}</p><h1>{{ item.name }}</h1><p>{{ item.location }} · {{ item.status === 'AVAILABLE' ? '可用' : '维护中' }}</p></div>
      <div v-if="auth.isAdmin" class="equipment-actions"><RouterLink class="secondary-button" :to="`/equipment/${id}/edit`">编辑资料</RouterLink><button class="primary-button" :disabled="changing || busy" @click="toggleStatus">{{ item.status === 'AVAILABLE' ? '设为维护中' : '恢复可用' }}</button></div></div>
    <section v-if="item" class="card equipment-description"><h2>设备说明</h2><p>{{ item.description || '暂无说明' }}</p></section>
    <section class="card equipment-availability"><h2>单日可用时段</h2><p>上海时间 · 08:00–20:00 · 每段30分钟</p>
      <form class="equipment-filters" @submit.prevent="load"><label>查询日期<select v-model="date"><option v-for="day in dates" :key="day" :value="day">{{ day }}</option></select></label><button class="secondary-button" :disabled="busy || changing">刷新时段</button></form>
      <p v-if="busy" role="status">正在加载…</p>
      <AvailabilitySlots v-else-if="availability" :slots="availability.slots" :selectable="!auth.isAdmin && !submitting" @select="selectSlot" />
      <form v-if="!auth.isAdmin && availability" class="equipment-filters" @submit.prevent="submitReservation">
        <label>预约时段
          <input :value="bookableSlot ? shanghaiSlotLabel(bookableSlot.slotStart, bookableSlot.slotEnd) : ''" readonly placeholder="请选择上方空闲时段" />
        </label>
        <label>预约用途
          <input v-model="purpose" placeholder="请输入预约用途" />
        </label>
        <button class="primary-button" type="submit" :disabled="submitting || busy || !bookableSlot">提交预约</button>
        <p v-if="reservation" class="form-success" role="status">
          预约提交成功：{{ shanghaiSlotLabel(reservation.slotStart, reservation.slotEnd) }} · {{ reservation.status }}
        </p>
      </form>
    </section>
  </div>
</template>
