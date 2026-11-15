<script setup lang="ts">
import type { Slot } from "../api/equipment";
import { slotTime, slotLabels } from "./time";
defineProps<{ slots: Slot[] }>();
</script>
<template>
  <p class="availability-legend">空闲 / 已占用 / 维护中 / 已开始</p>
  <div class="slot-grid"><div v-for="slot in slots" :key="slot.slotStart" class="slot-card" :class="slot.state"><strong>{{ slotTime(slot.slotStart) }}–{{ slotTime(slot.slotEnd) }}</strong><span>{{ slotLabels[slot.state] }}</span></div></div>
</template>
