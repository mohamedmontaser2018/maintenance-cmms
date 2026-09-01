import { apiFetch } from "./apiClient";
import { UserResponse } from "@/types/api";

export const userService = {
  list: () => apiFetch<UserResponse[]>("/api/users"),
};
