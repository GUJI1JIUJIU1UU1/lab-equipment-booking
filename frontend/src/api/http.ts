import axios from "axios";

export interface Envelope<T> {
  code: number;
  msg: string;
  data?: T;
  token?: string;
  user?: User;
  roles?: string[];
  permissions?: string[];
}
export interface User {
  userId: number;
  userName: string;
  nickName: string;
  email?: string;
  phonenumber?: string;
  sex?: string;
  status: "0" | "1";
  role?: "admin" | "user";
}
export const tokenKey = "lab_auth_token";
const http = axios.create({ baseURL: "/api", timeout: 10000 });
http.interceptors.request.use((config) => {
  const token = localStorage.getItem(tokenKey);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
http.interceptors.response.use(
  (response) => {
    const body = response.data as Envelope<unknown>;
    if (body?.code !== 200) {
      if (body?.code === 401)
        window.dispatchEvent(new Event("lab:unauthorized"));
      return Promise.reject(new Error(body?.msg || "响应格式错误"));
    }
    return response;
  },
  (error) => {
    if (
      error.response?.status === 401 &&
      !error.config?.url?.includes("/login")
    ) {
      window.dispatchEvent(new Event("lab:unauthorized"));
    }
    return Promise.reject(
      new Error(error.response?.data?.msg || error.message || "网络请求失败"),
    );
  },
);
export default http;
