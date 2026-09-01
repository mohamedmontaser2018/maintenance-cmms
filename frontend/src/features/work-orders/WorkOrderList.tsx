"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { workOrderService } from "@/services/workOrderService";
import { userService } from "@/services/userService";
import { UserResponse, WorkOrderResponse, WorkOrderStatus } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

const STATUS_FILTERS: (WorkOrderStatus | "ALL")[] = [
  "ALL",
  "OPEN",
  "ASSIGNED",
  "IN_PROGRESS",
  "ON_HOLD",
  "COMPLETED",
  "CANCELLED",
];

export function WorkOrderList({ reloadKey }: { reloadKey?: number }) {
  const [workOrders, setWorkOrders] = useState<WorkOrderResponse[]>([]);
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [statusFilter, setStatusFilter] = useState<WorkOrderStatus | "ALL">("ALL");
  const [assigneeFilter, setAssigneeFilter] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    userService.list().then(setUsers).catch(() => setUsers([]));
  }, []);

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect */
    setLoading(true);
    workOrderService
      .list({
        status: statusFilter === "ALL" ? undefined : statusFilter,
        assignedTo: assigneeFilter || undefined,
      })
      .then(setWorkOrders)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load work orders."))
      .finally(() => setLoading(false));
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [statusFilter, assigneeFilter, reloadKey]);

  return (
    <div>
      <div className="mb-4 flex flex-wrap items-center gap-2">
        {STATUS_FILTERS.map((s) => (
          <button
            key={s}
            onClick={() => setStatusFilter(s)}
            className={`rounded-md px-3 py-1.5 text-sm ${
              statusFilter === s ? "bg-slate-900 text-white" : "bg-slate-100 text-slate-700 hover:bg-slate-200"
            }`}
          >
            {s.replaceAll("_", " ")}
          </button>
        ))}
        <select
          className="ml-auto rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={assigneeFilter}
          onChange={(e) => setAssigneeFilter(Number(e.target.value))}
        >
          <option value={0}>All assignees</option>
          {users.map((u) => (
            <option key={u.id} value={u.id}>
              {u.fullName || u.username}
            </option>
          ))}
        </select>
      </div>
      <ErrorBanner message={error} />
      {loading ? (
        <p className="text-slate-500">Loading...</p>
      ) : (
        <table className="w-full border-collapse text-sm">
          <thead>
            <tr className="border-b border-slate-200 text-left text-slate-500">
              <th className="py-2 pr-4">WO #</th>
              <th className="py-2 pr-4">Asset</th>
              <th className="py-2 pr-4">Type</th>
              <th className="py-2 pr-4">Priority</th>
              <th className="py-2 pr-4">Assigned to</th>
              <th className="py-2 pr-4">Due date</th>
              <th className="py-2 pr-4">Status</th>
            </tr>
          </thead>
          <tbody>
            {workOrders.map((wo) => (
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
                <td className="py-2 pr-4">{wo.dueDate ?? "-"}</td>
                <td className="py-2 pr-4">
                  <StatusBadge status={wo.status} />
                </td>
              </tr>
            ))}
            {workOrders.length === 0 && (
              <tr>
                <td colSpan={7} className="py-6 text-center text-slate-400">
                  No work orders found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}
