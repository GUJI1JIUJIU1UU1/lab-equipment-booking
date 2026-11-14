import http, { type Envelope, type User } from "./http";
export const login = (body: { username: string; password: string }) =>
  http.post<Envelope<never>>("/login", body).then((r) => r.data);
export const register = (body: { username: string; password: string }) =>
  http.post<Envelope<never>>("/register", body).then((r) => r.data);
export const logout = () =>
  http.post<Envelope<never>>("/logout").then((r) => r.data);
export const getInfo = () =>
  http.get<Envelope<never>>("/getInfo").then((r) => r.data);
export const getProfile = () =>
  http.get<Envelope<User>>("/system/user/profile").then((r) => r.data.data!);
export const updateProfile = (
  body: Pick<User, "nickName" | "email" | "phonenumber" | "sex">,
) =>
  http.put<Envelope<never>>("/system/user/profile", body).then((r) => r.data);
export const getUsers = () =>
  http
    .get<Envelope<User[]>>("/lab/accounts/users")
    .then((r) => r.data.data ?? []);
export const updateUserStatus = (id: number, status: "0" | "1") =>
  http
    .put<Envelope<never>>(`/lab/accounts/users/${id}/status`, { status })
    .then((r) => r.data);
