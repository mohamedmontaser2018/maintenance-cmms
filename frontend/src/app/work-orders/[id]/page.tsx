"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { WorkOrderDetail } from "@/features/work-orders/WorkOrderDetail";

export default function WorkOrderDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <WorkOrderDetail workOrderId={Number(id)} />
    </RequireAuth>
  );
}
