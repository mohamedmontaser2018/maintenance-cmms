import { apiFetch } from "./apiClient";
import { MaterialResponse, ResourceResponse, WorkOrderResponse } from "@/types/api";

export interface CreateWorkOrderInput {
  assetId: number;
  workRequestId?: number | null;
  type?: string;
  priority?: string;
  assignedTo?: number | null;
  scheduledDate?: string | null;
  dueDate?: string | null;
  description?: string;
}

export interface UpdateWorkOrderInput {
  status?: string;
  priority?: string;
  assignedTo?: number | null;
  scheduledDate?: string | null;
}

export interface WorkOrderListFilters {
  status?: string;
  assignedTo?: number;
  assetId?: number;
}

export interface CreateMaterialInput {
  itemDescription: string;
  quantity: number;
  unitCost?: number;
}

export interface CreateResourceInput {
  technicianId: number;
  laborHours: number;
  hourlyRate?: number;
  workDate: string;
}

function buildQuery(filters: WorkOrderListFilters): string {
  const params = new URLSearchParams();
  if (filters.status) params.set("status", filters.status);
  if (filters.assignedTo) params.set("assignedTo", String(filters.assignedTo));
  if (filters.assetId) params.set("assetId", String(filters.assetId));
  const qs = params.toString();
  return qs ? `?${qs}` : "";
}

export const workOrderService = {
  list: (filters: WorkOrderListFilters = {}) =>
    apiFetch<WorkOrderResponse[]>(`/api/work-orders${buildQuery(filters)}`),
  get: (id: number) => apiFetch<WorkOrderResponse>(`/api/work-orders/${id}`),
  create: (input: CreateWorkOrderInput) =>
    apiFetch<WorkOrderResponse>("/api/work-orders", { method: "POST", body: input }),
  update: (id: number, input: UpdateWorkOrderInput) =>
    apiFetch<WorkOrderResponse>(`/api/work-orders/${id}`, { method: "PATCH", body: input }),
  complete: (id: number, completionNotes: string) =>
    apiFetch<WorkOrderResponse>(`/api/work-orders/${id}/complete`, {
      method: "POST",
      body: { completionNotes },
    }),
  listMaterials: (id: number) => apiFetch<MaterialResponse[]>(`/api/work-orders/${id}/materials`),
  addMaterial: (id: number, input: CreateMaterialInput) =>
    apiFetch<MaterialResponse>(`/api/work-orders/${id}/materials`, { method: "POST", body: input }),
  listResources: (id: number) => apiFetch<ResourceResponse[]>(`/api/work-orders/${id}/resources`),
  addResource: (id: number, input: CreateResourceInput) =>
    apiFetch<ResourceResponse>(`/api/work-orders/${id}/resources`, { method: "POST", body: input }),
};
