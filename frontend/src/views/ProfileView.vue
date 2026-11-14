<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { Check, Mail, Phone, UserRound } from "lucide-vue-next";
import { getProfile, updateProfile } from "../api/account";
import { useAuthStore } from "../stores/auth";
const auth = useAuthStore(),
  loading = ref(true),
  saving = ref(false),
  notice = ref(""),
  error = ref(""),
  form = reactive({ nickName: "", email: "", phonenumber: "", sex: "2" });
async function load() {
  loading.value = true;
  try {
    const u = await getProfile();
    form.nickName = u.nickName;
    form.email = u.email || "";
    form.phonenumber = u.phonenumber || "";
    form.sex = u.sex || "2";
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}
async function save() {
  notice.value = "";
  error.value = "";
  saving.value = true;
  try {
    await updateProfile(form);
    await auth.loadInfo();
    notice.value = "资料已保存";
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    saving.value = false;
  }
}
onMounted(load);
</script>
<template>
  <div class="content-head">
    <div>
      <div class="eyebrow">ACCOUNT SETTINGS</div>
      <h1>个人资料</h1>
      <p>维护个人联系信息，账号身份由系统统一管理。</p>
    </div>
  </div>
  <div v-if="loading" class="loading-card">正在加载资料…</div>
  <form v-else class="card profile-card" @submit.prevent="save">
    <div class="profile-identity">
      <div class="large-avatar">{{ form.nickName.slice(0, 1) || "U" }}</div>
      <div>
        <h3>{{ form.nickName || auth.user?.userName }}</h3>
        <p>
          @{{ auth.user?.userName }}
          <span class="role-pill">{{
            auth.isAdmin ? "管理员" : "普通用户"
          }}</span>
        </p>
      </div>
    </div>
    <div class="section-divider"></div>
    <div class="field-grid">
      <div>
        <label class="field-label" for="nickname">显示名称</label>
        <div class="input-wrap">
          <UserRound :size="17" /><input
            id="nickname"
            v-model.trim="form.nickName"
            required
            maxlength="30"
            placeholder="请输入姓名"
          />
        </div>
      </div>
      <div>
        <label class="field-label" for="email">邮箱</label>
        <div class="input-wrap">
          <Mail :size="17" /><input
            id="email"
            v-model.trim="form.email"
            type="email"
            maxlength="50"
            placeholder="name@example.com"
          />
        </div>
      </div>
      <div>
        <label class="field-label" for="phone">联系电话</label>
        <div class="input-wrap">
          <Phone :size="17" /><input
            id="phone"
            v-model.trim="form.phonenumber"
            maxlength="11"
            pattern="1[3-9][0-9]{9}"
            placeholder="输入联系电话"
          />
        </div>
      </div>
      <div>
        <label class="field-label" for="sex">性别</label
        ><select id="sex" v-model="form.sex" class="select-input">
          <option value="2">未说明</option>
          <option value="0">男</option>
          <option value="1">女</option>
        </select>
      </div>
    </div>
    <p v-if="notice" class="form-success"><Check :size="16" /> {{ notice }}</p>
    <p v-if="error" class="form-error" role="alert">{{ error }}</p>
    <div class="form-actions">
      <button class="primary-button" :disabled="saving" type="submit">
        {{ saving ? "保存中" : "保存资料" }}
      </button>
    </div>
  </form>
</template>
