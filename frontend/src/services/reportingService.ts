import { apiFetch } from "./apiClient";
import { CostByAssetResponse } from "@/types/api";

export const reportingService = {
  costsByAsset: () => apiFetch<CostByAssetResponse[]>("/api/reports/costs-by-asset"),
};
