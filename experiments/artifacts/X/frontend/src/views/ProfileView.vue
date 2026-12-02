<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { Mail, Phone, Save, UserRound } from "lucide-vue-next";
import { getProfile, updateProfile, type ProfileInput } from "../api/account";
import type { User } from "../api/http";
import { useAuthStore } from "../stores/auth";

const auth = useAuthStore();
const profile = ref<User | null>(null);
const form = reactive<ProfileInput>({
  nickName: "",
  email: "",
  phonenumber: "",
  sex: "2",
});
const loading = ref(false);
const saving = ref(false);
const error = ref("");
const success = ref("");

async function readProfile() {
  const result = await getProfile();
  if (!result.data) throw new Error("资料响应格式错误");
  const user = result.data;
  profile.value = user;
  Object.assign(form, {
    nickName: user.nickName,
    email: user.email ?? "",
    phonenumber: user.phonenumber ?? "",
    sex: user.sex === "0" || user.sex === "1" ? user.sex : "2",
  });
  auth.user = user;
}

async function load() {
  if (loading.value || saving.value) return;
  loading.value = true;
  error.value = "";
  success.value = "";
  try {
    await readProfile();
  } catch (e) {
    error.value = `加载资料失败：${(e as Error).message}`;
  } finally {
    loading.value = false;
  }
}

async function submit() {
  if (loading.value || saving.value || !profile.value) return;
  error.value = "";
  success.value = "";
  if (!form.nickName.trim()) {
    error.value = "请输入姓名";
    return;
  }
  saving.value = true;
  let persisted = false;
  try {
    await updateProfile({
      nickName: form.nickName.trim(),
      email: form.email.trim(),
      phonenumber: form.phonenumber.trim(),
      sex: form.sex,
    });
    persisted = true;
    await readProfile();
    success.value = "资料已保存";
  } catch (e) {
    error.value = `${persisted ? "资料已保存，但重新读取失败" : "保存失败"}：${(e as Error).message}`;
  } finally {
    saving.value = false;
  }
}

onMounted(load);
</script>

<template>
  <div class="content-head">
    <div>
      <div class="eyebrow">MY PROFILE</div>
      <h1>个人资料</h1>
      <p>维护您的姓名与联系方式</p>
    </div>
    <button
      class="secondary-button"
      type="button"
      :disabled="loading || saving"
      @click="load"
    >
      重新加载
    </button>
  </div>
  <p v-if="error" class="form-error" role="alert">{{ error }}</p>
  <div v-if="loading" class="card loading-card" role="status">正在加载资料…</div>
  <form
    v-else-if="profile"
    class="card profile-card"
    :aria-busy="saving"
    @submit.prevent="submit"
  >
    <div class="profile-identity">
      <span class="large-avatar">{{ profile.nickName.slice(0, 1) || "U" }}</span>
      <div>
        <h3>{{ profile.nickName }}</h3>
        <p>
          {{ profile.userName }}
          <span class="role-pill">{{ auth.isAdmin ? "管理员" : "普通用户" }}</span>
        </p>
      </div>
    </div>
    <div class="section-divider"></div>
    <div class="field-grid">
      <div>
        <label class="field-label" for="nickName">姓名</label>
        <div class="input-wrap">
          <UserRound :size="17" />
          <input
            id="nickName"
            v-model.trim="form.nickName"
            required
            maxlength="30"
            autocomplete="name"
            :disabled="saving"
          />
        </div>
      </div>
      <div>
        <label class="field-label" for="sex">性别</label>
        <select id="sex" v-model="form.sex" class="select-input" :disabled="saving">
          <option value="2">未说明</option>
          <option value="0">男</option>
          <option value="1">女</option>
        </select>
      </div>
      <div>
        <label class="field-label" for="email">邮箱</label>
        <div class="input-wrap">
          <Mail :size="17" />
          <input
            id="email"
            v-model.trim="form.email"
            type="email"
            maxlength="50"
            autocomplete="email"
            placeholder="可留空"
            :disabled="saving"
          />
        </div>
      </div>
      <div>
        <label class="field-label" for="phonenumber">手机号码</label>
        <div class="input-wrap">
          <Phone :size="17" />
          <input
            id="phonenumber"
            v-model.trim="form.phonenumber"
            type="tel"
            maxlength="11"
            pattern="1[3-9][0-9]{9}"
            autocomplete="tel"
            placeholder="可留空，非空需为11位手机号"
            :disabled="saving"
          />
        </div>
      </div>
    </div>
    <p v-if="success" class="form-success" role="status">{{ success }}</p>
    <div class="form-actions">
      <button class="primary-button" type="submit" :disabled="saving">
        <Save :size="17" />{{ saving ? "正在保存…" : "保存资料" }}
      </button>
    </div>
  </form>
</template>
