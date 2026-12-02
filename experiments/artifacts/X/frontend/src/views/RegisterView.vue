<script setup lang="ts">
import { ref } from "vue";
import { useRouter } from "vue-router";
import { ArrowRight, LockKeyhole, UserRound } from "lucide-vue-next";
import { register } from "../api/account";
const router = useRouter(),
  username = ref(""),
  password = ref(""),
  confirm = ref(""),
  error = ref(""),
  busy = ref(false);
async function submit() {
  error.value = "";
  if (
    password.value.length < 8 ||
    new TextEncoder().encode(password.value).length > 72
  ) {
    error.value = "密码至少8位且UTF-8长度不超过72字节";
    return;
  }
  if (password.value !== confirm.value) {
    error.value = "两次输入的密码不一致";
    return;
  }
  busy.value = true;
  try {
    await register({ username: username.value, password: password.value });
    await router.replace("/login?registered=1");
  } catch (e) {
    error.value = (e as Error).message;
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <div class="auth-layout">
    <section class="auth-visual">
      <div class="visual-top">
        <span class="brand-mark"><LockKeyhole :size="18" /></span
        ><span>共享设备 · 统一身份平台</span>
      </div>
      <div class="visual-copy">
        <div class="eyebrow">CREATE ACCOUNT</div>
        <h1>创建实验室<br />普通用户账户</h1>
        <p>注册后即可查询设备并提交预约申请。</p>
      </div>
      <div class="visual-foot">新账户默认获得普通用户权限</div>
    </section>
    <section class="auth-panel">
      <form class="auth-form" @submit.prevent="submit">
        <div class="eyebrow">加入实验室</div>
        <h2>创建账户</h2>
        <p class="form-subtitle">注册仅创建普通用户权限</p>
        <label class="field-label" for="username">用户名</label>
        <div class="input-wrap">
          <UserRound :size="17" /><input
            id="username"
            v-model.trim="username"
            required
            minlength="3"
            maxlength="30"
            pattern="[A-Za-z0-9_]{3,30}"
            autocomplete="username"
            placeholder="3–30位字母、数字或下划线"
          />
        </div>
        <label class="field-label" for="password">密码</label>
        <div class="input-wrap">
          <LockKeyhole :size="17" /><input
            id="password"
            v-model="password"
            type="password"
            required
            minlength="8"
            maxlength="64"
            autocomplete="new-password"
            placeholder="至少8位"
          />
        </div>
        <label class="field-label" for="confirm">确认密码</label>
        <div class="input-wrap">
          <LockKeyhole :size="17" /><input
            id="confirm"
            v-model="confirm"
            type="password"
            required
            autocomplete="new-password"
            placeholder="再次输入密码"
          />
        </div>
        <p v-if="error" class="form-error" role="alert">{{ error }}</p>
        <button class="primary-button full" type="submit" :disabled="busy">
          {{ busy ? "正在创建" : "创建账户" }}<ArrowRight :size="17" />
        </button>
        <div class="auth-switch">
          已有账号？ <RouterLink to="/login">返回登录</RouterLink>
        </div>
      </form>
      <footer class="auth-footer">实验室共享设备预约与使用管理系统</footer>
    </section>
  </div>
</template>
