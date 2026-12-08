import { defineStore } from "pinia";
import { getInfo, login, logout } from "../api/account";
import { tokenKey, type User } from "../api/http";

export const useAuthStore = defineStore("auth", {
  state: () => ({
    token: localStorage.getItem(tokenKey) ?? "",
    user: null as User | null,
    roles: [] as string[],
  }),
  getters: { isAdmin: (state) => state.roles.includes("admin") },
  actions: {
    clear() {
      this.token = "";
      this.user = null;
      this.roles = [];
      localStorage.removeItem(tokenKey);
    },
    async signIn(username: string, password: string) {
      const result = await login({ username, password });
      if (!result.token) throw new Error("登录响应缺少令牌");
      this.token = result.token;
      localStorage.setItem(tokenKey, this.token);
      try {
        await this.loadInfo();
      } catch (error) {
        this.clear();
        throw error;
      }
    },
    async loadInfo() {
      const result = await getInfo();
      if (!result.user || !result.roles) throw new Error("身份响应格式错误");
      this.user = result.user;
      this.roles = result.roles;
    },
    async signOut() {
      await logout();
      this.clear();
    },
  },
});
