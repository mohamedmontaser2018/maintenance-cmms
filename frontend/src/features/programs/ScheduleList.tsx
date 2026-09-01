"use client";

import { useEffect, useState } from "react";
import { scheduleService } from "@/services/programService";
import { MaintenanceScheduleResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function ScheduleList({ reloadKey }: { reloadKey?: number }) {
  const [schedules, setSchedules] = useState<MaintenanceScheduleResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    scheduleService
      .list()
      .then(setSchedules)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load schedules."));
  }, [reloadKey]);

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Name</th>
            <th className="py-2 pr-4">Trigger</th>
            <th className="py-2 pr-4">Next due / Threshold</th>
            <th className="py-2 pr-4">Last triggered</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {schedules.map((s) => (
            <tr key={s.id} className="border-b border-slate-100">
              <td className="py-2 pr-4 font-medium text-slate-900">{s.name}</td>
              <td className="py-2 pr-4">{s.triggerType === "CALENDAR" ? `Every ${s.calendarIntervalDays}d` : `Every ${s.meterThresholdValue} units`}</td>
              <td className="py-2 pr-4">
                {s.triggerType === "CALENDAR" ? s.nextDueDate ?? "-" : `meter #${s.meterId}`}
              </td>
              <td className="py-2 pr-4">{s.lastTriggeredAt ? new Date(s.lastTriggeredAt).toLocaleString() : "Never"}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={s.status} />
              </td>
            </tr>
          ))}
          {schedules.length === 0 && (
            <tr>
              <td colSpan={5} className="py-6 text-center text-slate-400">
                No maintenance schedules yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
