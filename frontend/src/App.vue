<script setup lang="ts">
import { computed, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { CalendarDays, ClipboardCheck, ClipboardList, LogOut, ShieldCheck, UserRound, UsersRound } from "lucide-vue-next";
import { useAuthStore } from "./stores/auth";

const auth = useAuthStore();
const route = useRoute();
const router = useRouter();
const pageTitle = computed(() =>
  route.name === "usage-records" ? "使用记录" :
  route.name === "usage-statistics" ? "使用统计" :
  route.name === "usage-registration" ? "使用登记" : route.path.startsWith("/equipment")
    ? "设备信息与时段"
    : route.name === "reservations"
      ? "我的预约"
      : route.name === "reservations-manage"
        ? "预约管理"
        : route.name === "reservations-pending"
          ? "待审批预约"
          : route.name === "users"
            ? "用户管理"
            : "个人资料",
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
      <RouterLink class="nav-item" to="/equipment">设备目录</RouterLink>
      <RouterLink v-if="!auth.isAdmin" class="nav-item" to="/reservations"
        ><CalendarDays :size="17" />我的预约</RouterLink
      >
      <RouterLink v-if="auth.isAdmin" class="nav-item" to="/reservations/manage"
        ><ClipboardCheck :size="17" />预约管理</RouterLink
      >
      <RouterLink v-if="!auth.isAdmin" class="nav-item" to="/usage"><ClipboardList :size="17" />使用登记</RouterLink>
      <RouterLink class="nav-item" to="/usage-records"><ClipboardList :size="17" />使用记录</RouterLink>
      <RouterLink v-if="auth.isAdmin" class="nav-item" to="/statistics"><ClipboardList :size="17" />使用统计</RouterLink>
      <div class="sidebar-bottom">
        <span class="status-dot"></span><span>服务已连接</span>
      </div>
    </aside>
    <main class="main-area">
      <header class="topbar">
        <div class="breadcrumb">实验室平台 <span>/</span> {{ pageTitle }}</div>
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
      <section class="page-content">
        <p v-if="logoutError" class="form-error" role="alert">
          退出失败：{{ logoutError }}
        </p>
        <RouterView />
      </section>
    </main>
  </div>
</template>
