<script setup lang="ts">
import { ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { ArrowRight, LockKeyhole, UserRound } from "lucide-vue-next";
import { useAuthStore } from "../stores/auth";
const router = useRouter(),
  auth = useAuthStore(),
  username = ref(""),
  password = ref(""),
  error = ref(""),
  busy = ref(false);
const route = useRoute();
async function submit() {
  error.value = "";
  busy.value = true;
  try {
    await auth.signIn(username.value, password.value);
    await router.replace("/profile");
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
        <div class="eyebrow">LAB ACCESS</div>
        <h1>实验室共享设备<br />预约与使用管理</h1>
        <p>使用统一账号安全访问实验室设备与个人工作区。</p>
      </div>
      <div class="visual-foot">账号与权限管理</div>
    </section>
    <section class="auth-panel">
      <form class="auth-form" @submit.prevent="submit">
        <div class="eyebrow">欢迎回来</div>
        <h2>登录账户</h2>
        <p class="form-subtitle">使用实验室账号继续</p>
        <p v-if="route.query.registered" class="form-success" role="status">
          注册成功，请登录
        </p>
        <label class="field-label" for="username">用户名</label>
        <div class="input-wrap">
          <UserRound :size="17" /><input
            id="username"
            v-model.trim="username"
            autocomplete="username"
            required
            maxlength="64"
            placeholder="输入用户名"
          />
        </div>
        <label class="field-label" for="password">密码</label>
        <div class="input-wrap">
          <LockKeyhole :size="17" /><input
            id="password"
            v-model="password"
            type="password"
            autocomplete="current-password"
            required
            maxlength="100"
            placeholder="输入密码"
          />
        </div>
        <p v-if="error" class="form-error" role="alert">{{ error }}</p>
        <button class="primary-button full" type="submit" :disabled="busy">
          {{ busy ? "正在登录" : "登录" }}<ArrowRight :size="17" />
        </button>
        <div class="auth-switch">
          还没有账号？ <RouterLink to="/register">创建普通用户账户</RouterLink>
        </div>
      </form>
      <footer class="auth-footer">实验室共享设备预约与使用管理系统</footer>
    </section>
  </div>
</template>
