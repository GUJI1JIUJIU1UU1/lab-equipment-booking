import http, { type Envelope, type User } from "./http";

export type ManagedUser = Pick<User, "userId" | "userName" | "nickName" | "status"> & {
  role: "admin" | "user";
};

export async function listManagedUsers(): Promise<ManagedUser[]> {
  const { data } = await http.get<Envelope<ManagedUser[]>>("/lab/accounts/users");
  if (!Array.isArray(data.data)) throw new Error("用户列表响应格式错误");
  return data.data;
}

export async function setUserStatus(userId: number, status: ManagedUser["status"]): Promise<ManagedUser> {
  const { data } = await http.put<Envelope<ManagedUser>>(`/lab/accounts/users/${userId}/status`, { status });
  if (!data.data || data.data.userId !== userId || data.data.status !== status)
    throw new Error("账号状态响应格式错误，请刷新列表确认");
  return data.data;
}
