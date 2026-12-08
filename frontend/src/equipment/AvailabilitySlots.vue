<script setup lang="ts">
import type { Slot } from "../api/equipment";
import { slotTime, slotLabels } from "./time";
defineProps<{ slots: Slot[] }>();
const emit = defineEmits<{ select: [slot: Slot] }>();
function select(slot: Slot) {
  if (slot.state === "FREE") emit("select", slot);
}
</script>
<template>
  <div class="availability-slots">
    <p class="availability-legend">空闲 / 已占用 / 维护中 / 已开始</p>
    <div class="slot-grid">
      <button
        v-for="slot in slots"
        :key="slot.slotStart"
        type="button"
        class="slot-card"
        :class="slot.state"
        :disabled="slot.state !== 'FREE'"
        @click="select(slot)"
      >
        <strong>{{ slotTime(slot.slotStart) }}–{{ slotTime(slot.slotEnd) }}</strong>
        <span>{{ slotLabels[slot.state] }}</span>
      </button>
    </div>
  </div>
</template>
