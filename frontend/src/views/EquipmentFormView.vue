<script setup lang="ts">
import { computed, onUnmounted, reactive, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { getEquipment, createEquipment, editEquipment } from "../api/equipment";
const route = useRoute(); const router = useRouter();
const id = computed(() => Number(route.params.id)); const editing = computed(() => !!route.params.id);
const form = reactive({ code: "", name: "", location: "", description: "" });
const busy = ref(false); const loading = ref(false); const loaded = ref(false); const error = ref("");
let request = 0;
onUnmounted(() => { request++; });
watch(() => route.params.id, async () => {
  const current = ++request;
  error.value = ""; loaded.value = false;
  Object.assign(form, { code: "", name: "", location: "", description: "" });
  loading.value = editing.value;
  if (!editing.value) { loaded.value = true; return; }
  try { const result = await getEquipment(id.value); if (current === request) { Object.assign(form, result); loaded.value = true; } }
  catch (e) { if (current === request) error.value = (e as Error).message; }
  finally { if (current === request) loading.value = false; }
}, { immediate: true, flush: "sync" });
async function save() {
  if (busy.value || loading.value || !loaded.value) return;
  const current = request;
  busy.value = true; error.value = "";
  try {
    const input = { name: form.name.trim(), location: form.location.trim(), description: form.description };
    if (!input.name || !input.location || (!editing.value && !form.code.trim())) throw new Error("编号、名称和位置不能为空");
    const result = editing.value ? await editEquipment(id.value, input) : await createEquipment({ ...input, code: form.code.trim() });
    if (current === request) await router.push(`/equipment/${result.equipmentId}`);
  } catch (e) { if (current === request) error.value = (e as Error).message; }
  finally { busy.value = false; }
}
</script>
<template>
  <RouterLink to="/equipment">← 设备目录</RouterLink>
  <div class="content-head"><h1>{{ editing ? '编辑设备' : '新增设备' }}</h1></div>
  <p v-if="error" class="form-error" role="alert">{{ error }}</p><p v-if="loading" role="status">正在加载…</p>
  <form v-if="loaded" class="card equipment-form" @submit.prevent="save">
    <label>设备编号<input v-model="form.code" :disabled="editing" required maxlength="32" /><small v-if="editing">设备编号创建后不可修改</small></label>
    <label>设备名称<input v-model="form.name" required maxlength="100" /></label>
    <label>设备位置<input v-model="form.location" required maxlength="100" /></label>
    <label>设备说明<textarea v-model="form.description" maxlength="2000" rows="5"></textarea></label>
    <div class="equipment-actions"><button class="primary-button" :disabled="busy">{{ busy ? '正在保存…' : '保存设备' }}</button><RouterLink class="secondary-button" :to="editing ? `/equipment/${id}` : '/equipment'">取消</RouterLink></div>
  </form>
</template>
