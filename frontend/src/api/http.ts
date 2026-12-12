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

export class HttpError extends Error {
  status?: number;
  serverDate?: string;

  constructor(message: string, status?: number, serverDate?: string) {
    super(message);
    this.name = "HttpError";
    this.status = status;
    this.serverDate = serverDate;
  }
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
      return Promise.reject(
        new HttpError(body?.msg || "响应格式错误", body?.code),
      );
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
      new HttpError(
        error.response?.data?.msg || error.message || "网络请求失败",
        error.response?.status,
        error.response?.headers?.date,
      ),
    );
  },
);
export default http;
