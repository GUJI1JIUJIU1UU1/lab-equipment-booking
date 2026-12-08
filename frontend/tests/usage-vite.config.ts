// D-only isolated acceptance server. Never falls back to the shared development backend.
import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";

function isolatedPort(name: string, forbidden: number): number {
  const value = process.env[name];
  if (!value || !/^[1-9]\d*$/.test(value)) throw new Error(`${name} must explicitly specify an isolated port`);
  const port = Number(value);
  if (!Number.isInteger(port) || port < 1024 || port > 65535 || port === forbidden)
    throw new Error(`${name} is not an allowed isolated port`);
  return port;
}
const backendPort = isolatedPort("US10_BACKEND_PORT", 8080);
const frontendPort = isolatedPort("US10_FRONTEND_PORT", 5173);
if (backendPort === frontendPort) throw new Error("Isolated frontend and backend ports must differ");

export default defineConfig({
  plugins: [vue()],
  server: {
    host: "127.0.0.1",
    port: frontendPort,
    strictPort: true,
    proxy: {
      "/api": {
        target: `http://127.0.0.1:${backendPort}`,
        changeOrigin: true,
        rewrite: (path: string) => path.replace(/^\/api/, ""),
      },
    },
  },
});
