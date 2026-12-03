import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "../stores/auth";

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: "/login",
      name: "login",
      component: () => import("../views/LoginView.vue"),
      meta: { guest: true },
    },
    {
      path: "/register",
      name: "register",
      component: () => import("../views/RegisterView.vue"),
      meta: { guest: true },
    },
    { path: "/", redirect: "/profile" },
    {
      path: "/profile",
      name: "profile",
      component: () => import("../views/ProfileView.vue"),
    },
    {
      path: "/system/user",
      name: "users",
      component: () => import("../views/UserManagementView.vue"),
      meta: { admin: true },
    },
    { path: "/equipment", name: "equipment", component: () => import("../views/EquipmentListView.vue") },
    { path: "/equipment/new", name: "equipment-create", component: () => import("../views/EquipmentFormView.vue"), meta: { admin: true } },
    { path: "/equipment/:id/edit", name: "equipment-edit", component: () => import("../views/EquipmentFormView.vue"), meta: { admin: true } },
    { path: "/equipment/:id", name: "equipment-detail", component: () => import("../views/EquipmentDetailView.vue") },
    { path: "/reservations", name: "reservations", component: () => import("../views/MyReservationsView.vue") },
    { path: "/reservations/manage", name: "reservations-manage", component: () => import("../views/AdminReservationManageView.vue"), meta: { admin: true } },
    { path: "/reservations/pending", name: "reservations-pending", component: () => import("../views/AdminReservationsView.vue"), meta: { admin: true } },
    { path: "/usage", name: "usage-registration", component: () => import("../views/UsageRegistrationView.vue"), meta: { user: true } },
    { path: "/usage-records", name: "usage-records", component: () => import("../views/UsageRecordsView.vue") },
    { path: "/statistics", name: "usage-statistics", component: () => import("../views/UsageStatisticsView.vue"), meta: { admin: true } },
    { path: "/:pathMatch(.*)*", redirect: "/profile" },
  ],
});
router.beforeEach(async (to) => {
  const auth = useAuthStore();
  if (!auth.token && !to.meta.guest) return "/login";
  if (auth.token && !auth.user) {
    try {
      await auth.loadInfo();
    } catch {
      auth.clear();
      return to.meta.guest ? true : "/login";
    }
  }
  if (to.meta.guest && auth.token) return "/profile";
  if (to.meta.admin && !auth.isAdmin) return "/profile";
  if (to.meta.user && auth.isAdmin) return "/profile";
  return true;
});
export default router;
