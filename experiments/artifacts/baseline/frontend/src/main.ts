import { createApp } from "vue";
import { createPinia } from "pinia";
import App from "./App.vue";
import router from "./router";
import "./style.css";
import { useAuthStore } from "./stores/auth";

const app = createApp(App);
const pinia = createPinia();
app.use(pinia).use(router);
window.addEventListener("lab:unauthorized", () => {
  useAuthStore(pinia).clear();
  void router.replace("/login");
});
app.mount("#app");
