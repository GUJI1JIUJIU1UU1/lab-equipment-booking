<script setup lang="ts">
import { computed, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { LogOut, ShieldCheck, UserRound, UsersRound } from "lucide-vue-next";
import { useAuthStore } from "./stores/auth";

const auth = useAuthStore();
const route = useRoute();
const router = useRouter();
const pageTitle = computed(() =>
  route.name === "users" ? "用户管理" : "个人资料",
);
const logoutError = ref("");
async function signOut() {
  logoutError.value = "";
  try {
    await auth.signOut();
    await router.replace("/login");
  } catch (error) {
    logoutError.value = (error as Error).message;
  }
}
</script>
<template>
  <div v-if="route.meta.guest" class="guest-shell"><RouterView /></div>
  <div v-else class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark"><ShieldCheck :size="18" /></span
        ><span>实验室设备平台</span>
      </div>
      <div class="nav-label">工作区</div>
      <RouterLink class="nav-item" to="/profile"
        ><UserRound :size="17" />个人资料</RouterLink
      >
      <RouterLink v-if="auth.isAdmin" class="nav-item" to="/system/user"
        ><UsersRound :size="17" />用户管理</RouterLink
      >
      <div class="sidebar-bottom">
        <span class="status-dot"></span><span>服务已连接</span>
      </div>
    </aside>
    <main class="main-area">
      <header class="topbar">
        <div class="breadcrumb">账户与权限 <span>/</span> {{ pageTitle }}</div>
        <div class="top-user">
          <span class="avatar">{{
            auth.user?.nickName?.slice(0, 1) || "U"
          }}</span
          ><span>{{ auth.user?.nickName }}</span
          ><button
            class="icon-button"
            title="退出登录"
            aria-label="退出登录"
            @click="signOut"
          >
            <LogOut :size="17" />
          </button>
        </div>
      </header>
      <nav class="mobile-nav" aria-label="工作区导航">
        <RouterLink to="/profile">个人资料</RouterLink>
        <RouterLink v-if="auth.isAdmin" to="/system/user">用户管理</RouterLink>
      </nav>
      <section class="page-content">
        <p v-if="logoutError" class="form-error" role="alert">
          退出失败：{{ logoutError }}
        </p>
        <RouterView />
      </section>
    </main>
  </div>
</template>
