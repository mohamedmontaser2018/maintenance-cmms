"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { WorkOrderList } from "@/features/work-orders/WorkOrderList";
import { WorkOrderCreateForm } from "@/features/work-orders/WorkOrderCreateForm";
import { useAuth } from "@/hooks/useAuth";

export default function WorkOrdersPage() {
  const [showCreate, setShowCreate] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const { hasPermission } = useAuth();

  return (
    <RequireAuth>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Work Orders</h1>
        {hasPermission("WORK_ORDER_MANAGE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New work order"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <WorkOrderCreateForm onCreated={() => setReloadKey((k) => k + 1)} />
        </div>
      )}
      <WorkOrderList reloadKey={reloadKey} />
    </RequireAuth>
  );
}
