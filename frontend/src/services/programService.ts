import { apiFetch } from "./apiClient";
import { MaintenanceProgramResponse, MaintenanceScheduleResponse } from "@/types/api";

export interface CreateProgramInput {
  name: string;
  description?: string;
  assetCategoryId?: number | null;
}

export interface CreateScheduleInput {
  programId: number;
  assetId: number;
  name: string;
  triggerType: "CALENDAR" | "METER";
  calendarIntervalDays?: number | null;
  nextDueDate?: string | null;
  meterId?: number | null;
  meterThresholdValue?: number | null;
  workOrderNotes?: string;
}

export const programService = {
  list: () => apiFetch<MaintenanceProgramResponse[]>("/api/maintenance-programs"),
  create: (input: CreateProgramInput) =>
    apiFetch<MaintenanceProgramResponse>("/api/maintenance-programs", { method: "POST", body: input }),
};

export const scheduleService = {
  list: () => apiFetch<MaintenanceScheduleResponse[]>("/api/maintenance-schedules"),
  get: (id: number) => apiFetch<MaintenanceScheduleResponse>(`/api/maintenance-schedules/${id}`),
  create: (input: CreateScheduleInput) =>
    apiFetch<MaintenanceScheduleResponse>("/api/maintenance-schedules", { method: "POST", body: input }),
};
