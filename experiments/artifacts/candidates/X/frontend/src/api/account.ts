import http, { type Envelope, type User } from "./http";
export const login = (body: { username: string; password: string }) =>
  http.post<Envelope<never>>("/login", body).then((r) => r.data);
export const register = (body: { username: string; password: string }) =>
  http.post<Envelope<never>>("/register", body).then((r) => r.data);
export const logout = () =>
  http.post<Envelope<never>>("/logout").then((r) => r.data);
export const getInfo = () =>
  http.get<Envelope<never>>("/getInfo").then((r) => r.data);

export interface ProfileInput {
  nickName: string;
  email: string;
  phonenumber: string;
  sex: "0" | "1" | "2";
}
export const getProfile = () =>
  http.get<Envelope<User>>("/system/user/profile").then((r) => r.data);
export const updateProfile = (body: ProfileInput) =>
  http.put<Envelope<never>>("/system/user/profile", body).then((r) => r.data);
