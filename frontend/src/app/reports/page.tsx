"use client";

import { RequireAuth } from "@/components/RequireAuth";
import { CostsByAssetTable } from "@/features/reports/CostsByAssetTable";

export default function ReportsPage() {
  return (
    <RequireAuth>
      <h1 className="mb-4 text-xl font-semibold">Maintenance Costs by Asset</h1>
      <CostsByAssetTable />
    </RequireAuth>
  );
}
