import { apiFetch } from "./apiClient";
import {
  AssetCategoryResponse,
  AssetLocationResponse,
  AssetMeterResponse,
  AssetResponse,
  MeterReadingResponse,
} from "@/types/api";

export interface CreateAssetCategoryInput {
  name: string;
  description?: string;
}

export interface CreateAssetLocationInput {
  code: string;
  name: string;
  parentLocationId?: number | null;
}

export interface CreateAssetInput {
  assetTag: string;
  name: string;
  categoryId?: number | null;
  locationId?: number | null;
  criticality?: string;
  manufacturer?: string;
  model?: string;
  serialNumber?: string;
  installDate?: string | null;
}

export interface CreateAssetMeterInput {
  name: string;
  unit?: string;
  meterType?: string;
}

export interface RecordReadingInput {
  readingValue: number;
  idempotencyKey?: string;
}

export const assetCategoryService = {
  list: () => apiFetch<AssetCategoryResponse[]>("/api/asset-categories"),
  create: (input: CreateAssetCategoryInput) =>
    apiFetch<AssetCategoryResponse>("/api/asset-categories", { method: "POST", body: input }),
};

export const assetLocationService = {
  list: () => apiFetch<AssetLocationResponse[]>("/api/asset-locations"),
  create: (input: CreateAssetLocationInput) =>
    apiFetch<AssetLocationResponse>("/api/asset-locations", { method: "POST", body: input }),
};

export const assetService = {
  list: () => apiFetch<AssetResponse[]>("/api/assets"),
  get: (id: number) => apiFetch<AssetResponse>(`/api/assets/${id}`),
  create: (input: CreateAssetInput) =>
    apiFetch<AssetResponse>("/api/assets", { method: "POST", body: input }),
  listMeters: (assetId: number) => apiFetch<AssetMeterResponse[]>(`/api/assets/${assetId}/meters`),
  createMeter: (assetId: number, input: CreateAssetMeterInput) =>
    apiFetch<AssetMeterResponse>(`/api/assets/${assetId}/meters`, { method: "POST", body: input }),
};

export const meterReadingService = {
  list: (meterId: number) => apiFetch<MeterReadingResponse[]>(`/api/asset-meters/${meterId}/readings`),
  record: (meterId: number, input: RecordReadingInput) =>
    apiFetch<MeterReadingResponse>(`/api/asset-meters/${meterId}/readings`, {
      method: "POST",
      body: input,
    }),
};
