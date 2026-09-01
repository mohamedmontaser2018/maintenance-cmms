"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { assetService } from "@/services/assetService";
import { scheduleService } from "@/services/programService";
import { workOrderService } from "@/services/workOrderService";
import { AssetResponse, MaintenanceScheduleResponse, WorkOrderResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { StatusBadge } from "@/components/StatusBadge";
import { ApiError } from "@/utils/apiError";
import { useAuth } from "@/hooks/useAuth";

function StatCard({ label, value, href }: { label: string; value: number | string; href: string }) {
  return (
    <Link
      href={href}
      className="flex-1 rounded-lg border border-slate-200 bg-white p-5 hover:border-slate-300 hover:shadow-sm"
    >
      <p className="text-sm text-slate-500">{label}</p>
      <p className="mt-1 text-3xl font-semibold text-slate-900">{value}</p>
    </Link>
  );
}

export function Dashboard() {
  const [assets, setAssets] = useState<AssetResponse[] | null>(null);
  const [schedules, setSchedules] = useState<MaintenanceScheduleResponse[] | null>(null);
  const [workOrders, setWorkOrders] = useState<WorkOrderResponse[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const { username } = useAuth();

  useEffect(() => {
    assetService.list().then(setAssets).catch(() => setAssets([]));
    scheduleService.list().then(setSchedules).catch(() => setSchedules([]));
    workOrderService
      .list()
      .then(setWorkOrders)
      .catch((e) => {
        setWorkOrders([]);
        setError(e instanceof ApiError ? e.message : "Failed to load work orders.");
      });
  }, []);

  const openCount = workOrders?.filter((wo) => wo.status !== "COMPLETED" && wo.status !== "CANCELLED").length;
  const recent = [...(workOrders ?? [])]
    .sort((a, b) => (a.updatedAt < b.updatedAt ? 1 : -1))
    .slice(0, 8);

  return (
    <div>
      <h1 className="mb-1 text-xl font-semibold">Welcome, {username}</h1>
      <p className="mb-6 text-sm text-slate-500">Dispatcher overview of the maintenance operation.</p>
      <ErrorBanner message={error} />

      <div className="mb-8 flex flex-col gap-4 sm:flex-row">
        <StatCard label="Open work orders" value={openCount ?? "..."} href="/work-orders" />
        <StatCard label="PM schedules" value={schedules?.length ?? "..."} href="/programs" />
        <StatCard label="Assets" value={assets?.length ?? "..."} href="/assets" />
      </div>

      <h2 className="mb-3 text-sm font-semibold text-slate-700">Recent work orders</h2>
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">WO #</th>
            <th className="py-2 pr-4">Asset</th>
            <th className="py-2 pr-4">Type</th>
            <th className="py-2 pr-4">Priority</th>
            <th className="py-2 pr-4">Assigned to</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {recent.map((wo) => (
            <tr key={wo.id} className="border-b border-slate-100 hover:bg-slate-50">
              <td className="py-2 pr-4">
                <Link href={`/work-orders/${wo.id}`} className="text-blue-700 hover:underline">
                  {wo.woNumber}
                </Link>
              </td>
              <td className="py-2 pr-4">{wo.assetTag}</td>
              <td className="py-2 pr-4">{wo.type}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={wo.priority} />
              </td>
              <td className="py-2 pr-4">{wo.assignedToUsername ?? "Unassigned"}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={wo.status} />
              </td>
            </tr>
          ))}
          {workOrders !== null && recent.length === 0 && (
            <tr>
              <td colSpan={6} className="py-6 text-center text-slate-400">
                No work orders yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
