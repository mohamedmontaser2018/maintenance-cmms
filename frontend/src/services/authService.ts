import { apiFetch } from "./apiClient";
import { LoginResponse } from "@/types/api";

export function login(username: string, password: string): Promise<LoginResponse> {
  return apiFetch<LoginResponse>("/api/auth/login", {
    method: "POST",
    body: { username, password },
    auth: false,
  });
}
