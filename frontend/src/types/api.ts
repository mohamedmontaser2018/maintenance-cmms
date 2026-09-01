// Mirrors the backend's DTOs (com.cmms.dto.*) 1:1 so the web app never
// talks to Postgres directly - only ever to the Spring Boot REST API.
// BigDecimal fields serialize as plain JSON numbers (no custom Jackson
// module on the backend), so they are typed `number` here.

export type Criticality = "LOW" | "MEDIUM" | "HIGH";
export type WorkOrderType = "CORRECTIVE" | "PREVENTIVE" | "INSPECTION";
export type WorkOrderPriority = "LOW" | "MEDIUM" | "HIGH" | "URGENT";
export type WorkOrderStatus =
  | "OPEN"
  | "ASSIGNED"
  | "IN_PROGRESS"
  | "ON_HOLD"
  | "COMPLETED"
  | "CANCELLED";
export type ScheduleTriggerType = "CALENDAR" | "METER";
export type MaterialResourceSource = "WEB" | "MOBILE";

export interface LoginResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  username: string;
  userId: number;
  permissions: string[];
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  details: string[];
}

export interface AssetCategoryResponse {
  id: number;
  name: string;
  description: string | null;
  status: string;
}

export interface AssetLocationResponse {
  id: number;
  code: string;
  name: string;
  parentLocationId: number | null;
  status: string;
}

export interface AssetResponse {
  id: number;
  assetTag: string;
  name: string;
  categoryId: number | null;
  categoryName: string | null;
  locationId: number | null;
  locationName: string | null;
  criticality: string | null;
  manufacturer: string | null;
  model: string | null;
  serialNumber: string | null;
  installDate: string | null;
  status: string;
  version: number;
}

export interface AssetMeterResponse {
  id: number;
  assetId: number;
  name: string;
  unit: string | null;
  meterType: string | null;
  currentReading: number | null;
  status: string;
}

export interface MeterReadingResponse {
  id: number;
  assetMeterId: number;
  readingValue: number;
  readingDate: string;
  source: string;
  generatedWorkOrderId: number | null;
}

export interface MaintenanceProgramResponse {
  id: number;
  name: string;
  description: string | null;
  assetCategoryId: number | null;
  status: string;
}

export interface MaintenanceScheduleResponse {
  id: number;
  programId: number;
  assetId: number;
  name: string;
  triggerType: string;
  calendarIntervalDays: number | null;
  nextDueDate: string | null;
  meterId: number | null;
  meterThresholdValue: number | null;
  lastTriggeredAtReading: number | null;
  lastTriggeredAt: string | null;
  status: string;
  version: number;
}

export interface WorkOrderResponse {
  id: number;
  woNumber: string;
  workRequestId: number | null;
  scheduleId: number | null;
  assetId: number;
  assetTag: string;
  type: string;
  priority: string;
  assignedTo: number | null;
  assignedToUsername: string | null;
  scheduledDate: string | null;
  dueDate: string | null;
  description: string | null;
  completionNotes: string | null;
  completedAt: string | null;
  status: string;
  version: number;
  updatedAt: string;
}

export interface MaterialResponse {
  id: number;
  workOrderId: number;
  itemDescription: string;
  quantity: number;
  unitCost: number;
  source: string;
  status: string;
}

export interface ResourceResponse {
  id: number;
  workOrderId: number;
  technicianId: number;
  laborHours: number;
  hourlyRate: number;
  workDate: string;
  source: string;
  status: string;
}

export interface UserResponse {
  id: number;
  username: string;
  email: string;
  fullName: string;
  active: boolean;
  roles: string[];
}

export interface CostByAssetResponse {
  assetId: number;
  assetTag: string;
  laborCost: number;
  materialCost: number;
  otherCost: number;
  totalCost: number;
  workOrderCount: number;
}
