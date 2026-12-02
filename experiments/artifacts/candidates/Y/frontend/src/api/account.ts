import http, { type Envelope, type User } from "./http";
export const login = (body: { username: string; password: string }) =>
  http.post<Envelope<never>>("/login", body).then((r) => r.data);
export const register = (body: { username: string; password: string }) =>
  http.post<Envelope<never>>("/register", body).then((r) => r.data);
export const logout = () =>
  http.post<Envelope<never>>("/logout").then((r) => r.data);
export const getInfo = () =>
  http.get<Envelope<never>>("/getInfo").then((r) => r.data);
